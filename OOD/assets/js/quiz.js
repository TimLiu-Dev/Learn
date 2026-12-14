/**
 * Senior OOD Quiz Engine (2027 /teach Edition)
 * Powers diagnostic multiple-choice quizzes with reset support, live score tracking,
 * localStorage persistence, and full 4-option architectural rationales.
 */

class QuizEngine {
  constructor(config) {
    this.containerId = config.containerId || 'quizContainer';
    this.storageKey = config.storageKey || 'ood-quiz-state';
    this.progressKey = `ood-progress-quiz:${this.storageKey}`;
    this.questions = config.questions || [];
    this.container = document.getElementById(this.containerId);
    this.answersState = JSON.parse(localStorage.getItem(this.storageKey) || '{}');

    this.init();
  }

  init() {
    if (!this.container) return;
    this.syncProgress();
    this.render();
  }

  getStats() {
    let answered = 0;
    let correct = 0;
    this.questions.forEach((q, idx) => {
      if (this.answersState[idx] !== undefined) {
        answered++;
        if (this.answersState[idx] === q.correctIndex) correct++;
      }
    });
    return { answered, correct, total: this.questions.length };
  }

  syncProgress() {
    const stats = this.getStats();
    if (stats.answered > 0) {
      localStorage.setItem(this.progressKey, JSON.stringify(stats));
    } else {
      localStorage.removeItem(this.progressKey);
    }
    window.dispatchEvent(new CustomEvent('ood:progress-updated'));
  }

  render() {
    this.container.innerHTML = '';
    const stats = this.getStats();

    // Top Quiz Toolbar (Score + Reset Quiz button for spaced retrieval)
    const toolbar = document.createElement('div');
    toolbar.className = 'quiz-toolbar';
    toolbar.innerHTML = `
      <div class="quiz-score-pill ${stats.answered === stats.total && stats.total > 0 ? (stats.correct === stats.total ? 'score-perfect' : 'score-complete') : ''}">
        ${stats.answered === 0
          ? `0 / ${stats.total} Answered • Select an option to reveal full rationales`
          : `Score: ${stats.correct} / ${stats.total} Correct (${stats.answered}/${stats.total} answered)`}
      </div>
      <button type="button" class="btn-secondary quiz-reset-btn" ${stats.answered === 0 ? 'disabled style="opacity:0.45;cursor:not-allowed;"' : ''}>
        ↻ Reset Quiz
      </button>
    `;
    const resetBtn = toolbar.querySelector('.quiz-reset-btn');
    resetBtn.addEventListener('click', () => {
      if (stats.answered > 0) this.reset();
    });
    this.container.appendChild(toolbar);

    this.questions.forEach((q, qIndex) => {
      const card = document.createElement('div');
      card.className = 'quiz-card';
      card.id = `quiz-card-${qIndex}`;

      const savedSelection = this.answersState[qIndex];
      const isAnswered = savedSelection !== undefined;

      const header = document.createElement('div');
      header.className = 'quiz-meta';
      header.innerHTML = `
        <span>Question ${qIndex + 1} of ${this.questions.length} • ${q.category || 'Senior Architecture'}</span>
        <span class="badge ${q.difficulty === 'Big Tech' ? 'badge-bigtech' : 'badge-midtech'}">${q.difficulty || 'Mid Tech'}</span>
      `;
      card.appendChild(header);

      const questionTitle = document.createElement('div');
      questionTitle.className = 'quiz-question';
      questionTitle.innerHTML = q.prompt;
      card.appendChild(questionTitle);

      const optionsGroup = document.createElement('div');
      optionsGroup.className = 'quiz-options';

      q.options.forEach((opt, optIndex) => {
        const optionLabel = document.createElement('label');
        optionLabel.className = 'quiz-option';
        optionLabel.id = `q${qIndex}-opt${optIndex}`;

        const isChecked = savedSelection === optIndex;
        if (isAnswered) {
          if (optIndex === q.correctIndex) {
            optionLabel.classList.add('correct');
          } else if (isChecked) {
            optionLabel.classList.add('wrong');
          }
        }

        optionLabel.innerHTML = `
          <input type="radio" name="q_${qIndex}" value="${optIndex}" ${isChecked ? 'checked' : ''} ${isAnswered ? 'disabled' : ''}>
          <div>
            <strong>${String.fromCharCode(65 + optIndex)}.</strong> ${opt.text}
          </div>
        `;

        if (!isAnswered) {
          optionLabel.addEventListener('click', (e) => {
            e.preventDefault();
            this.handleSelection(qIndex, optIndex);
          });
        }

        optionsGroup.appendChild(optionLabel);
      });

      card.appendChild(optionsGroup);

      const feedback = document.createElement('div');
      feedback.id = `feedback-${qIndex}`;
      feedback.className = `quiz-feedback ${isAnswered ? 'show' : ''} ${isAnswered && savedSelection === q.correctIndex ? 'feedback-correct' : 'feedback-wrong'}`;

      if (isAnswered) {
        feedback.innerHTML = this.buildFeedbackHTML(q, savedSelection === q.correctIndex);
      }

      card.appendChild(feedback);
      this.container.appendChild(card);
    });
  }

  handleSelection(qIndex, optIndex) {
    this.answersState[qIndex] = optIndex;
    localStorage.setItem(this.storageKey, JSON.stringify(this.answersState));
    this.syncProgress();
    this.render();
  }

  buildFeedbackHTML(q, isCorrect) {
    let breakdownHTML = '<div class="feedback-breakdown"><dl>';
    q.options.forEach((opt, i) => {
      const letter = String.fromCharCode(65 + i);
      const isThisCorrect = i === q.correctIndex;
      breakdownHTML += `
        <dt style="color: ${isThisCorrect ? 'var(--accent-emerald)' : 'var(--accent-rose)'};">
          Option ${letter}: ${isThisCorrect ? '✓ Senior Choice' : '✕ Architectural Flaw'}
        </dt>
        <dd>${opt.rationale}</dd>
      `;
    });
    breakdownHTML += '</dl></div>';

    return `
      <div>
        <strong>${isCorrect ? '✅ Spot-on Senior/Staff judgment.' : '❌ Watch out — examine the trade-off breakdown below.'}</strong>
        <p style="margin-top: 6px;">${q.explanation}</p>
      </div>
      ${breakdownHTML}
    `;
  }

  reset() {
    this.answersState = {};
    localStorage.removeItem(this.storageKey);
    this.syncProgress();
    this.render();
  }
}

window.QuizEngine = QuizEngine;
