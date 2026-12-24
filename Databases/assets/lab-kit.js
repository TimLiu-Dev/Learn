// Shared lab grader: runs the learner's SQL and the reference solution on the same data
// (plus changed copies of it, so hardcoded answers fail) and compares what comes out.
(function () {
  "use strict";

  function stripComments(sql) {
    return sql.replace(/--[^\n]*/g, " ").replace(/\/\*[\s\S]*?\*\//g, " ");
  }

  function show(result) {
    if (!result) return "no rows";
    const rows = result.values.slice(0, 6).map((r) => "(" + r.map((v) => (v === null ? "NULL" : v)).join(", ") + ")");
    return `${result.columns.join(", ")}: ${rows.join(" ") || "0 rows"}${result.values.length > 6 ? " ..." : ""}`;
  }

  function sameResult(a, b) {
    if (!a || !b) return !a && !b;
    const names = (r) => r.columns.map((c) => c.toLowerCase()).join("|");
    const round = (v) => (typeof v === "number" ? Math.round(v * 1e6) / 1e6 : v);
    return names(a) === names(b) && JSON.stringify(a.values.map((r) => r.map(round))) === JSON.stringify(b.values.map((r) => r.map(round)));
  }

  /*
   * solution: reference SQL
   * probes:   [{ label, sql, mustFail }] run after the learner's SQL. Leave out to compare the last SELECT instead.
   * variants: [{ label, sql }] extra data changes applied before the learner's SQL
   * mustUse:  [{ label, re }] checked against the SQL without comments
   */
  function compareWith({ solution, probes, variants = [], mustUse = [] }) {
    return function verify(SQL, userSql, setupSql) {
      const checks = [];
      const code = stripComments(userSql);
      mustUse.forEach((m) => checks.push({ label: m.label, passed: m.re.test(code) }));

      function run(sql, variantSql) {
        const db = new SQL.Database();
        try {
          if (setupSql.trim()) db.run(setupSql);
          if (variantSql) db.run(variantSql);
          const out = db.exec(sql);
          if (!probes) return [out[out.length - 1]];
          return probes.map((p) => {
            try {
              return db.exec(p.sql)[0];
            } catch (err) {
              return { columns: ["error"], values: [[p.mustFail ? "rejected" : err.message]] };
            }
          });
        } finally {
          db.close();
        }
      }

      [{ label: "", sql: "" }].concat(variants).forEach((v) => {
        const suffix = v.label ? ` (${v.label})` : "";
        const expected = run(solution, v.sql);
        let got;
        try {
          got = run(userSql, v.sql);
        } catch (err) {
          checks.push({ label: `Your SQL runs${suffix}`, passed: false, detail: err.message });
          return;
        }
        expected.forEach((want, i) => {
          const passed = sameResult(want, got[i]);
          const label = probes ? probes[i].label : "Result matches the expected columns, rows and order";
          checks.push({
            label: label + suffix,
            passed,
            detail: passed ? "" : `Expected ${show(want)} but got ${show(got[i])}`,
          });
        });
      });

      return { passed: checks.every((c) => c.passed), checks };
    };
  }

  window.LabKit = { compareWith };
})();
