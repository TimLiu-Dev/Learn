/**
 * PrepPulse · miis/interpreter.js (Capstone Module 9: MINI-MIIS Evaluator & Trace)
 * Canonical MINI-MIIS rules (mirrors Lessons 0008 & 0009):
 *  1) Strict LEFT-TO-RIGHT evaluation for all binary operators (no * before + precedence);
 *     parentheses override left-to-right order.
 *  2) '#' is integer floor division (Math.floor(a / b)); '_' is string concatenation.
 *  3) Leading-numeric string coercion in math operators: "12abc" -> 12, "abc" -> 0.
 *  4) Statements: SET <VAR> = <expr>;   WRITE <expr>;
 */
(function (root, factory) {
  const mod = factory(root);
  if (typeof module === "object" && module.exports) module.exports = mod;
  else ((root.PrepPulse = root.PrepPulse || {}).miis = root.PrepPulse.miis || {}).interpreter = mod;
})(typeof self !== "undefined" ? self : this, function (root) {
  "use strict";

  function getLexer() {
    if (typeof require === "function" && typeof module === "object") {
      return require("./lexer");
    }
    return root.PrepPulse.miis.lexer;
  }

  /**
   * Coerce a MINI-MIIS value to a number using leading-numeric-prefix rules.
   * Examples: 7 -> 7, "12abc" -> 12, " -4.5x" -> -4.5, "abc" -> 0.
   */
  function toMiisNumber(val) {
    if (typeof val === "number") return val;
    const m = /^\s*([+-]?\d+(?:\.\d+)?)/.exec(String(val));
    return m ? Number(m[1]) : 0;
  }

  function applyOp(op, left, right) {
    if (op === "_") return String(left) + String(right);
    const a = toMiisNumber(left);
    const b = toMiisNumber(right);
    if (op === "+") return a + b;
    if (op === "-") return a - b;
    if (op === "*") return a * b;
    if (op === "/") {
      if (b === 0) throw new Error("Division by zero");
      return a / b;
    }
    if (op === "#") {
      if (b === 0) throw new Error("Division by zero");
      return Math.floor(a / b);
    }
    throw new Error(`Unknown operator: ${op}`);
  }

  /**
   * Evaluate a token slice strictly left-to-right (supporting parentheses).
   */
  function evalTokens(tokens, env) {
    let idx = 0;

    function parseAtom() {
      const t = tokens[idx];
      if (!t) throw new Error("Unexpected end of expression");
      if (t.type === "NUMBER" || t.type === "STRING") {
        idx++;
        return t.value;
      }
      if (t.type === "IDENT") {
        idx++;
        if (!(t.value in env)) throw new Error(`Undefined variable: ${t.value}`);
        return env[t.value];
      }
      if (t.type === "LPAREN") {
        idx++;
        const inner = parseLeftToRight();
        if (!tokens[idx] || tokens[idx].type !== "RPAREN") {
          throw new Error("Expected closing ')'");
        }
        idx++;
        return inner;
      }
      if (t.type === "OP" && t.value === "-") {
        idx++;
        return -toMiisNumber(parseAtom());
      }
      throw new Error(`Unexpected token: ${t.type} (${t.value})`);
    }

    function parseLeftToRight() {
      let acc = parseAtom();
      while (idx < tokens.length && tokens[idx].type === "OP") {
        const op = tokens[idx].value;
        idx++;
        const rhs = parseAtom();
        acc = applyOp(op, acc, rhs);
      }
      return acc;
    }

    const val = parseLeftToRight();
    if (idx !== tokens.length) {
      throw new Error(`Unexpected trailing token: ${tokens[idx].value}`);
    }
    return val;
  }

  /**
   * Execute a MINI-MIIS program and return outputs, final variables, and step trace.
   * @param {string} src
   * @returns {{outputs:string[], env:Object, trace:Array<{step:number, stmt:string, value:any, envSnapshot:Object}>}}
   */
  function runProgram(src) {
    const { tokenize } = getLexer();
    const allTokens = tokenize(src);

    // Split on SEMI
    const stmts = [];
    let cur = [];
    for (const tok of allTokens) {
      if (tok.type === "SEMI") {
        if (cur.length) stmts.push(cur);
        cur = [];
      } else {
        cur.push(tok);
      }
    }
    if (cur.length) stmts.push(cur);

    const env = {};
    const outputs = [];
    const trace = [];

    stmts.forEach((stmt, stepIdx) => {
      const head = stmt[0];
      if (!head || head.type !== "IDENT") throw new Error("Statement must begin with SET or WRITE");

      if (head.value === "SET") {
        const target = stmt[1];
        const eq = stmt[2];
        if (!target || target.type !== "IDENT" || !eq || eq.type !== "ASSIGN") {
          throw new Error("Invalid SET syntax (expected: SET VAR = expr;)");
        }
        const val = evalTokens(stmt.slice(3), env);
        env[target.value] = val;
        trace.push({
          step: stepIdx + 1,
          stmt: `SET ${target.value}`,
          value: val,
          envSnapshot: { ...env }
        });
      } else if (head.value === "WRITE") {
        const val = evalTokens(stmt.slice(1), env);
        outputs.push(String(val));
        trace.push({
          step: stepIdx + 1,
          stmt: "WRITE",
          value: String(val),
          envSnapshot: { ...env }
        });
      } else {
        throw new Error(`Unknown command: ${head.value}`);
      }
    });

    return { outputs, env, trace };
  }

  return { toMiisNumber, evalTokens, runProgram };
});
