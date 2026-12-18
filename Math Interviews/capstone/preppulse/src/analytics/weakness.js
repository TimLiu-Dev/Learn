/**
 * PrepPulse · analytics/weakness.js (Capstone Module 16B: Telemetry & Storage)
 * Computes per-topic accuracy, average time, and weakest topics using an injectable
 * storage adapter (localStorage in browser, in-memory map in tests).
 */
(function (root, factory) {
  const mod = factory();
  if (typeof module === "object" && module.exports) module.exports = mod;
  else ((root.PrepPulse = root.PrepPulse || {}).analytics = root.PrepPulse.analytics || {}).weakness = mod;
})(typeof self !== "undefined" ? self : this, function () {
  "use strict";

  const STORAGE_KEY = "preppulse_history_v1";

  function createMemoryStorage() {
    const store = new Map();
    return {
      getItem: (k) => (store.has(k) ? store.get(k) : null),
      setItem: (k, v) => store.set(k, String(v))
    };
  }

  function loadHistory(storage) {
    try {
      const raw = storage.getItem(STORAGE_KEY);
      return raw ? JSON.parse(raw) : { sessions: [], ratings: {} };
    } catch (_) {
      return { sessions: [], ratings: {} };
    }
  }

  function saveSession(storage, sessionSummary, ratings) {
    const hist = loadHistory(storage);
    hist.sessions.unshift(sessionSummary);
    hist.sessions = hist.sessions.slice(0, 30);
    if (ratings) hist.ratings = ratings;
    storage.setItem(STORAGE_KEY, JSON.stringify(hist));
    return hist;
  }

  /**
   * Aggregate response history across sessions into sorted topic stats (weakest first).
   */
  function analyzeTopics(responses) {
    const byTopic = new Map();
    for (const r of responses) {
      const t = r.topic || "general";
      if (!byTopic.has(t)) byTopic.set(t, { topic: t, attempts: 0, correct: 0, totalTimeSec: 0 });
      const entry = byTopic.get(t);
      entry.attempts += 1;
      if (r.correct) entry.correct += 1;
      entry.totalTimeSec += r.timeSec || 0;
    }

    return Array.from(byTopic.values())
      .map((e) => ({
        topic: e.topic,
        attempts: e.attempts,
        correct: e.correct,
        accuracyPct: e.attempts ? Math.round((e.correct / e.attempts) * 100) : 0,
        avgTimeSec: e.attempts ? Math.round((e.totalTimeSec / e.attempts) * 10) / 10 : 0
      }))
      .sort((a, b) => a.accuracyPct - b.accuracyPct || b.avgTimeSec - a.avgTimeSec);
  }

  return { STORAGE_KEY, createMemoryStorage, loadHistory, saveSession, analyzeTopics };
});
