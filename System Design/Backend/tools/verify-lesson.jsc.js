#!/usr/bin/env node
/**
 * Usage:
 *   /Users/tl/.local/bin/node tools/verify-lesson.jsc.js lessons/0019-....html [lessons/0020-....html ...]
 *
 * Verifies for every lesson HTML file:
 *   1. Valid JS in every inline <script> (no SyntaxError)
 *   2. CodeRunner: solutionCode passes ALL tests (awaiting async testFns!); starterCode fails >= 1 test; has id & successMessage
 *   3. QuizEngine (>= 3 quizzes): exact equal word count across all options; non-empty rationales; not all quizzes using identical correctIndex
 *   4. Zero raw LaTeX ($...$, $$...$$, \$) in HTML prose outside <script>, <pre>, <code>
 *   5. All relative href/src targets exist on disk + .lesson-pager present
 */
const fs = require('fs');
const path = require('path');

const files = process.argv.slice(2).filter(a => a !== '--');
if (files.length === 0) {
  console.error('Usage: node tools/verify-lesson.jsc.js <lesson.html> [...]');
  process.exit(1);
}

async function verifyFile(filePath) {
  const absPath = path.resolve(filePath);
  const relName = path.basename(absPath);
  const html = fs.readFileSync(absPath, 'utf8');
  let ok = true;
  const issues = [];

  // 1. Check raw LaTeX in HTML body outside <script>, <pre>, <code>
  const stripped = html
    .replace(/<script\b[^>]*>[\s\S]*?<\/script>/gi, '')
    .replace(/<pre\b[^>]*>[\s\S]*?<\/pre>/gi, '')
    .replace(/<code\b[^>]*>[\s\S]*?<\/code>/gi, '');
  const latexMatches = stripped.match(/(\$\$[^$]+\$\$|\$[^$\n]{1,120}\$|\\\$)/g);
  if (latexMatches && latexMatches.length > 0) {
    ok = false;
    issues.push(`RAW_LATEX (${latexMatches.length}): ${latexMatches.slice(0, 4).join(' | ')}`);
  }

  // 2. Check relative links & assets (skip missing sibling lessons only if --skip-links passed)
  const skipLinks = process.env.SKIP_LINK_EXISTS === '1';
  const linkRe = /\b(href|src)="([^"]+)"/g;
  let m;
  while ((m = linkRe.exec(html)) !== null) {
    const url = m[2];
    if (/^(https?:|mailto:|#|javascript:)/.test(url)) continue;
    const cleanUrl = url.split('#')[0];
    if (!cleanUrl) continue;
    const target = path.resolve(path.dirname(absPath), cleanUrl);
    if (!skipLinks && !fs.existsSync(target)) {
      ok = false;
      issues.push(`BROKEN_${m[1].toUpperCase()}: ${url}`);
    }
  }

  if (!html.includes('lesson-pager')) {
    ok = false;
    issues.push('MISSING_LESSON_PAGER (.lesson-pager footer nav)');
  }

  // 3. Extract and evaluate inline scripts
  const runners = [];
  const quizzes = [];
  const scriptRe = /<script>([\s\S]*?)<\/script>/gi;
  let sm;
  while ((sm = scriptRe.exec(html)) !== null) {
    const code = sm[1];
    try {
      const fn = new Function('CodeRunner', 'QuizEngine', 'document', 'window', code);
      const mockDoc = { getElementById: () => null, querySelectorAll: () => [] };
      const mockWin = {};
      fn(
        function (id, opts) { runners.push({ containerId: id, opts }); },
        function (id, q) { quizzes.push({ containerId: id, q }); },
        mockDoc,
        mockWin
      );
    } catch (e) {
      ok = false;
      issues.push(`SCRIPT_SYNTAX_OR_EVAL_ERROR: ${e.message}`);
    }
  }

  if (runners.length < 1) {
    ok = false;
    issues.push('NO_CODERUNNER_FOUND');
  }

  // 4. Verify CodeRunner(s) with async testFn support
  for (const r of runners) {
    if (!r.opts.id) {
      ok = false;
      issues.push(`[${r.containerId}] missing options.id`);
    }
    if (!r.opts.successMessage) {
      ok = false;
      issues.push(`[${r.containerId}] missing options.successMessage`);
    }
    const syms = Array.from(new Set((r.opts.tests || []).map(t => t.exportSymbol).filter(Boolean)));
    for (const mode of ['solutionCode', 'starterCode']) {
      let pass = 0;
      const fails = [];
      for (const t of r.opts.tests) {
        try {
          const ex = new Function(`${r.opts[mode]}\n; return { ${syms.join(', ')} };`)();
          await t.testFn(ex);
          pass++;
        } catch (e) {
          fails.push(`${t.name} -> ${e.message}`);
        }
      }
      if (mode === 'solutionCode' && pass !== r.opts.tests.length) {
        ok = false;
        issues.push(`[${r.opts.id}] solutionCode failed (${pass}/${r.opts.tests.length}): ${fails.join('; ')}`);
      }
      if (mode === 'starterCode' && pass === r.opts.tests.length) {
        ok = false;
        issues.push(`[${r.opts.id}] starterCode passed ALL ${pass}/${r.opts.tests.length} tests (must fail >= 1)`);
      }
    }
  }

  // 5. Verify Quizzes
  if (quizzes.length < 3) {
    ok = false;
    issues.push(`TOO_FEW_QUIZZES: found ${quizzes.length}, expected >= 3`);
  }
  const correctIndices = [];
  for (const z of quizzes) {
    if (!z.q.id) {
      ok = false;
      issues.push(`[quiz ${z.containerId}] missing quiz id`);
    }
    const wc = z.q.options.map(o => o.text.trim().split(/\s+/).length);
    const same = wc.every(w => w === wc[0]);
    if (!same) {
      ok = false;
      issues.push(`[quiz ${z.containerId}] WORD_COUNT_MISMATCH: [${wc.join(', ')}]`);
    }
    if (z.q.options.some(o => !o.rationale || o.rationale.trim().length < 10)) {
      ok = false;
      issues.push(`[quiz ${z.containerId}] missing/short option rationale`);
    }
    if (typeof z.q.correctIndex === 'number') {
      correctIndices.push(z.q.correctIndex);
    }
  }
  if (correctIndices.length >= 3 && correctIndices.every(c => c === correctIndices[0])) {
    ok = false;
    issues.push(`UNIFORM_CORRECT_INDEX: all ${correctIndices.length} quizzes use correctIndex=${correctIndices[0]} (must vary positions)`);
  }

  console.log(`${ok ? 'PASS' : 'FAIL'} | ${relName} (runners=${runners.length}, quizzes=${quizzes.length}, ci=[${correctIndices.join(',')}])`);
  for (const iss of issues) {
    console.log(`   - ${iss}`);
  }
  return ok;
}

(async () => {
  let allOk = true;
  for (const f of files) {
    const res = await verifyFile(f);
    if (!res) allOk = false;
  }
  process.exit(allOk ? 0 : 1);
})();
