/**
 * OOD Practice Runner Engine (2027 /teach Edition)
 * Powers client-side code execution, Guided vs. Blank Whiteboard modes,
 * 45-minute 5-phase interview timer, flexible error/async assertions,
 * progressive hints, and localStorage mastery tracking.
 */

class PracticeRunner {
  constructor(config) {
    this.storageKey = config.id || 'ood-lesson-code';
    this.initialCode = (config.initialCode || '').trim();
    this.solutionCode = (config.solutionCode || '').trim();
    this.testSuite = config.testSuite || [];
    this.hints = config.hints || [];
    this.whiteboardCode = (config.whiteboardCode || this.buildDefaultWhiteboardStub()).trim() + '\n';

    this.modeKey = `${this.storageKey}:mode`;
    this.whiteboardStorageKey = `${this.storageKey}:whiteboard`;
    this.progressKey = `ood-progress-practice:${this.storageKey}`;
    this.mode = localStorage.getItem(this.modeKey) === 'whiteboard' ? 'whiteboard' : 'guided';

    this.timerTotalSec = 45 * 60;
    this.timerRemainingSec = this.timerTotalSec;
    this.timerInterval = null;

    this.editorEl = document.getElementById(config.editorId || 'codeEditor');
    this.consoleEl = document.getElementById(config.consoleId || 'consoleOutput');
    this.testResultsEl = document.getElementById(config.testResultsId || 'testResults');
    this.summaryBadgeEl = document.getElementById(config.summaryBadgeId || 'testSummaryBadge');
    this.runBtn = document.getElementById(config.runBtnId || 'runCodeBtn');
    this.resetBtn = document.getElementById(config.resetBtnId || 'resetCodeBtn');
    this.solutionBtn = document.getElementById(config.solutionBtnId || 'solutionBtn');

    this.init();
  }

  extractDeclaredSymbols(code) {
    const exports = [];
    for (const m of code.matchAll(/class\s+([A-Za-z0-9_$]+)/g)) exports.push(m[1]);
    for (const m of code.matchAll(/function\s+([A-Za-z0-9_$]+)/g)) exports.push(m[1]);
    for (const m of code.matchAll(/(?:const|let|var)\s+([A-Za-z0-9_$]+)\s*=/g)) exports.push(m[1]);
    return [...new Set(exports)];
  }

  buildDefaultWhiteboardStub() {
    const symbols = this.extractDeclaredSymbols(this.initialCode);
    return [
      '/**',
      ' * 45-Minute Blank Whiteboard Mode (Desirable Difficulty / Retrieval Practice)',
      ' * Implement the domain classes and methods from the Senior Challenge specification above',
      ' * without relying on pre-written TODO scaffolding.',
      ' *',
      ` * Expected top-level symbols: ${symbols.join(', ')}`,
      ' */',
      '',
      '// Start designing your domain contracts and invariants below:',
      ''
    ].join('\n');
  }

  getActiveStorageKey() {
    return this.mode === 'whiteboard' ? this.whiteboardStorageKey : this.storageKey;
  }

  getDefaultCodeForMode() {
    return this.mode === 'whiteboard' ? this.whiteboardCode : this.initialCode;
  }

  init() {
    if (!this.editorEl) return;

    this.injectInterviewControls();
    this.loadEditorForCurrentMode();

    this.editorEl.addEventListener('input', () => {
      localStorage.setItem(this.getActiveStorageKey(), this.editorEl.value);
    });

    this.editorEl.addEventListener('keydown', (e) => {
      if (e.key === 'Tab') {
        e.preventDefault();
        const start = this.editorEl.selectionStart;
        const end = this.editorEl.selectionEnd;
        this.editorEl.value = this.editorEl.value.substring(0, start) + '  ' + this.editorEl.value.substring(end);
        this.editorEl.selectionStart = this.editorEl.selectionEnd = start + 2;
        localStorage.setItem(this.getActiveStorageKey(), this.editorEl.value);
      }
    });

    // Global Cmd+Enter / Ctrl+Enter shortcut across ALL lessons
    window.addEventListener('keydown', (e) => {
      if ((e.metaKey || e.ctrlKey) && e.key === 'Enter') {
        e.preventDefault();
        this.runTests();
      }
    });

    if (this.runBtn) {
      this.runBtn.addEventListener('click', () => this.runTests());
    }

    if (this.resetBtn) {
      this.resetBtn.addEventListener('click', () => {
        const label = this.mode === 'whiteboard' ? 'Blank Whiteboard stub' : 'Guided TODO template';
        if (confirm(`Reset your ${label} back to its clean starting state?`)) {
          const fresh = this.getDefaultCodeForMode();
          this.editorEl.value = fresh;
          localStorage.setItem(this.getActiveStorageKey(), fresh);
          this.clearConsole();
          this.renderInitialTestView();
          this.logToConsole(`Editor reset to ${label}.`, 'warn');
        }
      });
    }

    if (this.solutionBtn) {
      this.solutionBtn.addEventListener('click', () => {
        if (confirm('Load the canonical Senior Solution into the current editor buffer?')) {
          this.editorEl.value = this.solutionCode;
          localStorage.setItem(this.getActiveStorageKey(), this.solutionCode);
          this.logToConsole('Canonical Senior Solution loaded. Running verification suite...', 'success');
          this.runTests({ isSolutionReveal: true });
        }
      });
    }

    this.renderInitialTestView();
    this.setupHints();
  }

  injectInterviewControls() {
    const studio = this.editorEl.closest('.practice-studio');
    if (!studio || studio.querySelector('.interview-sim-bar')) return;

    const bar = document.createElement('div');
    bar.className = 'interview-sim-bar';
    bar.innerHTML = `
      <div class="sim-mode-group">
        <span class="sim-label">Practice Mode:</span>
        <button type="button" class="mode-pill ${this.mode === 'guided' ? 'active' : ''}" data-mode="guided" title="Structured starter template with inline TODO prompts">
          Guided Scaffold
        </button>
        <button type="button" class="mode-pill ${this.mode === 'whiteboard' ? 'active' : ''}" data-mode="whiteboard" title="Blank slate retrieval practice — build classes from specification alone">
          Blank Whiteboard
        </button>
      </div>
      <div class="sim-timer-group">
        <span class="timer-phase-badge" id="timerPhaseBadge">45-Min Mock Clock</span>
        <span class="timer-readout" id="timerReadout">45:00</span>
        <button type="button" class="timer-btn" id="timerToggleBtn">Start</button>
        <button type="button" class="timer-btn" id="timerResetBtn">Reset</button>
      </div>
    `;

    const header = studio.querySelector('.studio-header');
    if (header && header.nextSibling) {
      studio.insertBefore(bar, header.nextSibling);
    } else {
      studio.prepend(bar);
    }

    bar.querySelectorAll('.mode-pill').forEach((btn) => {
      btn.addEventListener('click', () => {
        const nextMode = btn.getAttribute('data-mode');
        if (nextMode === this.mode) return;
        this.mode = nextMode;
        localStorage.setItem(this.modeKey, this.mode);
        bar.querySelectorAll('.mode-pill').forEach((b) => b.classList.toggle('active', b.getAttribute('data-mode') === this.mode));
        this.loadEditorForCurrentMode();
        this.renderInitialTestView();
        this.clearConsole();
        this.logToConsole(
          this.mode === 'whiteboard'
            ? 'Switched to Blank Whiteboard Mode. Design classes from memory and requirements!'
            : 'Switched to Guided Scaffold Mode. Your whiteboard buffer is safely preserved.',
          'log'
        );
      });
    });

    const toggleBtn = bar.querySelector('#timerToggleBtn');
    const resetBtn = bar.querySelector('#timerResetBtn');
    toggleBtn.addEventListener('click', () => this.toggleTimer(toggleBtn));
    resetBtn.addEventListener('click', () => this.resetTimer(toggleBtn));
  }

  loadEditorForCurrentMode() {
    const saved = localStorage.getItem(this.getActiveStorageKey());
    this.editorEl.value = saved !== null ? saved : this.getDefaultCodeForMode();
  }

  toggleTimer(toggleBtn) {
    if (this.timerInterval) {
      clearInterval(this.timerInterval);
      this.timerInterval = null;
      toggleBtn.textContent = 'Resume';
      return;
    }
    toggleBtn.textContent = 'Pause';
    this.updateTimerUI();
    this.timerInterval = setInterval(() => {
      if (this.timerRemainingSec > 0) {
        this.timerRemainingSec--;
        this.updateTimerUI();
      } else {
        clearInterval(this.timerInterval);
        this.timerInterval = null;
        toggleBtn.textContent = 'Done';
        this.logToConsole('⏰ 45-minute interview window complete! Run final verification and summarize trade-offs.', 'warn');
      }
    }, 1000);
  }

  resetTimer(toggleBtn) {
    if (this.timerInterval) {
      clearInterval(this.timerInterval);
      this.timerInterval = null;
    }
    this.timerRemainingSec = this.timerTotalSec;
    toggleBtn.textContent = 'Start';
    const readout = document.getElementById('timerReadout');
    const phase = document.getElementById('timerPhaseBadge');
    if (readout) {
      readout.textContent = '45:00';
      readout.className = 'timer-readout';
    }
    if (phase) phase.textContent = '45-Min Mock Clock';
  }

  updateTimerUI() {
    const readout = document.getElementById('timerReadout');
    const phase = document.getElementById('timerPhaseBadge');
    if (!readout || !phase) return;

    const mins = Math.floor(this.timerRemainingSec / 60);
    const secs = this.timerRemainingSec % 60;
    readout.textContent = `${String(mins).padStart(2, '0')}:${String(secs).padStart(2, '0')}`;

    const elapsedMin = (this.timerTotalSec - this.timerRemainingSec) / 60;
    if (elapsedMin < 7) {
      phase.textContent = '00–07m: Scope & Invariants';
      readout.className = 'timer-readout';
    } else if (elapsedMin < 18) {
      phase.textContent = '07–18m: Domain Contracts';
      readout.className = 'timer-readout';
    } else if (elapsedMin < 32) {
      phase.textContent = '18–32m: Core Logic';
      readout.className = 'timer-readout';
    } else if (elapsedMin < 40) {
      phase.textContent = '32–40m: Concurrency & Races';
      readout.className = 'timer-readout timer-warn';
    } else {
      phase.textContent = '40–45m: Scale & Trade-offs';
      readout.className = 'timer-readout timer-danger';
    }
  }

  clearConsole() {
    if (this.consoleEl) this.consoleEl.innerHTML = '';
  }

  logToConsole(msg, type = 'log') {
    if (!this.consoleEl) return;
    const line = document.createElement('div');
    line.className = `console-line console-${type}`;
    const timestamp = new Date().toLocaleTimeString([], { hour12: false, hour: '2-digit', minute: '2-digit', second: '2-digit' });
    line.textContent = `[${timestamp}] ${typeof msg === 'object' ? JSON.stringify(msg, null, 2) : msg}`;
    this.consoleEl.appendChild(line);
    this.consoleEl.scrollTop = this.consoleEl.scrollHeight;
  }

  renderInitialTestView() {
    if (!this.testResultsEl) return;
    this.testResultsEl.innerHTML = '';
    this.testSuite.forEach((t, i) => {
      const item = document.createElement('div');
      item.className = 'test-case-item';
      item.id = `test-item-${i}`;
      item.innerHTML = `
        <div class="test-case-header">
          <span>Test ${i + 1}: ${t.name}</span>
          <span class="badge" style="background: rgba(255,255,255,0.08); color: var(--text-muted);">Ready</span>
        </div>
      `;
      this.testResultsEl.appendChild(item);
    });
    if (this.summaryBadgeEl) {
      this.summaryBadgeEl.className = 'test-summary-badge';
      this.summaryBadgeEl.style.background = 'rgba(255,255,255,0.08)';
      this.summaryBadgeEl.textContent = `0 / ${this.testSuite.length} Passed`;
    }
  }

  verifyThrownError(caughtErr, expectedMatcher, msg) {
    if (!expectedMatcher) return;
    if (typeof expectedMatcher === 'function') {
      const matchesType = (caughtErr instanceof expectedMatcher) || (caughtErr && caughtErr.name === expectedMatcher.name);
      if (!matchesType) {
        throw new Error(
          `${msg || 'Wrong error type'}: Expected ${expectedMatcher.name}, got ${caughtErr ? caughtErr.name || caughtErr.constructor.name : 'unknown'}`
        );
      }
      return;
    }
    const errStr = (caughtErr && caughtErr.message) ? caughtErr.message : String(caughtErr);
    if (expectedMatcher instanceof RegExp) {
      if (!expectedMatcher.test(errStr)) {
        throw new Error(`${msg || 'Error pattern mismatch'}: Expected ${expectedMatcher}, got "${errStr}"`);
      }
    } else if (typeof expectedMatcher === 'string') {
      if (!errStr.toLowerCase().includes(expectedMatcher.toLowerCase())) {
        throw new Error(`${msg || 'Error message mismatch'}: Expected message mentioning "${expectedMatcher}", got "${errStr}"`);
      }
    }
  }

  async runTests(options = {}) {
    this.clearConsole();
    this.logToConsole(`Executing ${this.testSuite.length} assertions (${this.mode === 'whiteboard' ? 'Blank Whiteboard' : 'Guided'} mode)...`, 'log');

    const userCode = this.editorEl.value;
    const originalConsole = { log: console.log, warn: console.warn, error: console.error };

    const formatArgs = (args) => args.map((a) => (typeof a === 'object' ? JSON.stringify(a) : String(a))).join(' ');
    console.log = (...args) => { this.logToConsole(formatArgs(args), 'log'); originalConsole.log(...args); };
    console.warn = (...args) => { this.logToConsole(formatArgs(args), 'warn'); originalConsole.warn(...args); };
    console.error = (...args) => { this.logToConsole(formatArgs(args), 'error'); originalConsole.error(...args); };

    let passCount = 0;
    const results = [];
    const startTime = performance.now();

    try {
      const exportSymbols = [...new Set([
        ...this.extractDeclaredSymbols(this.initialCode),
        ...this.extractDeclaredSymbols(this.solutionCode),
        ...this.extractDeclaredSymbols(userCode)
      ])];
      const exportMap = exportSymbols
        .map((name) => `"${name}": typeof ${name} !== 'undefined' ? ${name} : undefined`)
        .join(',\n');

      const sandboxFn = new Function(`${userCode}\nreturn {\n${exportMap}\n};`);
      let exportedScope;
      try {
        exportedScope = sandboxFn();
      } catch (err) {
        throw new Error(`Syntax/Runtime error in your code: ${err.message}`);
      }

      const self = this;
      const assert = {
        strictEqual: (actual, expected, msg) => {
          if (actual !== expected) {
            throw new Error(`${msg || 'Assertion failed'}: Expected ${JSON.stringify(expected)}, got ${JSON.stringify(actual)}`);
          }
        },
        deepEqual: (actual, expected, msg) => {
          if (JSON.stringify(actual) !== JSON.stringify(expected)) {
            throw new Error(`${msg || 'Deep equal failed'}: Expected ${JSON.stringify(expected)}, got ${JSON.stringify(actual)}`);
          }
        },
        isTrue: (value, msg) => {
          if (value !== true) throw new Error(msg || `Expected true, got ${JSON.stringify(value)}`);
        },
        isFalse: (value, msg) => {
          if (value !== false) throw new Error(msg || `Expected false, got ${JSON.stringify(value)}`);
        },
        throws: (fn, expectedMatcher, msg) => {
          let didThrow = false;
          let caughtErr;
          try {
            const maybePromise = fn();
            if (maybePromise && typeof maybePromise.then === 'function') {
              throw new Error('Use assert.throwsAsync for async functions.');
            }
          } catch (e) {
            if (e && e.message === 'Use assert.throwsAsync for async functions.') throw e;
            didThrow = true;
            caughtErr = e;
          }
          if (!didThrow) {
            throw new Error(msg || 'Expected function to throw an error, but it returned normally.');
          }
          self.verifyThrownError(caughtErr, expectedMatcher, msg);
        },
        throwsAsync: async (asyncFn, expectedMatcher, msg) => {
          let didThrow = false;
          let caughtErr;
          try {
            await asyncFn();
          } catch (e) {
            didThrow = true;
            caughtErr = e;
          }
          if (!didThrow) {
            throw new Error(msg || 'Expected async function to reject/throw, but it resolved normally.');
          }
          self.verifyThrownError(caughtErr, expectedMatcher, msg);
        }
      };

      for (let i = 0; i < this.testSuite.length; i++) {
        const testDef = this.testSuite[i];
        try {
          await testDef.fn(exportedScope, assert);
          passCount++;
          results.push({ name: testDef.name, passed: true, errorMessage: null });
        } catch (testErr) {
          results.push({ name: testDef.name, passed: false, errorMessage: testErr.message });
        }
      }
    } catch (topLevelErr) {
      this.logToConsole(`Execution Fatal Error: ${topLevelErr.message}`, 'error');
      results.push({ name: 'Compilation & Setup', passed: false, errorMessage: topLevelErr.message });
    } finally {
      console.log = originalConsole.log;
      console.warn = originalConsole.warn;
      console.error = originalConsole.error;
    }

    const duration = (performance.now() - startTime).toFixed(1);
    this.renderTestResults(results, passCount, duration, options);
  }

  renderTestResults(results, passCount, duration, options = {}) {
    if (!this.testResultsEl) return;
    this.testResultsEl.innerHTML = '';

    results.forEach((res) => {
      const item = document.createElement('div');
      item.className = 'test-case-item';
      item.style.borderColor = res.passed ? 'rgba(16, 185, 129, 0.4)' : 'rgba(244, 63, 94, 0.4)';
      item.innerHTML = `
        <div class="test-case-header">
          <span>${res.name}</span>
          <span class="badge" style="${res.passed ? 'background: rgba(16, 185, 129, 0.2); color: var(--accent-emerald)' : 'background: rgba(244, 63, 94, 0.2); color: var(--accent-rose)'}">
            ${res.passed ? '✓ PASSED' : '✕ FAILED'}
          </span>
        </div>
        ${res.errorMessage ? `<div class="test-case-error">${res.errorMessage}</div>` : ''}
      `;
      this.testResultsEl.appendChild(item);
    });

    const total = this.testSuite.length;
    const allPass = passCount === total && total > 0;

    if (this.summaryBadgeEl) {
      this.summaryBadgeEl.textContent = `${passCount} / ${total} Passed (${duration}ms)`;
      this.summaryBadgeEl.className = `test-summary-badge ${allPass ? 'all-pass' : 'has-fail'}`;
    }

    if (allPass) {
      const prev = JSON.parse(localStorage.getItem(this.progressKey) || '{}');
      localStorage.setItem(this.progressKey, JSON.stringify({
        passed: passCount,
        total,
        whiteboardPassed: prev.whiteboardPassed || (this.mode === 'whiteboard' && !options.isSolutionReveal),
        revealedSolution: Boolean(options.isSolutionReveal && !prev.passed),
        completedAt: new Date().toISOString()
      }));
      window.dispatchEvent(new CustomEvent('ood:progress-updated'));
      this.logToConsole(`🎉 All ${total} tests passed in ${duration}ms! Now try switching to Blank Whiteboard Mode or answering the quizzes below.`, 'success');
    } else {
      this.logToConsole(`⚠️ ${total - passCount} test(s) failed. Inspect the failing invariant in the right pane.`, 'warn');
    }
  }

  setupHints() {
    const hintContainer = document.getElementById('hintButtonsRow');
    const hintContent = document.getElementById('hintContentBox');
    if (!hintContainer || !hintContent || !this.hints.length) return;

    hintContainer.innerHTML = '';
    this.hints.forEach((hintText, index) => {
      const btn = document.createElement('button');
      btn.type = 'button';
      btn.className = 'hint-btn';
      btn.textContent = `Hint ${index + 1}`;
      btn.addEventListener('click', () => {
        hintContainer.querySelectorAll('.hint-btn').forEach((b) => b.classList.remove('active'));
        btn.classList.add('active');
        hintContent.innerHTML = `<strong>💡 Hint ${index + 1}:</strong> ${hintText}`;
        hintContent.classList.add('show');
      });
      hintContainer.appendChild(btn);
    });
  }
}

window.PracticeRunner = PracticeRunner;
