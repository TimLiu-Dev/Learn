/* ==========================================================================
   Reusable Language Tabs Component (./assets/lang-tabs.js)
   Synced across a page via localStorage (kotlin | java | python)
   Defaults to "kotlin" for Android-Primary + Generalist/Backend Ready track
   ========================================================================== */
(function () {
  const PREF_KEY = "ai_interview_course_lang_pref";

  function applyLang(lang) {
    document.querySelectorAll(".lang-tabs").forEach((group) => {
      const targetBtn = group.querySelector(`[data-lang="${lang}"]`);
      if (!targetBtn) return;
      group.querySelectorAll("[data-lang]").forEach((btn) => {
        btn.classList.toggle("active", btn.getAttribute("data-lang") === lang);
      });
      group.querySelectorAll("[data-lang-panel]").forEach((panel) => {
        panel.hidden = panel.getAttribute("data-lang-panel") !== lang;
      });
    });
  }

  function initLangTabs() {
    let saved = "kotlin";
    try {
      saved = localStorage.getItem(PREF_KEY) || "kotlin";
    } catch (_) {}

    document.querySelectorAll(".lang-tabs").forEach((group) => {
      group.querySelectorAll("[data-lang]").forEach((btn) => {
        btn.addEventListener("click", () => {
          const lang = btn.getAttribute("data-lang");
          try {
            localStorage.setItem(PREF_KEY, lang);
          } catch (_) {}
          applyLang(lang);
        });
      });
    });

    applyLang(saved);
  }

  document.addEventListener("DOMContentLoaded", initLangTabs);
})();
