// Mobile System Design 2027 - Course Navigation & Progress Tracker
document.addEventListener('DOMContentLoaded', () => {
  const currentPath = window.location.pathname.split('/').pop() || 'index.html';
  const navLinks = document.querySelectorAll('.nav-link');

  navLinks.forEach(link => {
    const href = link.getAttribute('href');
    if (href && href.split('/').pop() === currentPath) {
      link.classList.add('active');
    }
  });

  // Track lesson completion in localStorage
  const markCompleteBtn = document.getElementById('btn-mark-lesson-complete');
  if (markCompleteBtn) {
    const lessonKey = `lesson_completed_${currentPath}`;
    const renderBtnState = (done) => {
      if (done) {
        markCompleteBtn.textContent = '✓ Lesson Completed';
        markCompleteBtn.classList.remove('btn-primary');
        markCompleteBtn.classList.add('btn-completed');
      } else {
        markCompleteBtn.textContent = 'Mark Lesson Complete';
        markCompleteBtn.classList.remove('btn-completed');
        markCompleteBtn.classList.add('btn-primary');
      }
    };

    renderBtnState(localStorage.getItem(lessonKey) === 'true');

    markCompleteBtn.addEventListener('click', () => {
      const isDone = localStorage.getItem(lessonKey) === 'true';
      if (!isDone) {
        localStorage.setItem(lessonKey, 'true');
        renderBtnState(true);
      } else {
        localStorage.removeItem(lessonKey);
        renderBtnState(false);
      }
      window.dispatchEvent(new CustomEvent('course-progress-updated'));
    });
  }
});
