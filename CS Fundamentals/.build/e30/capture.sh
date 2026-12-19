#!/bin/bash
# Re-captures every C/Rust output shown in E30 into runs/. Binaries go to a fresh temp dir.
# Usage: bash ".build/e30/capture.sh"   (Apple clang 21, rustc 1.100; addresses differ per run)
# Then rebuild the lesson (see fill.py).
set -u
E="$(cd "$(dirname "$0")" && pwd)"; T="$(mktemp -d)"; R="$E/runs"
mkdir -p "$R"
cd "$E/c"
{ clang -std=c17 -Wall -Wextra -o "$T/basics" basics.c 2>&1; "$T/basics"; } > "$R/basics.txt"
clang -std=c17 -Wall -Wextra -o "$T/strings" strings.c && "$T/strings" > "$R/strings.txt"
clang -std=c17 -Wall -Wextra -g -fsanitize=address -o "$T/vec" vec.c && "$T/vec" > "$R/vec.txt"
clang -std=c17 -Wall -Wextra -g -o "$T/bugs" bugs.c
for b in overflow uaf double leak; do { "$T/bugs" $b; echo "exit $?"; } > "$R/plain_$b.txt" 2>&1; done
clang -std=c17 -Wall -Wextra -g -fsanitize=address -o "$T/bugs_asan" bugs.c
for b in overflow uaf double leak; do { "$T/bugs_asan" $b; echo "exit $?"; } > "$R/asan_$b.txt" 2>&1; done
{ ASAN_OPTIONS=detect_leaks=1 "$T/bugs_asan" leak; echo "exit $?"; } > "$R/lsan.txt" 2>&1
(cd "$T" && MallocStackLogging=1 leaks --atExit -- ./bugs leak) > "$R/leaks_leak.txt" 2>&1
for o in O0 O2; do { clang -std=c17 -Wall -Wextra -$o -o "$T/ub_$o" ub.c 2>&1; "$T/ub_$o"; } > "$R/ub_$o.txt"; done
clang -std=c17 -O2 -g -fsanitize=undefined -o "$T/ub_san" ub.c 2>/dev/null; "$T/ub_san" > "$R/ub_san.txt" 2>&1
clang -std=c17 -O2 -S -o - ub.c 2>/dev/null | sed -n '/^_bigger_after_increment:/,/ret/p' | grep -v cfi_ > "$R/ub_asm.txt"
cd "$E/final"
clang -std=c17 -Wall -Wextra -g -fsanitize=address -o "$T/sb" sb.c && "$T/sb" > "$R/sb.txt" 2>&1
clang -std=c17 -Wall -Wextra -g -fsanitize=address -DSEEDED_BUG -o "$T/sb_bug" sb.c && { "$T/sb_bug"; echo "exit $?"; } > "$R/sb_bug.txt" 2>&1
clang -std=c17 -g -DSEEDED_BUG -o "$T/sb_bug_plain" sb.c
for i in 1 2 3 4 5 6 7 8 9 10; do perl -e 'alarm 5; exec @ARGV' "$T/sb_bug_plain" >/dev/null 2>&1; printf '%s ' $?; done > "$R/sb_bug_plain.txt"; echo >> "$R/sb_bug_plain.txt"
cd "$E/rust"
for f in moved iterpush dangling; do rustc --edition 2024 -o "$T/$f" $f.rs > "$R/rust_$f.txt" 2>&1; done
rustc --edition 2024 -o "$T/fixed" fixed.rs && "$T/fixed" > "$R/rust_fixed.txt"
echo "captured into $R (binaries left in $T)"
