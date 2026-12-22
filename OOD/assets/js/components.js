/**
 * Reusable Teaching Components (2027 /teach Edition)
 * 1. PolyglotTabs: Interactive Kotlin 2.5 (Primary) • Python 3.15 • Java 25 LTS translation switcher
 * 2. LessonTracker: Per-lesson completion button + Master Plan live progress dashboard
 */

class PolyglotTabs {
  constructor(config) {
    this.container = document.getElementById(config.containerId || 'polyglotContainer');
    if (!this.container) return;
    this.title = config.title || 'Interview Delivery Translation: Kotlin • Python • Java 25';
    this.subtitle = config.subtitle || 'The same idea in three languages. These are excerpts: the full Kotlin version is the lab below.';
    this.languages = [
      { key: 'kotlin', label: 'Kotlin 2.5 (Primary)', badgeClass: 'lang-pill-kotlin', data: config.kotlin },
      { key: 'python', label: 'Python 3.15 (Secondary)', badgeClass: 'lang-pill-python', data: config.python },
      { key: 'java', label: 'Java 25 LTS (Secondary)', badgeClass: 'lang-pill-java', data: config.java }
    ].filter((l) => l.data);

    this.prefKey = 'ood-preferred-interview-lang';
    const saved = localStorage.getItem(this.prefKey);
    this.activeLang = this.languages.some((l) => l.key === saved) ? saved : 'kotlin';

    this.render();
  }

  escapeHTML(str) {
    return String(str)
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;');
  }

  render() {
    const activeObj = this.languages.find((l) => l.key === this.activeLang) || this.languages[0];
    const codeStr = typeof activeObj.data === 'string' ? activeObj.data.trim() : (activeObj.data.code || '').trim();
    const noteStr = typeof activeObj.data === 'object' && activeObj.data.note ? activeObj.data.note : '';

    this.container.innerHTML = `
      <div class="polyglot-card">
        <div class="polyglot-header">
          <div>
            <div class="polyglot-title">${this.title}</div>
            <div class="polyglot-subtitle">${this.subtitle}</div>
          </div>
          <div class="polyglot-tab-group" role="tablist">
            ${this.languages.map((l) => `
              <button type="button" role="tab" class="polyglot-tab ${l.key === this.activeLang ? 'active ' + l.badgeClass : ''}" data-lang="${l.key}">
                ${l.label}
              </button>
            `).join('')}
          </div>
        </div>
        ${noteStr ? `<div class="polyglot-note"><strong>🎯 Interview Edge:</strong> ${noteStr}</div>` : ''}
        <div class="code-block" style="margin: 0; border-radius: 0 0 12px 12px; border: none; border-top: 1px solid var(--border-color);">
          <div class="code-block-header">
            <span>${activeObj.label}</span>
            <button type="button" class="copy-code-btn">Copy Snippet</button>
          </div>
          <pre><code>${this.escapeHTML(codeStr)}</code></pre>
        </div>
      </div>
    `;

    this.container.querySelectorAll('.polyglot-tab').forEach((btn) => {
      btn.addEventListener('click', () => {
        this.activeLang = btn.getAttribute('data-lang');
        localStorage.setItem(this.prefKey, this.activeLang);
        this.render();
      });
    });

    const copyBtn = this.container.querySelector('.copy-code-btn');
    if (copyBtn && navigator.clipboard) {
      copyBtn.addEventListener('click', () => {
        navigator.clipboard.writeText(codeStr).then(() => {
          copyBtn.textContent = '✓ Copied';
          setTimeout(() => { copyBtn.textContent = 'Copy Snippet'; }, 1500);
        });
      });
    }
  }
}

class LessonTracker {
  static initLesson(config) {
    const moduleId = config.moduleId; // e.g. '0001'
    const practiceId = config.practiceId; // e.g. 'ood-0001-practice'
    const quizId = config.quizId; // e.g. 'ood-quiz-0001'
    const completeKey = `ood-module-complete:${moduleId}`;

    const btn = document.getElementById('markCompleteBtn');
    const footerStatus = document.getElementById('lessonFooterStatus');

    const updateUI = () => {
      const saved = localStorage.getItem(completeKey); // 'true', 'false' (unmarked by hand) or null
      const prac = JSON.parse(localStorage.getItem(`ood-progress-practice:${practiceId}`) || 'null');
      const quiz = JSON.parse(localStorage.getItem(`ood-progress-quiz:${quizId}`) || 'null');
      const autoComplete = Boolean(prac && prac.passed === prac.total && quiz && quiz.correct === quiz.total);
      const isDone = saved === 'true' || (saved === null && autoComplete);
      if (isDone) localStorage.setItem(completeKey, 'true');

      if (btn) {
        btn.textContent = isDone ? '✓ Module Mastered (Click to Unmark)' : 'Mark Module Complete';
        btn.className = isDone ? 'btn-primary btn-completed' : 'btn-secondary';
      }
      if (footerStatus) {
        const pracLabel = prac ? `Lab ${prac.passed}/${prac.total}` : 'Lab Pending';
        const quizLabel = quiz ? `Quiz ${quiz.correct}/${quiz.total}` : 'Quiz Pending';
        footerStatus.textContent = `Module ${moduleId} • ${pracLabel} • ${quizLabel}${isDone ? ' • ✓ Mastered' : ''}`;
      }
    };

    if (btn) {
      btn.addEventListener('click', () => {
        const wasDone = localStorage.getItem(completeKey) === 'true';
        localStorage.setItem(completeKey, wasDone ? 'false' : 'true');
        updateUI();
      });
    }

    window.addEventListener('ood:progress-updated', updateUI);
    updateUI();
  }

  static initDashboard(modules) {
    const summaryEl = document.getElementById('dashboardProgressSummary');
    const fillEl = document.getElementById('dashboardProgressFill');
    const resetBtn = document.getElementById('resetAllProgressBtn');

    const refresh = () => {
      let completedCount = 0;
      let sandboxGreen = 0;
      let totalQuizCorrect = 0;
      let totalQuizPossible = modules.length * 4;

      modules.forEach((mod) => {
        const saved = localStorage.getItem(`ood-module-complete:${mod.id}`);
        const prac = JSON.parse(localStorage.getItem(`ood-progress-practice:ood-${mod.id}-practice`) || 'null');
        const quiz = JSON.parse(localStorage.getItem(`ood-progress-quiz:ood-quiz-${mod.id}`) || 'null');

        const pracPassed = Boolean(prac && prac.passed === prac.total);
        if (pracPassed) sandboxGreen++;
        if (quiz) totalQuizCorrect += quiz.correct || 0;
        const isComplete = saved === 'true' || Boolean(saved === null && pracPassed && quiz && quiz.correct === quiz.total);
        if (isComplete) completedCount++;

        const card = document.querySelector(`[data-module-card="${mod.id}"]`);
        if (card) {
          const pill = card.querySelector('.status-pill');
          if (pill) {
            if (isComplete) {
              pill.className = 'status-pill status-mastered';
              pill.textContent = `✓ Mastered${prac && prac.whiteboardPassed ? ' (Whiteboard)' : ''}`;
            } else if (pracPassed || (quiz && quiz.answered > 0)) {
              pill.className = 'status-pill status-inprogress';
              const pStr = pracPassed ? 'Lab ✓' : 'Lab…';
              const qStr = quiz ? `Quiz ${quiz.correct}/${quiz.total}` : 'Quiz…';
              pill.textContent = `⚡ ${pStr} • ${qStr}`;
            } else {
              pill.className = 'status-pill status-live';
              pill.textContent = mod.defaultStatus || '● Ready';
            }
          }
        }
      });

      const pct = Math.round((completedCount / modules.length) * 100);
      if (summaryEl) {
        summaryEl.textContent = `${completedCount} / ${modules.length} Modules Mastered (${pct}%) • ${sandboxGreen}/${modules.length} Labs Passed • ${totalQuizCorrect}/${totalQuizPossible} Quiz Score`;
      }
      if (fillEl) {
        fillEl.style.width = `${pct}%`;
      }
    };

    if (resetBtn) {
      resetBtn.addEventListener('click', () => {
        if (confirm('Clear all saved module completion flags and quiz scores? (Your editor code buffers will not be deleted.)')) {
          modules.forEach((mod) => {
            localStorage.removeItem(`ood-module-complete:${mod.id}`);
            localStorage.removeItem(`ood-progress-practice:ood-${mod.id}-practice`);
            localStorage.removeItem(`ood-progress-quiz:ood-quiz-${mod.id}`);
            localStorage.removeItem(`ood-quiz-${mod.id}`);
          });
          refresh();
        }
      });
    }

    refresh();
  }
}

window.PolyglotTabs = PolyglotTabs;
window.LessonTracker = LessonTracker;
