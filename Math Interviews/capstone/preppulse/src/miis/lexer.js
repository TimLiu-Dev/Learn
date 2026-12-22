/**
 * PrepPulse · miis/lexer.js (Capstone Module 8: MINI-MIIS Tokenizer)
 * Tokenizes MINI-MIIS source lines into typed tokens:
 * NUMBER, STRING, IDENT, OP (+, -, *, /, #, _), ASSIGN (=), LPAREN, RPAREN, SEMI.
 */
(function (root, factory) {
  const mod = factory();
  if (typeof module === "object" && module.exports) module.exports = mod;
  else ((root.PrepPulse = root.PrepPulse || {}).miis = root.PrepPulse.miis || {}).lexer = mod;
})(typeof self !== "undefined" ? self : this, function () {
  "use strict";

  const OPS = new Set(["+", "-", "*", "/", "#", "_"]);

  /**
   * Tokenize a MINI-MIIS program string.
   * @param {string} src
   * @returns {Array<{type:string, value:string|number}>}
   */
  function tokenize(src) {
    const tokens = [];
    let i = 0;
    while (i < src.length) {
      const ch = src[i];
      if (/\s/.test(ch)) { i++; continue; }
      if (ch === ";") { tokens.push({ type: "SEMI", value: ";" }); i++; continue; }
      if (ch === "(") { tokens.push({ type: "LPAREN", value: "(" }); i++; continue; }
      if (ch === ")") { tokens.push({ type: "RPAREN", value: ")" }); i++; continue; }
      if (ch === "=") { tokens.push({ type: "ASSIGN", value: "=" }); i++; continue; }
      if (OPS.has(ch)) { tokens.push({ type: "OP", value: ch }); i++; continue; }

      if (ch === '"') {
        let j = i + 1;
        let str = "";
        while (j < src.length && src[j] !== '"') {
          str += src[j++];
        }
        if (j >= src.length) throw new Error("Unterminated string literal");
        tokens.push({ type: "STRING", value: str });
        i = j + 1;
        continue;
      }

      if (/[0-9]/.test(ch)) {
        let j = i;
        let dots = 0;
        while (j < src.length && /[0-9.]/.test(src[j])) {
          if (src[j] === ".") dots++;
          j++;
        }
        const rawNum = src.slice(i, j);
        const parsed = Number(rawNum);
        if (dots > 1 || Number.isNaN(parsed)) {
          throw new Error(`Invalid numeric literal '${rawNum}' at index ${i}`);
        }
        tokens.push({ type: "NUMBER", value: parsed });
        i = j;
        continue;
      }

      if (/[A-Za-z]/.test(ch)) {
        let j = i;
        while (j < src.length && /[A-Za-z0-9]/.test(src[j])) j++;
        tokens.push({ type: "IDENT", value: src.slice(i, j).toUpperCase() });
        i = j;
        continue;
      }

      throw new Error(`Unexpected character '${ch}' at index ${i}`);
    }
    return tokens;
  }

  return { tokenize };
});
