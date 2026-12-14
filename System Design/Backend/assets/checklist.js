/**
 * Shared milestone checklist: persists checkbox state in localStorage under a portable key
 * (`capstone_check_<key>`) so both reference/*.html and master-plan.html read the same state.
 * Usage: <input type="checkbox" class="ms-check" data-key="m1"> ... <span id="ms-progress"></span>
 *        <script src="../assets/checklist.js"></script>
 */
(function () {
  const boxes = Array.from(document.querySelectorAll('input.ms-check'));
  const label = document.getElementById('ms-progress');
  const legacyPrefix = 'checklist_' + window.location.pathname + '_';

  function keyFor(b) {
    return 'capstone_check_' + b.dataset.key;
  }

  function update() {
    if (!label) return;
    const done = boxes.filter(b => b.checked).length;
    label.textContent = done + ' of ' + boxes.length + ' done';
  }

  boxes.forEach(b => {
    const k = keyFor(b);
    let val = localStorage.getItem(k);
    if (val === null) {
      const legacy = localStorage.getItem(legacyPrefix + b.dataset.key);
      if (legacy !== null) {
        val = legacy;
        localStorage.setItem(k, legacy);
      }
    }
    b.checked = val === '1';
    b.addEventListener('change', () => {
      localStorage.setItem(k, b.checked ? '1' : '0');
      update();
    });
  });
  update();
})();
