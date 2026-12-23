// Saves ticked steps on a page: <main data-checklist="some-key"> with <input type="checkbox" data-step="1">
(function () {
  const main = document.querySelector("[data-checklist]");
  const key = "devops_checklist_" + main.dataset.checklist;
  let done = {};
  try { done = JSON.parse(localStorage.getItem(key)) || {}; } catch (_) {}
  const boxes = Array.from(main.querySelectorAll("input[data-step]"));
  const label = document.getElementById("checklist-count");
  const show = () => { label.textContent = `${boxes.filter((b) => b.checked).length} / ${boxes.length} steps done`; };
  boxes.forEach((box) => {
    box.checked = Boolean(done[box.dataset.step]);
    box.addEventListener("change", () => {
      done[box.dataset.step] = box.checked;
      try { localStorage.setItem(key, JSON.stringify(done)); } catch (_) {}
      show();
    });
  });
  show();
})();
