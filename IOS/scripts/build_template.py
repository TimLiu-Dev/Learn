#!/usr/bin/env python3
"""
Reusable HTML Lesson & Exercise Renderer (2027 Senior iOS Edition)
- Strictly HTML-escapes code blocks, quiz questions/options/reasons, and subtitles
- Dynamically generates hint buttons matching exact hint count
- Wires lesson completion toggle directly to index.html's progress tracker
"""

import html as html_lib


def render_lesson_html(data: dict) -> str:
    quizzes_html = ""
    for q_idx, q in enumerate(data["quizzes"]):
        opts_html = ""
        for opt_idx, opt in enumerate(q["options"]):
            esc_reason = html_lib.escape(opt["reason"], quote=True)
            esc_text = html_lib.escape(opt["text"], quote=False)
            opts_html += (
                f'            <button class="quiz-btn" data-reason="{esc_reason}">'
                f"{chr(65 + opt_idx)}. {esc_text}</button>\n"
            )

        esc_question = html_lib.escape(q["question"], quote=False)
        quizzes_html += f"""
        <div class="quiz-widget" id="quiz-{data['id']}-{q_idx+1}" data-correct="{q['correct_idx']}">
          <div class="quiz-question">Question {q_idx+1}: {esc_question}</div>
          <div class="quiz-options">
{opts_html}          </div>
          <div class="quiz-feedback"></div>
          <div class="quiz-breakdown" style="display:none;"></div>
        </div>
        """

    hints = data["exercise"]["hints"]
    hint_btns_html = ""
    hints_html = ""
    for h_idx, hint in enumerate(hints):
        hint_btns_html += (
            f'            <button class="hint-btn" type="button" data-hint="{h_idx+1}">'
            f"Hint {h_idx+1}</button>\n"
        )
        esc_hint = html_lib.escape(hint, quote=False)
        hints_html += (
            f'          <div class="hint-item hint-{h_idx+1}">'
            f"<strong>Hint {h_idx+1}:</strong> {esc_hint}</div>\n"
        )

    sources_html = ""
    for src in data["primary_sources"]:
        esc_url = html_lib.escape(src["url"], quote=True)
        esc_title = html_lib.escape(src["title"], quote=False)
        esc_desc = html_lib.escape(src["desc"], quote=False)
        sources_html += f'      <li><a href="{esc_url}" target="_blank" rel="noopener">{esc_title}</a> — {esc_desc}</li>\n'

    esc_title_tag = html_lib.escape(f"{data['lesson_num']}: {data['title']} (Senior iOS Engineering)", quote=False)
    esc_h1 = html_lib.escape(data["title"], quote=False)
    esc_subtitle = html_lib.escape(data["subtitle"], quote=False)
    esc_phase_title = html_lib.escape(data["phase_title"], quote=False)
    esc_lesson_num = html_lib.escape(data["lesson_num"], quote=False)
    esc_cheatsheet_title = html_lib.escape(data["cheatsheet_title"], quote=False)
    esc_ex_title = html_lib.escape(data["exercise"]["title"], quote=False)
    esc_starter = html_lib.escape(data["exercise"]["starter_code"], quote=False)
    esc_solution = html_lib.escape(data["exercise"]["solution_code"], quote=False)
    esc_coaching = html_lib.escape(data["coaching_prompt"], quote=False)

    return f"""<!DOCTYPE html>
<html lang="en">
<head>
  <meta charset="UTF-8">
  <meta name="viewport" content="width=device-width, initial-scale=1.0">
  <title>{esc_title_tag}</title>
  <link rel="stylesheet" href="../assets/style.css">
  <script src="../assets/quiz.js" defer></script>
  <script src="../assets/playground.js" defer></script>
</head>
<body>

  <!-- LESSON HEADER -->
  <header>
    <div class="lesson-meta">
      <span>{esc_phase_title}</span>
      <span>•</span>
      <span>{esc_lesson_num}</span>
    </div>
    <h1>{esc_h1}</h1>
    <p style="font-size: 1.1rem; color: var(--text-secondary); margin-bottom: 0.5rem;">
      {esc_subtitle}
    </p>
    <div class="lesson-header-bar">
      <p style="font-size: 0.85rem; color: var(--text-muted); margin-bottom: 0;">
        <a href="../index.html">← Master Curriculum &amp; Systems Legend</a> • <a href="{data['cheatsheet_url']}">📖 {esc_cheatsheet_title}</a> • <a href="../reference/glossary.html">📚 Systems Glossary</a>
      </p>
      <button type="button" class="btn btn-secondary complete-lesson-btn" data-lesson-id="chk-{data['id']}">☐ Mark Lesson Complete</button>
    </div>
  </header>

  <!-- ANCHOR CONCEPT -->
  <section>
    <h2>
      <span>🧠</span>
      <span>The Senior Android Anchor: Systems Comparison</span>
    </h2>
    {data['android_anchor_html']}
  </section>

  <!-- CORE KNOWLEDGE -->
  <section style="margin-top: 2rem;">
    <h2>
      <span>⚡</span>
      <span>Low-Level Core: How Swift Works Under the Hood</span>
    </h2>
    {data['core_sections_html']}
  </section>

  <!-- ANTI-PATTERN -->
  <section>
    <div class="callout warning">
      <strong>⚠️ Senior Failure Mode &amp; Anti-Pattern:</strong>
      {data['failure_mode_html']}
    </div>
  </section>

  <!-- INTERACTIVE QUIZZES -->
  <section>
    <h2>
      <span>🧪</span>
      <span>Knowledge Check: Systems Retrieval Practice</span>
    </h2>
    <p>
      Select the best answer. After choosing, an exhaustive breakdown will reveal why the correct answer holds and why each distractor fails.
    </p>
    {quizzes_html}
  </section>

  <!-- IN-HTML CODE PRACTICE PLAYGROUND -->
  <section>
    <h2>
      <span>💻</span>
      <span>In-Browser Swift 6 Practice &amp; Verification</span>
    </h2>
    <div class="practice-playground" id="pg-{data['id']}" data-exercise-path="exercises/{data['slug']}/practice.swift">
      <div class="playground-header">
        <div class="playground-title">
          <span>⚡</span>
          <span>Challenge: {esc_ex_title}</span>
        </div>
        <div class="playground-actions">
          <button class="btn btn-secondary reset-code-btn" type="button">↺ Reset</button>
          <button class="btn btn-primary run-code-btn" type="button">▶ Run &amp; Check</button>
        </div>
      </div>

      <p class="playground-instructions">
        {data['exercise']['instructions']}
      </p>

      <div class="code-editor-container">
        <textarea class="code-editor" spellcheck="false" autocomplete="off" autocapitalize="off">{esc_starter}</textarea>
      </div>

      <div class="terminal-container">
        <div class="terminal-header">
          <span>Console Output &amp; Test Assertions</span>
          <span class="status-indicator waiting">Ready to Run</span>
        </div>
        <pre class="terminal-output">Click "▶ Run &amp; Check" to compile and run tests against the Swift 6 compiler...</pre>
      </div>

      <!-- Progressive Hints -->
      <div class="hints-container">
        <div class="hints-header">
          <span>💡 Need a hint?</span>
          <div class="hint-buttons">
{hint_btns_html}          </div>
        </div>
        <div class="hint-content">
{hints_html}        </div>
      </div>

      <!-- Final Answer Reveal -->
      <details class="solution-details">
        <summary>🔑 Reveal Final Reference Solution &amp; Architecture Walkthrough</summary>
        <div class="solution-content">
          <pre><code>{esc_solution}</code></pre>
          <div class="solution-explanation">
            <strong>Senior Engineering Walkthrough:</strong>
            <p>{data['exercise']['solution_explanation']}</p>
          </div>
        </div>
      </details>
    </div>

    <div class="callout tip">
      <strong>Run standalone in terminal (Swift 6 strict mode):</strong>
      <pre><code>swift -swift-version 6 -module-cache-path /tmp/clang-module-cache exercises/{data['slug']}/practice.swift</code></pre>
    </div>
  </section>

  <!-- PRIMARY SOURCE -->
  <section style="margin-top: 2rem;">
    <h2>
      <span>📖</span>
      <span>Primary Source Recommendations</span>
    </h2>
    <ul>
{sources_html}    </ul>
  </section>

  <!-- REINFORCEMENT & FOLLOWUP -->
  <section class="callout">
    <strong>💬 Senior Architectural Coaching:</strong>
    <p style="margin-top: 0.5rem; margin-bottom: 0;">
      {esc_coaching} Remember: you can ask me any follow-up questions at any time in chat!
    </p>
  </section>

  <!-- NAVIGATION -->
  <div class="nav-buttons">
    <a href="{data['prev_url']}" class="nav-btn">← Previous</a>
    <button type="button" class="btn btn-secondary complete-lesson-btn" data-lesson-id="chk-{data['id']}">☐ Mark Lesson Complete</button>
    <a href="{data['next_url']}" class="nav-btn">Next Lesson →</a>
  </div>

  <footer class="footer">
    <span>{esc_phase_title} • {esc_lesson_num}</span>
    <span><a href="{data['cheatsheet_url']}">View Cheatsheet</a></span>
  </footer>

</body>
</html>
"""
