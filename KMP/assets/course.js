// Shared behaviour: quizzes, gap exercises, checklists, progress and spaced review.
(() => {
  const KEY = 'kmp.course.v2', DAY = 864e5, GAPS = [1, 3, 7, 21, 60];
  const load = () => { try { return JSON.parse(localStorage.getItem(KEY)) || {}; } catch { return {}; } };
  const db = Object.assign({ done: {}, quiz: {}, steps: {} }, load());
  const save = () => { try { localStorage.setItem(KEY, JSON.stringify(db)); } catch { /* private window */ } };
  const all = (selector, root = document) => [...root.querySelectorAll(selector)];
  const el = (tag, cls, markup = '') => Object.assign(document.createElement(tag), { className: cls, innerHTML: markup });
  const questions = window.KMP_QUESTIONS || [];

  function shuffle(list) {
    const a = [...list];
    for (let i = a.length - 1; i > 0; i--) { const j = Math.floor(Math.random() * (i + 1)); [a[i], a[j]] = [a[j], a[i]]; }
    return a;
  }

  // Each question lives in a box. Right moves it up one box, wrong sends it back to the first.
  function record(id, right) {
    const box = right ? Math.min((db.quiz[id]?.box ?? -1) + 1, GAPS.length - 1) : 0;
    db.quiz[id] = { box, right, due: Date.now() + GAPS[box] * DAY };
    save();
  }

  function drawQuiz(box, question, onAnswer = () => {}) {
    box.innerHTML = '<h4></h4><div class="options" role="group"></div>';
    box.querySelector('h4').innerHTML = question.q;
    const group = box.querySelector('.options');
    group.setAttribute('aria-label', box.querySelector('h4').textContent);
    const buttons = shuffle(question.o).map(([text, why, right]) => {
      const button = el('button', 'option', text), note = el('p', 'why', why);
      note.hidden = true;
      button.onclick = () => {
        buttons.forEach(b => { b.button.disabled = true; b.note.hidden = false; b.button.classList.add(b.right ? 'right' : 'wrong'); });
        button.classList.add('picked');
        button.insertAdjacentHTML('beforeend', `<em> ${right ? 'Correct' : 'Not this one'}</em>`);
        record(question.id, right);
        onAnswer(right);
      };
      group.append(button, note);
      return { button, note, right };
    });
  }

  all('.quiz').forEach(box => { const q = questions.find(q => q.id === box.dataset.q); if (q) drawQuiz(box, q); });

  const tidy = s => s.replace(/\s+/g, '');
  all('.gaps').forEach(box => {
    const inputs = all('.gap', box), result = box.querySelector('.result'), hints = box.querySelector('.hints');
    const answers = input => JSON.parse(input.dataset.a);
    const mark = input => { const ok = answers(input).some(a => tidy(a) === tidy(input.value)); input.classList.toggle('right', ok); input.classList.toggle('wrong', !ok); return ok; };
    const check = () => {
      const right = inputs.filter(mark).length, finished = right === inputs.length;
      result.textContent = finished ? 'All correct.' : `${right} of ${inputs.length} correct. This compares your text with the expected answer; it does not compile it.`;
      if (finished) box.querySelector('.why').hidden = false;
    };
    box.querySelector('.check').onclick = check;
    inputs.forEach(i => { i.onkeydown = e => { if (e.key === 'Enter') check(); }; i.oninput = () => i.classList.remove('right', 'wrong'); });
    box.querySelector('.hint').onclick = e => {
      hints.hidden = false;
      const next = all('li', hints).find(li => li.hidden); if (next) next.hidden = false;
      if (!all('li', hints).some(li => li.hidden)) e.target.disabled = true;
    };
    box.querySelector('.show').onclick = () => { inputs.forEach(i => { i.value = answers(i)[0]; mark(i); }); box.querySelector('.why').hidden = false; result.textContent = 'Close this and type it again from memory tomorrow.'; };
  });

  all('[data-step]').forEach(box => {
    box.checked = !!db.steps[box.dataset.step];
    box.onchange = () => { if (box.checked) db.steps[box.dataset.step] = 1; else delete db.steps[box.dataset.step]; save(); };
  });

  const finish = document.getElementById('done');
  if (finish) {
    const n = finish.dataset.lesson;
    const draw = () => { finish.textContent = db.done[n] ? `Lesson ${n} is done. Undo` : `Mark lesson ${n} as done`; finish.classList.toggle('quiet', !!db.done[n]); };
    finish.onclick = () => { if (db.done[n]) delete db.done[n]; else db.done[n] = new Date().toISOString().slice(0, 10); save(); draw(); };
    draw();
  }

  const due = () => questions.filter(q => db.quiz[q.id] && db.quiz[q.id].due <= Date.now());

  if (document.body.classList.contains('home')) {
    const rows = all('li[data-lesson]');
    rows.forEach(r => r.classList.toggle('done', !!db.done[r.dataset.lesson]));
    all('.level').forEach(s => { const l = all('li[data-lesson]', s); s.querySelector('.meter i').style.width = `${100 * l.filter(r => r.classList.contains('done')).length / l.length}%`; });
    const next = rows.find(r => !r.classList.contains('done')), button = document.getElementById('next');
    if (next) { button.href = next.querySelector('a').href; button.textContent = `${Object.keys(db.done).length ? 'Continue with' : 'Start'} lesson ${next.dataset.lesson}`; }
    else button.textContent = 'All lessons done';
    document.getElementById('due').textContent = due().length ? `Review ${due().length} due` : 'Review';
    document.getElementById('copy').onclick = async e => {
      const wrong = [...new Set(questions.filter(q => db.quiz[q.id] && !db.quiz[q.id].right).map(q => q.lesson))];
      const text = `KMP progress. Lessons done: ${Object.keys(db.done).join(', ') || 'none'}. Last answer wrong in lessons: ${wrong.join(', ') || 'none'}.`;
      try { await navigator.clipboard.writeText(text); e.target.textContent = 'Copied. Paste it to your teacher'; } catch { prompt('Copy this:', text); }
    };
  }

  const review = document.getElementById('review');
  if (review) {
    let queue = shuffle(due()); // mixing topics makes recall harder, and it lasts longer
    const show = () => {
      review.innerHTML = '';
      if (!queue.length) { review.innerHTML = '<p>Nothing is due. Answer quizzes in the lessons and they will appear here when it is time.</p>'; return; }
      const q = queue.shift(), box = el('section', 'quiz');
      const next = el('button', '', queue.length ? `Next (${queue.length} left)` : 'Finish');
      next.hidden = true; next.onclick = show;
      drawQuiz(box, q, () => { next.hidden = false; next.focus(); });
      review.append(el('p', 'meta', `From lesson ${q.lesson}`), box, next);
    };
    show();
  }
})();
