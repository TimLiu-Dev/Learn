// Mobile System Design 2027 - In-Browser Interactive Code Practice Runner
document.addEventListener('DOMContentLoaded', () => {
  const playgrounds = document.querySelectorAll('.playground-box');

  playgrounds.forEach((box, index) => {
    const boxId = box.dataset.exerciseId || `exercise-${index}`;
    const editor = box.querySelector('.code-editor');
    const runBtn = box.querySelector('.btn-run');
    const hintBtn = box.querySelector('.btn-hint');
    const solutionBtn = box.querySelector('.btn-solution');
    const resetBtn = box.querySelector('.btn-reset');
    const consoleOutput = box.querySelector('.console-output');
    const hintBox = box.querySelector('.hint-box');
    const solutionBox = box.querySelector('.solution-box');
    const titleEl = box.querySelector('.playground-title');

    const updatePassBadge = (passed) => {
      if (!titleEl) return;
      let badge = titleEl.querySelector('.sandbox-pass-badge');
      if (passed) {
        if (!badge) {
          badge = document.createElement('span');
          badge.className = 'sandbox-pass-badge';
          badge.textContent = '✓ Passed';
          titleEl.appendChild(badge);
        }
      } else if (badge) {
        badge.remove();
      }
    };

    if (localStorage.getItem(`exercise_passed_${boxId}`) === 'true') {
      updatePassBadge(true);
    }

    // Enable Tab indentation inside textarea
    if (editor) {
      editor.addEventListener('keydown', (e) => {
        if (e.key === 'Tab') {
          e.preventDefault();
          const start = editor.selectionStart;
          const end = editor.selectionEnd;
          editor.value = editor.value.substring(0, start) + '  ' + editor.value.substring(end);
          editor.selectionStart = editor.selectionEnd = start + 2;
        }
      });

      // Restore user code from storage
      const savedCode = localStorage.getItem(`code_${boxId}`);
      if (savedCode) {
        editor.value = savedCode;
      }

      editor.addEventListener('input', () => {
        localStorage.setItem(`code_${boxId}`, editor.value);
      });
    }

    // Hint toggle
    let hintLevel = 0;
    const hints = hintBox ? hintBox.querySelectorAll('.hint-step') : [];
    if (hintBtn && hintBox) {
      hintBtn.addEventListener('click', () => {
        if (hints.length > 0) {
          hintBox.classList.add('show');
          if (hintLevel < hints.length) {
            hints[hintLevel].style.display = 'block';
            hintLevel++;
            hintBtn.textContent = hintLevel < hints.length
              ? `Next Hint (${hintLevel + 1}/${hints.length})`
              : 'All Hints Shown';
          }
        } else {
          hintBox.classList.toggle('show');
        }
      });
    }

    // Solution toggle & apply
    if (solutionBtn && solutionBox) {
      solutionBtn.addEventListener('click', () => {
        const isShown = solutionBox.classList.toggle('show');
        solutionBtn.textContent = isShown ? 'Hide Solution' : 'Reveal Solution';
      });

      const copySolutionBtn = solutionBox.querySelector('.btn-load-solution');
      if (copySolutionBtn && editor) {
        copySolutionBtn.addEventListener('click', () => {
          const solutionCode = solutionBox.querySelector('pre code').textContent.trim();
          editor.value = solutionCode;
          localStorage.setItem(`code_${boxId}`, editor.value);
          logToConsole(consoleOutput, "Loaded canonical solution into editor. Click 'Run & Check Code' to verify.", 'normal');
        });
      }
    }

    // Reset starter
    if (resetBtn && editor) {
      resetBtn.addEventListener('click', () => {
        const starter = box.dataset.starterCode;
        if (starter) {
          editor.value = starter.trim();
        }
        localStorage.removeItem(`code_${boxId}`);
        localStorage.removeItem(`exercise_passed_${boxId}`);
        updatePassBadge(false);

        // Reset hints & solution state
        hintLevel = 0;
        if (hintBox) {
          hintBox.classList.remove('show');
          hints.forEach(h => { h.style.display = 'none'; });
          if (hintBtn && hints.length > 0) {
            hintBtn.textContent = `Hint (1/${hints.length})`;
          }
        }
        if (solutionBox) {
          solutionBox.classList.remove('show');
          if (solutionBtn) solutionBtn.textContent = 'Reveal Solution';
        }

        if (consoleOutput) {
          logToConsole(consoleOutput, 'Editor reset to starter template.', 'normal');
        }
      });
    }

    // Execution & Verification
    if (runBtn && editor && consoleOutput) {
      runBtn.addEventListener('click', () => {
        executeExercise(box, boxId, editor.value, consoleOutput, updatePassBadge);
      });
    }
  });

  function logToConsole(targetEl, message, type = 'normal') {
    targetEl.className = 'console-output';
    if (type === 'success') targetEl.classList.add('success');
    if (type === 'failure') targetEl.classList.add('failure');
    targetEl.textContent = message;
  }

  // Extract top-level declared class/function identifiers so they bind to context
  function extractTopLevelSymbols(code) {
    const names = new Set();
    const regex = /(?:^|\n)\s*(?:export\s+)?(?:async\s+)?(?:class|function)\s+([A-Za-z_$][\w$]*)/g;
    let match;
    while ((match = regex.exec(code)) !== null) {
      names.add(match[1]);
    }
    return Array.from(names);
  }

  async function executeExercise(box, boxId, userCode, consoleEl, updatePassBadge) {
    const testSuiteFnName = box.dataset.testRunner;
    logToConsole(consoleEl, 'Executing test suite in isolated runtime...\n');

    const logs = [];
    const customConsole = {
      log: (...args) => logs.push(args.map(a => typeof a === 'object' ? JSON.stringify(a) : String(a)).join(' ')),
      warn: (...args) => logs.push('[WARN] ' + args.join(' ')),
      error: (...args) => logs.push('[ERROR] ' + args.join(' '))
    };

    try {
      const testRunnerFn = window[testSuiteFnName];
      if (typeof testRunnerFn !== 'function') {
        throw new Error(`Test runner '${testSuiteFnName}' is not defined.`);
      }

      const symbols = extractTopLevelSymbols(userCode);
      const exportLines = symbols
        .map(sym => `if (typeof ${sym} !== 'undefined') this.${sym} = ${sym};`)
        .join('\n');

      const userEnv = new Function('console', `${userCode}\n${exportLines}\nreturn this;`);
      const context = {};
      userEnv.call(context, customConsole);

      const testResults = await Promise.resolve(testRunnerFn(context, customConsole));

      let output = '';
      if (logs.length > 0) {
        output += '[Logs]\n' + logs.join('\n') + '\n\n';
      }

      if (testResults && testResults.passed) {
        localStorage.setItem(`exercise_passed_${boxId}`, 'true');
        updatePassBadge(true);
        window.dispatchEvent(new CustomEvent('course-progress-updated'));
        output += `✓ ALL TESTS PASSED (${testResults.total} assertions)\n`;
        output += `Summary: ${testResults.message || 'Architectural invariants satisfied!'}`;
        logToConsole(consoleEl, output, 'success');
      } else {
        output += `✗ TEST SUITE FAILED: ${testResults?.failedAssertion || 'Assertion failed'}\n`;
        if (testResults?.details) {
          output += `Detail: ${testResults.details}\n`;
        }
        output += 'Hint: Inspect edge-cases or click Hint for progressive guidance.';
        logToConsole(consoleEl, output, 'failure');
      }
    } catch (err) {
      let output = '';
      if (logs.length > 0) {
        output += '[Logs]\n' + logs.join('\n') + '\n\n';
      }
      output += `RUNTIME ERROR: ${err.message}`;
      logToConsole(consoleEl, output, 'failure');
    }
  }
});
