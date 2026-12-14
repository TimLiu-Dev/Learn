/**
 * Reusable Interactive Quiz Engine with Comprehensive Option Breakdown,
 * State Persistence, and Spaced-Retrieval Retry Support.
 */
document.addEventListener('DOMContentLoaded', () => {
  const quizzes = document.querySelectorAll('.quiz-widget');

  quizzes.forEach((quiz, quizIdx) => {
    const options = quiz.querySelectorAll('.quiz-btn');
    const feedback = quiz.querySelector('.quiz-feedback');
    const breakdown = quiz.querySelector('.quiz-breakdown');
    const correctIndex = parseInt(quiz.getAttribute('data-correct'), 10);
    const quizId = quiz.id || `quiz-${quizIdx}`;
    const storageKey = `ios_quiz_choice_${quizId}`;

    function applyChoice(index, persist) {
      if (index < 0 || index >= options.length) return;
      const btn = options[index];
      options.forEach((b) => b.classList.remove('selected', 'correct', 'incorrect'));
      btn.classList.add('selected');

      const isCorrect = (index === correctIndex);
      const selectedReason = btn.getAttribute('data-reason') || '';
      const correctBtn = options[correctIndex];
      const correctReason = correctBtn ? correctBtn.getAttribute('data-reason') || '' : '';

      if (isCorrect) {
        btn.classList.add('correct');
        if (feedback) {
          feedback.className = 'quiz-feedback visible correct-box';
          feedback.innerHTML = `<strong>✅ Correct!</strong> ${selectedReason}`;
        }
      } else {
        btn.classList.add('incorrect');
        if (correctBtn) correctBtn.classList.add('correct');
        if (feedback) {
          feedback.className = 'quiz-feedback visible incorrect-box';
          feedback.innerHTML = `<strong>❌ Incorrect.</strong> ${selectedReason}<br><br><strong>Correct Answer:</strong> ${correctReason}`;
        }
      }

      if (breakdown) {
        let html = `<div class="breakdown-card">
          <div style="display:flex;justify-content:space-between;align-items:center;margin-bottom:0.85rem;">
            <h4 style="margin-bottom:0;">Detailed Analysis of All Choices:</h4>
            <button type="button" class="hint-btn quiz-reset-btn">↺ Retry Question</button>
          </div>
          <ul class="breakdown-list">`;

        options.forEach((opt, optIdx) => {
          const isOptCorrect = (optIdx === correctIndex);
          const optText = opt.innerText.replace(/^[A-D]\.\s*/, '').trim();
          const reason = opt.getAttribute('data-reason') || 'No additional explanation available.';
          const badgeClass = isOptCorrect ? 'badge-success' : 'badge-danger';
          const badgeLabel = isOptCorrect ? 'Correct Choice' : 'Incorrect Choice';

          html += `
            <li class="breakdown-item ${isOptCorrect ? 'is-correct' : 'is-wrong'}">
              <div class="breakdown-item-header">
                <span class="breakdown-badge ${badgeClass}">${badgeLabel}</span>
                <strong>${String.fromCharCode(65 + optIdx)}. ${optText}</strong>
              </div>
              <p class="breakdown-reason">${reason}</p>
            </li>`;
        });

        html += `</ul></div>`;
        breakdown.innerHTML = html;
        breakdown.style.display = 'block';

        const resetQuizBtn = breakdown.querySelector('.quiz-reset-btn');
        if (resetQuizBtn) {
          resetQuizBtn.addEventListener('click', () => {
            options.forEach((b) => b.classList.remove('selected', 'correct', 'incorrect'));
            if (feedback) {
              feedback.className = 'quiz-feedback';
              feedback.innerHTML = '';
            }
            breakdown.style.display = 'none';
            breakdown.innerHTML = '';
            try {
              localStorage.removeItem(storageKey);
            } catch (e) {}
          });
        }
      }

      if (persist) {
        try {
          localStorage.setItem(storageKey, String(index));
        } catch (e) {}
      }
    }

    options.forEach((btn, index) => {
      btn.addEventListener('click', () => applyChoice(index, true));
    });

    // Restore prior selection if saved
    try {
      const savedIdx = localStorage.getItem(storageKey);
      if (savedIdx !== null) {
        applyChoice(parseInt(savedIdx, 10), false);
      }
    } catch (e) {}
  });
});
