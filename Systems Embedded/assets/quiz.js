/**
 * Systems & Embedded Courseware Reusable Quiz Runner
 * Handles instant feedback, distractor analysis, and local persistence.
 */

window.SystemsQuiz = (function () {
  const quizState = {};

  function init(lessonKey, totalQuestions) {
    quizState.lessonKey = lessonKey;
    quizState.total = totalQuestions;
    quizState.passed = 0;

    // Check existing progress in localStorage
    const saved = localStorage.getItem(`${lessonKey}_quiz`);
    if (saved === 'done') {
      const pill = document.getElementById('status-quiz');
      if (pill) pill.classList.add('completed');
    }

    trackReading(lessonKey);
    explainPracticeCheck();
  }

  // "Theory Read" lights up once the learner has scrolled down to the first quiz.
  function trackReading(lessonKey) {
    const pill = document.getElementById('status-read');
    const firstQuiz = document.getElementById('quiz-1');
    if (!pill || !firstQuiz) return;
    if (localStorage.getItem(`${lessonKey}_read`) === 'done') {
      pill.classList.add('completed');
      return;
    }
    new IntersectionObserver((entries, observer) => {
      if (!entries.some(entry => entry.isIntersecting)) return;
      pill.classList.add('completed');
      localStorage.setItem(`${lessonKey}_read`, 'done');
      observer.disconnect();
    }).observe(firstQuiz);
  }

  // The in-browser code check only looks for key patterns. Say so.
  function explainPracticeCheck() {
    const button = document.querySelector('[onclick="runPracticeTest()"]');
    if (!button || !document.querySelector('textarea.code-editor, #code-editor')) return;
    const note = document.createElement('p');
    note.className = 'practice-check-note';
    note.textContent = 'This button looks for the key patterns in your code. It does not compile or run it. The real tests are in ./labs (make -C labs test).';
    button.parentElement.insertAdjacentElement('afterend', note);
  }

  function handleAnswer(questionNumber, isCorrect, clickedElement) {
    const card = document.getElementById(`quiz-${questionNumber}`);
    if (!card) return;

    // Clear previous option styles within this question card
    const options = card.querySelectorAll('.quiz-option');
    options.forEach(opt => opt.classList.remove('selected', 'correct', 'wrong'));

    // Apply selection styles
    clickedElement.classList.add('selected');
    if (isCorrect) {
      clickedElement.classList.add('correct');
      quizState[`q${questionNumber}`] = true;
    } else {
      clickedElement.classList.add('wrong');
      quizState[`q${questionNumber}`] = false;
    }

    // Reveal explanation
    const exp = document.getElementById(`quiz-${questionNumber}-exp`);
    if (exp) exp.classList.add('show');

    // Check total completion
    let allPassed = true;
    for (let i = 1; i <= quizState.total; i++) {
      if (!quizState[`q${i}`]) {
        allPassed = false;
        break;
      }
    }

    if (allPassed) {
      const pill = document.getElementById('status-quiz');
      if (pill) pill.classList.add('completed');
      localStorage.setItem(`${quizState.lessonKey}_quiz`, 'done');
    }
  }

  return {
    init: init,
    handleAnswer: handleAnswer
  };
})();
