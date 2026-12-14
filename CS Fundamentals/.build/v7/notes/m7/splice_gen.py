"""Copies the Gen class from tools/GenEvents.java into check/Check.java between GEN-BEGIN/GEN-END."""
import re
W = "/Users/tl/Documents/Learns/CS Fundamentals/projects/m7"
g = open(W + "/tools/GenEvents.java").read()
block = g[g.index("    // ---- BEGIN Gen"):g.index("    // ---- END Gen ----")]
block = block.split("\n", 1)[1]  # drop the BEGIN comment line
c = open(W + "/check/Check.java").read()
a = c.index("// GEN-BEGIN"); a = c.index("\n", a) + 1
b = c.index("// GEN-END")
c = c[:a] + block + c[b:]
open(W + "/check/Check.java", "w").write(c)
print("spliced", block.count("\n"), "lines")
