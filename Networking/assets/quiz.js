// Quiz component: multiple-choice retrieval practice with instant feedback,
// per-option explanations ("why it is right / why it is wrong"), localStorage
// score persistence across reloads, and one-click reset for spaced-review retakes.
(function () {
  var m = (location.pathname || "").match(/(\d{4}-[^/]+)\.html$/);
  var pageKey = m ? m[1] : (location.pathname || "lesson");

  document.querySelectorAll(".quiz").forEach(function (quiz, quizIdx) {
    var storageKey = "quiz_state_v1:" + pageKey + (quizIdx ? "#" + quizIdx : "");
    var saved = {};
    try { saved = JSON.parse(localStorage.getItem(storageKey)) || {}; } catch (e) { saved = {}; }
    if (typeof saved !== "object" || !saved.q) saved = { q: {} };

    function persist() {
      try { localStorage.setItem(storageKey, JSON.stringify(saved)); } catch (e) {}
    }

    var questions = quiz.querySelectorAll(".q");
    var footer = document.createElement("div");
    footer.className = "quiz-footer";

    var score = document.createElement("p");
    score.className = "quiz-score";
    score.setAttribute("aria-live", "polite");

    var resetBtn = document.createElement("button");
    resetBtn.type = "button";
    resetBtn.className = "quiz-reset";
    resetBtn.textContent = "↺ Reset quiz for review";
    resetBtn.hidden = true;

    footer.appendChild(score);
    footer.appendChild(resetBtn);
    quiz.appendChild(footer);

    var qControllers = [];

    function updateScore() {
      var firstTry = 0, answered = 0, touched = 0;
      qControllers.forEach(function (c) {
        if (c.state.wrong.length > 0 || c.state.solved) touched++;
        if (c.state.solved) {
          answered++;
          if (c.state.first) firstTry++;
        }
      });
      score.textContent = "First-try score: " + firstTry + " / " + questions.length +
        (answered === questions.length && questions.length > 0 ? " — done." : "");
      resetBtn.hidden = touched === 0;
    }

    questions.forEach(function (q, qi) {
      var answer = parseInt(q.dataset.answer, 10);
      var prompt = q.querySelector(".q-prompt");
      if (prompt) prompt.dataset.n = qi + 1;

      var status = document.createElement("div");
      status.className = "q-status";
      status.setAttribute("aria-live", "polite");
      var explain = q.querySelector(".q-explain");
      q.insertBefore(status, explain || null);

      var qState = saved.q[qi];
      if (!qState || !Array.isArray(qState.wrong)) {
        qState = { wrong: [], solved: false, first: false };
        saved.q[qi] = qState;
      }

      var buttons = [];
      var whys = [];
      var optionLis = q.querySelectorAll("ol.options > li");
      optionLis.forEach(function (li, i) {
        var why = (li.dataset.why || "").replace(/^\s*(Correct!?|Incorrect:?)\s*/i, "");
        whys.push(why);
        var btn = document.createElement("button");
        btn.type = "button";
        btn.className = "opt";
        btn.innerHTML = li.innerHTML;
        li.innerHTML = "";
        li.appendChild(btn);
        buttons.push(btn);

        btn.addEventListener("click", function () {
          if (qState.solved) return;
          if (i === answer) {
            qState.solved = true;
            qState.first = (qState.wrong.length === 0);
            persist();
            renderQuestion();
            updateScore();
          } else {
            if (qState.wrong.indexOf(i) === -1) qState.wrong.push(i);
            persist();
            renderQuestion(i);
            updateScore();
          }
        });
      });

      function renderQuestion(lastWrongIdx) {
        buttons.forEach(function (b, idx) {
          var isWrong = qState.wrong.indexOf(idx) !== -1;
          var isRight = qState.solved && idx === answer;
          b.classList.toggle("wrong", isWrong);
          b.classList.toggle("right", isRight);
          b.disabled = qState.solved || isWrong;
        });
        q.classList.toggle("solved", !!qState.solved);
        if (qState.solved) {
          var prefix = qState.first ? "<strong>Correct, first try!</strong> " : "<strong>Correct!</strong> ";
          status.innerHTML = prefix + (whys[answer] || "");
        } else if (qState.wrong.length > 0) {
          var wIdx = typeof lastWrongIdx === "number" ? lastWrongIdx : qState.wrong[qState.wrong.length - 1];
          status.innerHTML = "<strong>Not quite.</strong> " + (whys[wIdx] || "Think again.");
        } else {
          status.innerHTML = "";
        }
      }

      renderQuestion();
      qControllers.push({ state: qState, render: renderQuestion });
    });

    resetBtn.addEventListener("click", function () {
      saved = { q: {} };
      qControllers.forEach(function (c, qi) {
        c.state.wrong = [];
        c.state.solved = false;
        c.state.first = false;
        saved.q[qi] = c.state;
        c.render();
      });
      try { localStorage.removeItem(storageKey); } catch (e) {}
      updateScore();
    });

    updateScore();
  });
})();
