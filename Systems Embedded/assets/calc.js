/**
 * Bench-math exercise runner: checks typed numbers against real tolerances.
 * Markup: <input class="calc-input" data-answer="2.55" data-tol="0.05" data-why="...">
 */
window.SystemsCalc = (function () {
  function init(lessonKey) {
    const done = () => document.getElementById('status-practice').classList.add('completed');
    if (localStorage.getItem(`${lessonKey}_practice`) === 'done') done();

    document.getElementById('calc-check').addEventListener('click', () => {
      const inputs = [...document.querySelectorAll('.calc-input')];
      let right = 0;
      const lines = inputs.map((el, i) => {
        const value = parseFloat(
          /^-?[1-9]\d{0,2}(,\d{3})+(\.\d+)?$/.test(el.value.trim()) // 15,999 is a big number, 0,5 is a half
            ? el.value.replaceAll(',', '')
            : el.value.replace(',', '.')
        );
        if (Number.isNaN(value)) return `– Q${i + 1}: enter a number first.`;
        const ok = Math.abs(value - parseFloat(el.dataset.answer)) <= parseFloat(el.dataset.tol);
        if (ok) right += 1;
        return ok ? `✔ Q${i + 1}: ${el.dataset.why}` : `✖ Q${i + 1}: ${value} is out of tolerance. Rework the formula above, then retry.`;
      });
      document.getElementById('console-logs').textContent = lines.join('\n');
      document.getElementById('test-summary').textContent = `${right}/${inputs.length} correct`;
      if (right === inputs.length) {
        localStorage.setItem(`${lessonKey}_practice`, 'done');
        done();
      }
    });
  }
  return { init };
})();
