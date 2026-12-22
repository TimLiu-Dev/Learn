/**
 * PrepPulse · exam/stateMachine.js (Capstone Module 11: Timed Exam State Machine)
 * Pure reducer governing Epic Sprint, Epic Words, CCAT (18s pace), SHL, and
 * Quant (+1/-1 penalty) sessions.
 */
(function (root, factory) {
  const mod = factory();
  if (typeof module === "object" && module.exports) module.exports = mod;
  else ((root.PrepPulse = root.PrepPulse || {}).exam = root.PrepPulse.exam || {}).stateMachine = mod;
})(typeof self !== "undefined" ? self : this, function () {
  "use strict";

  const MODES = {
    epicSprint: { label: "Epic 2-Min Speed Sprint", durationSec: 120, rightPts: 1, wrongPts: 0, allowSkip: true, paceSec: null },
    epicWords:  { label: "Epic Word & Logic Problems", durationSec: 420, rightPts: 1, wrongPts: 0, allowSkip: true, paceSec: null },
    epicMiis:   { label: "Epic MIIS Spec Tracing", durationSec: 240, rightPts: 1, wrongPts: 0, allowSkip: true, paceSec: null },
    ccat:       { label: "CCAT Rapid Switching", durationSec: 180, rightPts: 1, wrongPts: 0, allowSkip: false, paceSec: 18 },
    shl:        { label: "SHL Verify & Data Tables", durationSec: 240, rightPts: 1, wrongPts: 0, allowSkip: false, paceSec: null },
    quant:      { label: "Quant Speed Sprint (+1/-1)", durationSec: 120, rightPts: 1, wrongPts: -1, allowSkip: false, paceSec: 6 }
  };

  /**
   * Create initial exam state.
   */
  function createExamState(modeKey, questions) {
    const mode = MODES[modeKey] || MODES.epicSprint;
    return {
      modeKey,
      mode,
      status: "running", // "running" | "finished"
      remainingSec: mode.durationSec,
      elapsedOnCurrentSec: 0,
      index: 0,
      questions,
      score: 0,
      correctCount: 0,
      wrongCount: 0,
      skippedCount: 0,
      responses: []
    };
  }

  /**
   * Pure state transition function.
   * Actions: { type: "TICK" } | { type: "ANSWER", isCorrect, given } | { type: "SKIP" } | { type: "FINISH" }
   */
  function reduceExam(state, action) {
    if (state.status === "finished") return state;

    if (action.type === "TICK") {
      const nextRemaining = Math.max(0, state.remainingSec - 1);
      return {
        ...state,
        remainingSec: nextRemaining,
        elapsedOnCurrentSec: state.elapsedOnCurrentSec + 1,
        status: nextRemaining === 0 ? "finished" : "running"
      };
    }

    if (action.type === "FINISH") {
      return { ...state, status: "finished" };
    }

    if (action.type === "SKIP") {
      if (!state.mode.allowSkip) return state;
      const q = state.questions[state.index];
      const nextIdx = state.index + 1;
      return {
        ...state,
        index: nextIdx,
        elapsedOnCurrentSec: 0,
        skippedCount: state.skippedCount + 1,
        status: nextIdx >= state.questions.length ? "finished" : "running",
        responses: [...state.responses, {
          topic: q ? q.topic : "general",
          prompt: q ? q.prompt : "",
          given: "",
          expected: q ? (q.answerDisplay || String(q.answer)) : "",
          explanation: q ? q.explanation : "",
          correct: false,
          skipped: true,
          timeSec: state.elapsedOnCurrentSec
        }]
      };
    }

    if (action.type === "ANSWER") {
      const q = state.questions[state.index];
      const delta = action.isCorrect ? state.mode.rightPts : state.mode.wrongPts;
      const nextIdx = state.index + 1;
      return {
        ...state,
        index: nextIdx,
        elapsedOnCurrentSec: 0,
        score: state.score + delta,
        correctCount: state.correctCount + (action.isCorrect ? 1 : 0),
        wrongCount: state.wrongCount + (action.isCorrect ? 0 : 1),
        status: nextIdx >= state.questions.length ? "finished" : "running",
        responses: [...state.responses, {
          topic: q ? q.topic : "general",
          prompt: q ? q.prompt : "",
          given: action.given,
          expected: q ? (q.answerDisplay || String(q.answer)) : "",
          explanation: q ? q.explanation : "",
          correct: Boolean(action.isCorrect),
          skipped: false,
          timeSec: state.elapsedOnCurrentSec
        }]
      };
    }

    return state;
  }

  return { MODES, createExamState, reduceExam };
});
