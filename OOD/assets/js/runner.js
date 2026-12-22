/**
 * OOD Practice Runner Engine (2027 /teach Edition)
 * Guided vs. Blank Whiteboard modes, 45-minute 5-phase interview timer, hints, mastery tracking.
 *
 * Two lab languages:
 *   Kotlin     - assets/katas/NNNN.js. Compiled and run by JetBrains' Playground server, which
 *                rejects file:// pages, so the course must be served (Open Course.command).
 *   JavaScript - the lesson's inline testSuite. Runs offline in the page. Not every lesson has one.
 */

const KOTLIN_API = 'https://api.kotlinlang.org';
const KOTLIN_FALLBACK_VERSION = '2.5.0';

// Sent with every Kotlin run, next to the learner's Solution.kt and the kata's Tests.kt.
const KOTLIN_HARNESS = `
fun test(name: String, block: () -> Unit) {
    val line = try { block(); "PASS|" + name }
        catch (e: NotImplementedError) { "FAIL|" + name + "|Still a TODO()" }
        catch (e: Throwable) { "FAIL|" + name + "|" + (e.message ?: e.toString()).replace("\\n", " ") }
    println("@@" + line)
}
fun expectEquals(expected: Any?, actual: Any?, why: String = "") {
    if (expected != actual) throw AssertionError((if (why.isEmpty()) "" else why + ": ") + "expected " + expected + ", got " + actual)
}
fun expectTrue(value: Boolean, why: String) { if (!value) throw AssertionError(why) }
inline fun <reified E : Throwable> expectThrows(why: String, block: () -> Unit) {
    try { block() } catch (e: Throwable) {
        if (e is NotImplementedError) throw e
        if (e is E) return
        throw AssertionError(why + ": expected " + E::class.simpleName + ", got " + e)
    }
    throw AssertionError(why + ": expected " + E::class.simpleName + ", nothing was thrown")
}
/** Starts n real threads together and waits for them; rethrows the first failure. */
fun race(n: Int, block: (Int) -> Unit) {
    val gate = java.util.concurrent.CountDownLatch(1)
    val failure = java.util.concurrent.atomic.AtomicReference<Throwable?>()
    val threads = List(n) { i -> kotlin.concurrent.thread(isDaemon = true) {
        gate.await()
        try { block(i) } catch (e: Throwable) { failure.compareAndSet(null, e) }
    } }
    gate.countDown()
    threads.forEach { it.join(4000) }
    if (threads.any { it.isAlive }) throw AssertionError("Deadlock: threads still blocked after 4s")
    failure.get()?.let { throw it }
}
`;

const escapeHTML = (v) => String(v).replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
const JS_RESERVED = new Set('break case catch class const continue debugger default delete do else export extends finally for function if import in instanceof new return super switch this throw try typeof var void while with yield let static enum await null true false'.split(' '));

class PracticeRunner {
  constructor(config) {
    this.storageKey = config.id || 'ood-lesson-code';
    this.testSuite = config.testSuite || [];
    this.hints = config.hints || [];

    const kata = (window.KOTLIN_KATAS || {})[(this.storageKey.match(/\d{4}/) || [])[0]];
    this.sources = {};
    if (kata) this.sources.kotlin = { initial: kata.starter.trim(), solution: kata.solution.trim(), tests: kata.tests };
    if (this.testSuite.length) this.sources.js = { initial: config.initialCode.trim(), solution: config.solutionCode.trim() };

    this.canRunKotlin = typeof location !== 'undefined' && location.protocol !== 'file:';
    this.langKey = 'ood-lab-language';
    const preferred = localStorage.getItem(this.langKey) || (this.canRunKotlin ? 'kotlin' : 'js');
    this.lang = this.sources[preferred] ? preferred : Object.keys(this.sources)[0];

    this.modeKey = `${this.storageKey}:mode`;
    this.progressKey = `ood-progress-practice:${this.storageKey}`;
    this.mode = localStorage.getItem(this.modeKey) === 'whiteboard' ? 'whiteboard' : 'guided';

    this.timerTotalSec = 45 * 60;
    this.timerRemainingSec = this.timerTotalSec;
    this.timerInterval = null;
    this.running = false;

    this.editorEl = document.getElementById(config.editorId || 'codeEditor');
    this.consoleEl = document.getElementById(config.consoleId || 'consoleOutput');
    this.testResultsEl = document.getElementById(config.testResultsId || 'testResults');
    this.summaryBadgeEl = document.getElementById(config.summaryBadgeId || 'testSummaryBadge');
    this.runBtn = document.getElementById(config.runBtnId || 'runCodeBtn');
    this.resetBtn = document.getElementById(config.resetBtnId || 'resetCodeBtn');
    this.solutionBtn = document.getElementById(config.solutionBtnId || 'solutionBtn');

    this.init();
  }

  get initialCode() { return this.sources[this.lang].initial; }

  get solutionCode() { return this.sources[this.lang].solution; }

  get testNames() {
    return this.lang === 'kotlin'
      ? [...this.sources.kotlin.tests.matchAll(/\b(?:test|imageTest)\("([^"]+)"[,)]/g)].map((m) => m[1])
      : this.testSuite.map((t) => t.name);
  }

  extractDeclaredSymbols(code) {
    // Comments go first: "// a class for ..." would otherwise export the reserved word "for".
    const bare = code.replace(/\/\*[\s\S]*?\*\//g, '').replace(/(^|\s)\/\/.*$/gm, '$1');
    const names = [
      ...bare.matchAll(/\bclass\s+([A-Za-z_$][\w$]*)/g),
      ...bare.matchAll(/\bfunction\s+([A-Za-z_$][\w$]*)/g),
      ...bare.matchAll(/\b(?:const|let|var)\s+([A-Za-z_$][\w$]*)\s*=/g)
    ].map((m) => m[1]);
    return [...new Set(names)].filter((n) => !JS_RESERVED.has(n));
  }

  buildWhiteboardStub() {
    const signatures = this.lang === 'kotlin'
      ? this.initialCode.split('\n')
        .filter((l) => /^\s*(\/\/|@|sealed|data|enum|value|abstract|open|class|interface|object|fun|suspend|operator|infix|override|va[lr])\b/.test(l) || /^\s*(\/\/|@)/.test(l))
        .map((l) => l.replace(/\s*((get\(\)\s*)?=\s*TODO\(.*|\{\s*(TODO\(.*)?)$/, ''))
      : this.initialCode.split('\n').filter((l) => /^(class|function|const)\s/.test(l)).map((l) => l.replace(/\s*(\{|=.*)$/, ''));
    return [
      '/*',
      ' * Blank whiteboard: start with your own class sketch, then write the code.',
      ' * The rules, and the names the tests call:',
      ' *',
      ...signatures.map((l) => ` *   ${l}`),
      ' */',
      '',
      ''
    ].join('\n');
  }

  getActiveStorageKey() {
    return this.storageKey + (this.lang === 'kotlin' ? ':kt' : '') + (this.mode === 'whiteboard' ? ':whiteboard' : '');
  }

  getDefaultCodeForMode() {
    return this.mode === 'whiteboard' ? this.buildWhiteboardStub() : this.initialCode;
  }

  init() {
    if (!this.editorEl || !this.lang) return;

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
        const backupKey = `${this.getActiveStorageKey()}:mine`;
        const mine = localStorage.getItem(backupKey);
        if (mine !== null) {
          this.editorEl.value = mine;
          localStorage.setItem(this.getActiveStorageKey(), mine);
          localStorage.removeItem(backupKey);
          this.updateSolutionButton();
          return;
        }
        if (!confirm('Show the reference solution? Your code is kept, and one click brings it back.')) return;
        localStorage.setItem(backupKey, this.editorEl.value);
        this.editorEl.value = this.solutionCode;
        localStorage.setItem(this.getActiveStorageKey(), this.solutionCode);
        this.updateSolutionButton();
        this.runTests();
      });
    }

    this.renderInitialTestView();
    this.setupHints();
  }

  updateSolutionButton() {
    if (!this.solutionBtn) return;
    const hasBackup = localStorage.getItem(`${this.getActiveStorageKey()}:mine`) !== null;
    this.solutionBtn.textContent = hasBackup ? 'Back to My Code' : 'Reveal Solution';
  }

  injectInterviewControls() {
    const studio = this.editorEl.closest('.practice-studio');
    if (!studio || studio.querySelector('.interview-sim-bar')) return;

    const bar = document.createElement('div');
    bar.className = 'interview-sim-bar';
    const langPills = Object.keys(this.sources).map((key) => `
        <button type="button" class="mode-pill ${this.lang === key ? 'active' : ''}" data-lang="${key}">
          ${key === 'kotlin' ? 'Kotlin' : 'JavaScript (offline)'}
        </button>`).join('');
    bar.innerHTML = `
      <div class="sim-mode-group">
        <span class="sim-label">Language:</span>${langPills}
      </div>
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

    bar.querySelectorAll('[data-mode]').forEach((btn) => {
      btn.addEventListener('click', () => {
        const nextMode = btn.getAttribute('data-mode');
        if (nextMode === this.mode) return;
        this.mode = nextMode;
        localStorage.setItem(this.modeKey, this.mode);
        bar.querySelectorAll('[data-mode]').forEach((b) => b.classList.toggle('active', b.getAttribute('data-mode') === this.mode));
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

    bar.querySelectorAll('[data-lang]').forEach((btn) => {
      btn.addEventListener('click', () => {
        this.lang = btn.getAttribute('data-lang');
        localStorage.setItem(this.langKey, this.lang);
        bar.querySelectorAll('[data-lang]').forEach((b) => b.classList.toggle('active', b === btn));
        this.loadEditorForCurrentMode();
        this.clearConsole();
        this.renderInitialTestView();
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
    this.updateSolutionButton();
    const label = document.querySelector('.editor-toolbar span');
    if (label) label.textContent = this.lang === 'kotlin' ? 'Kotlin (runs on the JetBrains Playground server)' : 'JavaScript (runs offline in this page)';
    if (this.lang === 'kotlin' && !this.canRunKotlin) {
      this.logToConsole('Kotlin needs the served course: close this tab and double-click "Open Course.command" in the OOD folder.', 'warn');
    }
  }

  toggleTimer(toggleBtn) {
    if (this.timerInterval) {
      clearInterval(this.timerInterval);
      this.timerInterval = null;
      toggleBtn.textContent = 'Resume';
      return;
    }
    if (this.timerRemainingSec === 0) return;
    toggleBtn.textContent = 'Pause';
    this.updateTimerUI();
    // Count against a deadline: background tabs throttle setInterval, so tick-counting runs slow.
    const deadline = Date.now() + this.timerRemainingSec * 1000;
    this.timerInterval = setInterval(() => {
      this.timerRemainingSec = Math.max(0, Math.round((deadline - Date.now()) / 1000));
      this.updateTimerUI();
      if (this.timerRemainingSec === 0) {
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
      phase.textContent = '00–07m: Requirements';
      readout.className = 'timer-readout';
    } else if (elapsedMin < 10) {
      phase.textContent = '07–10m: Entities & Relationships';
      readout.className = 'timer-readout';
    } else if (elapsedMin < 22) {
      phase.textContent = '10–22m: Class Design';
      readout.className = 'timer-readout';
    } else if (elapsedMin < 35) {
      phase.textContent = '22–35m: Implementation';
      readout.className = 'timer-readout timer-warn';
    } else {
      phase.textContent = '35–45m: Trace, Extend, Races';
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
    this.testNames.forEach((name, i) => {
      const item = document.createElement('div');
      item.className = 'test-case-item';
      item.id = `test-item-${i}`;
      item.innerHTML = `
        <div class="test-case-header">
          <span>Test ${i + 1}: ${escapeHTML(name)}</span>
          <span class="badge" style="background: rgba(255,255,255,0.08); color: var(--text-muted);">Ready</span>
        </div>
      `;
      this.testResultsEl.appendChild(item);
    });
    if (this.summaryBadgeEl) {
      this.summaryBadgeEl.className = 'test-summary-badge';
      this.summaryBadgeEl.style.background = 'rgba(255,255,255,0.08)';
      this.summaryBadgeEl.textContent = `0 / ${this.testNames.length} Passed`;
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

  async runTests() {
    if (this.running) return;
    this.running = true;
    if (this.runBtn) this.runBtn.disabled = true;
    this.clearConsole();
    try {
      await (this.lang === 'kotlin' ? this.runKotlinTests(this.editorEl.value) : this.runJsTests(this.editorEl.value));
    } finally {
      this.running = false;
      if (this.runBtn) this.runBtn.disabled = false;
    }
  }

  async runKotlinTests(userCode) {
    if (!this.canRunKotlin) {
      this.logToConsole('Kotlin cannot run from a file:// page. Double-click "Open Course.command" in the OOD folder.', 'error');
      return;
    }
    this.logToConsole('Compiling Kotlin (usually 2-6 seconds)...');
    const startTime = performance.now();
    const file = (name, text) => ({ name, text, publicId: '' });
    let response;
    try {
      const versions = await fetch(`${KOTLIN_API}/versions`).then((res) => res.json()).catch(() => []);
      const version = (versions.find((v) => v.latestStable) || { version: KOTLIN_FALLBACK_VERSION }).version;
      const res = await fetch(`${KOTLIN_API}/api/${version}/compiler/run`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({
          args: '',
          confType: 'java',
          files: [file('Solution.kt', userCode), file('Tests.kt', this.sources.kotlin.tests), file('Harness.kt', KOTLIN_HARNESS)]
        })
      });
      if (!res.ok) throw new Error(`HTTP ${res.status}`);
      response = await res.json();
    } catch (err) {
      this.logToConsole(`Could not reach the Kotlin server (${err.message}). Check your connection, or use the JavaScript lab where the lesson has one.`, 'error');
      return;
    }

    const names = this.testNames;
    const errors = Object.entries(response.errors || {})
      .flatMap(([name, list]) => list.filter((e) => e.severity === 'ERROR').map((e) => ({ name, ...e })));
    if (errors.length) {
      errors.forEach((e) => this.logToConsole(`${e.name}:${e.interval.start.line + 1}  ${e.message}`, 'error'));
      if (errors.every((e) => e.name !== 'Solution.kt')) {
        this.logToConsole('Your code compiles, but the tests cannot find a name or signature they need. Compare with the spec.', 'warn');
      }
      this.renderTestResults(names.map((name) => ({ name, passed: false, errorMessage: 'Not run: compile error (see console)' })), 0, 0);
      return;
    }

    const found = new Map();
    const output = (response.text || '').replace(/<\/?(outStream|errStream)>/g, '')
      .replace(/&lt;/g, '<').replace(/&gt;/g, '>').replace(/&amp;/g, '&');
    output.split('\n').forEach((line) => {
      const m = line.match(/^@@(PASS|FAIL)\|([^|]*)\|?(.*)$/);
      if (m) found.set(m[2], { name: m[2], passed: m[1] === 'PASS', errorMessage: m[3] || null });
      else if (line.trim()) this.logToConsole(line);
    });
    if (response.exception) this.logToConsole(`${response.exception.fullName}: ${response.exception.message}`, 'error');
    const results = names.map((name) => found.get(name) || { name, passed: false, errorMessage: 'Did not finish (timeout or crash)' });
    this.renderTestResults(results, results.filter((x) => x.passed).length, (performance.now() - startTime).toFixed(0));
  }

  async runJsTests(userCode) {
    this.logToConsole(`Running ${this.testSuite.length} tests...`);
    const originalConsole = { log: console.log, warn: console.warn, error: console.error };

    const formatArgs = (args) => args.map((a) => {
      try { return typeof a === 'object' ? JSON.stringify(a) : String(a); } catch (_) { return String(a); }
    }).join(' ');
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
    this.renderTestResults(results, passCount, duration);
  }

  renderTestResults(results, passCount, duration) {
    if (!this.testResultsEl) return;
    this.testResultsEl.innerHTML = '';

    results.forEach((res) => {
      const item = document.createElement('div');
      item.className = 'test-case-item';
      item.style.borderColor = res.passed ? 'rgba(16, 185, 129, 0.4)' : 'rgba(244, 63, 94, 0.4)';
      item.innerHTML = `
        <div class="test-case-header">
          <span>${escapeHTML(res.name)}</span>
          <span class="badge" style="${res.passed ? 'background: rgba(16, 185, 129, 0.2); color: var(--accent-emerald)' : 'background: rgba(244, 63, 94, 0.2); color: var(--accent-rose)'}">
            ${res.passed ? '✓ PASSED' : '✕ FAILED'}
          </span>
        </div>
        ${res.errorMessage ? `<div class="test-case-error">${escapeHTML(res.errorMessage)}</div>` : ''}
      `;
      this.testResultsEl.appendChild(item);
    });

    const total = this.testNames.length;
    const allPass = passCount === total && total > 0;

    if (this.summaryBadgeEl) {
      this.summaryBadgeEl.textContent = `${passCount} / ${total} Passed (${duration}ms)`;
      this.summaryBadgeEl.className = `test-summary-badge ${allPass ? 'all-pass' : 'has-fail'}`;
    }

    if (allPass && this.editorEl.value.trim() === this.solutionCode) {
      this.logToConsole('That is the reference solution, so it earns no credit. Read it, go back to your code, and write it yourself.', 'warn');
    } else if (allPass) {
      const prev = JSON.parse(localStorage.getItem(this.progressKey) || '{}');
      localStorage.setItem(this.progressKey, JSON.stringify({
        passed: passCount,
        total,
        kotlinPassed: Boolean(prev.kotlinPassed || this.lang === 'kotlin'),
        whiteboardPassed: Boolean(prev.whiteboardPassed || this.mode === 'whiteboard'),
        completedAt: new Date().toISOString()
      }));
      window.dispatchEvent(new CustomEvent('ood:progress-updated'));
      this.logToConsole(this.mode === 'whiteboard'
        ? `All ${total} tests pass from a blank page. Now explain the design out loud in two minutes.`
        : `All ${total} tests pass. Come back in 2-3 days and redo it in Blank Whiteboard mode.`, 'success');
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
