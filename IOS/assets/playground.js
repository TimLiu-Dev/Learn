/**
 * Interactive In-Browser Swift 6 Practice Playground
 * - Connects to local serve.py (/api/run or http://127.0.0.1:8000/api/run)
 * - Autosaves drafts to localStorage so navigation never wipes code
 * - Syncs lesson completion directly with index.html's progress tracker
 */
document.addEventListener('DOMContentLoaded', () => {
  const PROGRESS_STORAGE_KEY = 'ios_curriculum_progress';
  const completeButtons = document.querySelectorAll('.complete-lesson-btn');

  function getProgressMap() {
    try {
      return JSON.parse(localStorage.getItem(PROGRESS_STORAGE_KEY) || '{}');
    } catch (e) {
      return {};
    }
  }

  function setLessonCompleted(lessonCheckId, completed) {
    if (!lessonCheckId) return;
    try {
      const state = getProgressMap();
      state[lessonCheckId] = completed;
      localStorage.setItem(PROGRESS_STORAGE_KEY, JSON.stringify(state));
    } catch (e) {}
    syncCompleteButtons();
  }

  function syncCompleteButtons() {
    const state = getProgressMap();
    completeButtons.forEach((btn) => {
      const chkId = btn.getAttribute('data-lesson-id');
      const isDone = Boolean(chkId && state[chkId]);
      btn.classList.toggle('completed', isDone);
      btn.innerText = isDone ? '✅ Lesson Completed' : '☐ Mark Lesson Complete';
    });
  }

  completeButtons.forEach((btn) => {
    btn.addEventListener('click', () => {
      const chkId = btn.getAttribute('data-lesson-id');
      const state = getProgressMap();
      setLessonCompleted(chkId, !state[chkId]);
    });
  });
  syncCompleteButtons();

  const playgrounds = document.querySelectorAll('.practice-playground');

  playgrounds.forEach((pg, pgIdx) => {
    const editor = pg.querySelector('.code-editor');
    const runBtn = pg.querySelector('.run-code-btn');
    const resetBtn = pg.querySelector('.reset-code-btn');
    const terminalOutput = pg.querySelector('.terminal-output');
    const statusIndicator = pg.querySelector('.status-indicator');
    const hintButtons = pg.querySelectorAll('.hint-btn');
    const exercisePath = pg.getAttribute('data-exercise-path') || '';
    const pgId = pg.id || `pg-${pgIdx}`;
    const draftKey = `ios_pg_draft_${pgId}`;
    const lessonCheckId = pgId.startsWith('pg-') ? `chk-${pgId.slice(3)}` : '';

    if (!editor) return;

    const initialCode = editor.value;

    // Restore autosaved draft if present
    try {
      const savedDraft = localStorage.getItem(draftKey);
      if (savedDraft !== null && savedDraft !== initialCode) {
        editor.value = savedDraft;
        if (statusIndicator) {
          statusIndicator.className = 'status-indicator waiting';
          statusIndicator.innerText = '💾 Draft Restored';
        }
      }
    } catch (e) {}

    // Autosave on edits
    editor.addEventListener('input', () => {
      try {
        if (editor.value === initialCode) {
          localStorage.removeItem(draftKey);
        } else {
          localStorage.setItem(draftKey, editor.value);
        }
      } catch (e) {}
    });

    // Support Tab key inside the editor
    editor.addEventListener('keydown', (e) => {
      if (e.key === 'Tab') {
        e.preventDefault();
        const start = editor.selectionStart;
        const end = editor.selectionEnd;
        editor.value = editor.value.substring(0, start) + '    ' + editor.value.substring(end);
        editor.selectionStart = editor.selectionEnd = start + 4;
        editor.dispatchEvent(new Event('input'));
      }
    });

    // Reset code to initial state
    if (resetBtn) {
      resetBtn.addEventListener('click', () => {
        if (confirm('Reset your code to the original starter challenge?')) {
          editor.value = initialCode;
          try {
            localStorage.removeItem(draftKey);
          } catch (e) {}
          if (statusIndicator) {
            statusIndicator.className = 'status-indicator waiting';
            statusIndicator.innerText = 'Reset to Starter';
          }
          if (terminalOutput) {
            terminalOutput.className = 'terminal-output';
            terminalOutput.innerText = 'Code reset. Click "▶ Run & Check" to compile and run tests...';
          }
        }
      });
    }

    // Progressive Hints toggle
    hintButtons.forEach((btn) => {
      btn.addEventListener('click', () => {
        const hintNum = btn.getAttribute('data-hint');
        const targetHint = pg.querySelector(`.hint-item.hint-${hintNum}`);

        if (targetHint) {
          const isCurrentlyVisible = targetHint.style.display === 'block';
          targetHint.style.display = isCurrentlyVisible ? 'none' : 'block';
          btn.classList.toggle('active', !isCurrentlyVisible);
        }
      });
    });

    // Run & Check execution
    if (runBtn) {
      runBtn.addEventListener('click', async () => {
        const userCode = editor.value;

        runBtn.disabled = true;
        const originalBtnText = runBtn.innerHTML;
        runBtn.innerHTML = '⏳ Compiling...';
        if (statusIndicator) {
          statusIndicator.className = 'status-indicator running';
          statusIndicator.innerText = 'Running Swift 6...';
        }
        if (terminalOutput) {
          terminalOutput.className = 'terminal-output';
          terminalOutput.innerText = 'Compiling and running assertions against Swift 6 (-swift-version 6)...\n';
        }

        const endpoint = window.location.protocol.startsWith('http')
          ? '/api/run'
          : 'http://127.0.0.1:8000/api/run';

        try {
          const controller = new AbortController();
          const timeoutId = setTimeout(() => controller.abort(), 28000);

          const response = await fetch(endpoint, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify({ code: userCode }),
            signal: controller.signal
          });
          clearTimeout(timeoutId);

          if (!response.ok) {
            throw new Error(`HTTP Error: ${response.status}`);
          }

          const result = await response.json();

          if (result.success) {
            if (statusIndicator) {
              statusIndicator.className = 'status-indicator success';
              statusIndicator.innerText = '✅ Tests Passed';
            }
            if (terminalOutput) {
              terminalOutput.className = 'terminal-output success';
              terminalOutput.innerText = result.output;
            }
            if (lessonCheckId) {
              setLessonCompleted(lessonCheckId, true);
            }
          } else {
            if (statusIndicator) {
              statusIndicator.className = 'status-indicator error';
              statusIndicator.innerText = '❌ Failed / Compilation Error';
            }
            if (terminalOutput) {
              terminalOutput.className = 'terminal-output error';
              terminalOutput.innerText = result.output;
            }
          }
        } catch (err) {
          handleOfflineExecution(userCode, terminalOutput, statusIndicator, exercisePath);
        } finally {
          runBtn.disabled = false;
          runBtn.innerHTML = originalBtnText;
        }
      });
    }
  });

  function handleOfflineExecution(userCode, terminalOutput, statusIndicator, exercisePath) {
    let msg = `⚠️ Local Swift 6 Compiler Server not connected.\n\n`;
    msg += `To enable live in-browser Swift 6 compilation:\n`;
    msg += `  1. In your terminal, run: python3 serve.py\n`;
    msg += `  2. Open lessons via: http://127.0.0.1:8000/lessons/...\n\n`;
    msg += `Or verify this exercise directly in your terminal:\n`;
    msg += `  swift -swift-version 6 -module-cache-path /tmp/clang-module-cache ${exercisePath || 'exercises/.../practice.swift'}\n\n`;
    msg += `─────────────────────────────────────────────────────────────\n`;
    msg += `🔍 Quick Static Code Inspection:\n`;

    const hasTodos = /TODO/i.test(userCode);
    const hasFatalError = /fatalError/i.test(userCode);

    if (hasTodos || hasFatalError) {
      if (statusIndicator) {
        statusIndicator.className = 'status-indicator warning';
        statusIndicator.innerText = '⚠️ Incomplete';
      }
      msg += `• Detected unfinished TODOs or fatalError stubs in your code.\n`;
      msg += `• Replace all TODO sections before running assertions.`;
    } else {
      if (statusIndicator) {
        statusIndicator.className = 'status-indicator waiting';
        statusIndicator.innerText = 'Ready in Terminal';
      }
      msg += `• No obvious TODO markers found!\n`;
      msg += `• Execute in terminal or start serve.py to verify with Swift 6.`;
    }

    if (terminalOutput) {
      terminalOutput.className = 'terminal-output warning';
      terminalOutput.innerText = msg;
    }
  }
});
