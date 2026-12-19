#!/bin/bash
# Re-captures every output shown in E37 into runs/. Binaries and scratch files go to a fresh temp dir.
# Usage: bash ".build/e37/capture.sh"   (Apple clang 21, JDK 26, kotlinc 2.4.20; timings and splits vary)
# Then rebuild the lesson (see fill.py).
set -u
E="$(cd "$(dirname "$0")" && pwd)"; T="$(cd "$(mktemp -d)" && pwd -P)"; R="$E/runs"; C="$E/c"
export KOTLINC="${KOTLINC:-$E/../tools/kotlinc/bin/kotlinc}"
mkdir -p "$R" "$T/w"
CC="clang -std=c17 -Wall -Wextra -g"
short() { sed "s#$T/w#~/katas/e37#g"; }            # temp paths shortened in transcripts
cd "$C"
# Part 1: the allocator
$CC -o "$T/mmtest" mm.c mmtest.c && "$T/mmtest" test > "$R/mm_test.txt" && "$T/mmtest" frag > "$R/mm_frag.txt"
$CC -fsanitize=address -o "$T/mmtest_asan" mm.c mmtest.c
"$T/mmtest_asan" overflow > "$R/mm_overflow.txt" 2>&1
"$T/mmtest_asan" uaf > "$R/mm_uaf.txt" 2>&1
(cd "$E" && ../bin/run.sh Frag.kt Frag.java > "$T/frag_jvm.txt" 2>&1)
sed -n '/===== Frag.kt/,/===== Frag.java/p' "$T/frag_jvm.txt" | sed '1d;$d' > "$R/jvm_Frag.txt"
cmp -s "$R/jvm_Frag.txt" "$R/mm_frag.txt" && echo "Frag: Kotlin matches C" || echo "Frag: Kotlin DIFFERS from C"
sed -n '/===== Frag.java/,$p' "$T/frag_jvm.txt" | sed '1d' | cmp -s - "$R/mm_frag.txt" && echo "Frag: Java matches C" || echo "Frag: Java DIFFERS from C"
# Part 2: threads
clang -std=c17 -Wall -Wextra -o "$T/uthreads" uthreads.c 2> "$R/uc_warn.txt"
"$T/uthreads" > "$R/uthreads.txt"
$CC -o "$T/pc" pc.c && "$T/pc" > "$R/pc.txt" && for i in 1 2 3; do "$T/pc" racy; done > "$R/pc_racy.txt"
$CC -fsanitize=thread -o "$T/pc_tsan" pc.c && "$T/pc_tsan" racy > "$R/pc_tsan.txt" 2>&1
(cd "$E" && ../bin/run.sh Pc.kt Pc.java > "$R/jvm_Pc.txt" 2>&1)
# Part 3: the shell
$CC -o "$T/msh" msh.c && $CC -DFORGET_RESET -o "$T/msh_bug" msh.c
cp script.txt sig.txt sig.sh "$T/w/"
(cd "$T/w" && "$T/msh" < script.txt > "$R/msh.txt" 2>&1)
(cd "$T/w" && bash sig.sh "$T/msh" > "$R/msh_sig.txt" 2>&1; bash sig.sh "$T/msh_bug" > "$R/msh_sig_bug.txt" 2>&1)
(cd "$E" && ../bin/run.sh Pipes.kt Pipes.java > "$R/jvm_Pipes.txt" 2>&1)
# Final
cd "$E/final"
$CC -fsanitize=address -I../c -o "$T/msh2" msh2.c ../c/mm.c
$CC -fsanitize=address -DSEEDED_LEAK -I../c -o "$T/msh2_leak" msh2.c ../c/mm.c
cp script.txt "$T/w/script2.txt"
(cd "$T/w" && "$T/msh2" < script2.txt > "$R/msh2.txt" 2>&1; "$T/msh2_leak" < script2.txt 2>&1 | tail -1 > "$R/msh2_leak.txt")
"$KOTLINC" Msh.kt -d "$T/k" 2>/dev/null
(cd "$T/w" && java -cp "$T/k:$E/../tools/kotlinc/lib/kotlin-stdlib.jar" MshKt < "$C/script.txt" 2>&1 | short > "$R/jvm_Msh.txt")
(cd "$T/w" && java "$E/final/Msh.java" < "$C/script.txt" 2>&1 | short > "$T/msh_java.txt")
cmp -s "$R/jvm_Msh.txt" "$T/msh_java.txt" && echo "Msh: Java matches Kotlin" || echo "Msh: Java DIFFERS from Kotlin"
rm -rf "$T"
echo "captured into $R"
