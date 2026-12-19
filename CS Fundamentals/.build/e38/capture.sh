#!/bin/bash
# Re-captures every output shown in E38 into runs/ (JDK 26, kotlinc 2.4.20). Timings in Parallel vary.
# Usage: bash ".build/e38/capture.sh", then rebuild the lesson (see fill.py).
set -u
E="$(cd "$(dirname "$0")" && pwd)"; R="$E/runs"; mkdir -p "$R"
export KOTLINC="${KOTLINC:-$E/../tools/kotlinc/bin/kotlinc}"
sysctl machdep.cpu.brand_string hw.cachelinesize hw.perflevel0.l1dcachesize hw.perflevel0.l2cachesize \
       hw.perflevel1.l1dcachesize hw.perflevel1.l2cachesize > "$R/sysctl.txt"
same() {   # $1 = dir, $2 = name: run Kotlin and Java, keep the Kotlin output, check Java matches
  (cd "$1" && "$E/../bin/run.sh" "$2.kt" 2>&1 | sed 1d > "$R/$2.txt")
  (cd "$1" && java "$2.java" 2>&1) | cmp -s - "$R/$2.txt" && echo "$2: Java matches Kotlin" || echo "$2: Java DIFFERS"
}
same "$E" Caches; same "$E" Pipeline; same "$E" Predictors; same "$E/final" CacheLab
(cd "$E" && "$E/../bin/run.sh" Parallel.kt Parallel.java > "$R/Parallel.txt" 2>&1)
echo "captured into $R"
