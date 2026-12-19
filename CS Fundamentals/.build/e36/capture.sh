#!/bin/bash
# Captures every output shown in E36 into out/ (JDK 26, kotlinc 2.4.20), and checks Kotlin and Java agree.
here="$(cd "$(dirname "$0")" && pwd)"; cd "$here"
for n in P1Check P2Ir P3Emit; do
  ./run.sh $n.kt > out/$n.kt.out; cp classes/Primes.class out/Primes.kt.class 2>/dev/null
  java $n.java > out/$n.java.out 2>&1
  diff -q out/$n.kt.out out/$n.java.out >/dev/null && echo "$n: same" || { echo "$n: DIFFERENT"; diff out/$n.kt.out out/$n.java.out; }
done
cmp -s classes/Primes.class out/Primes.kt.class && echo "Primes.class: byte-identical from Kotlin and Java"; rm -f out/Primes.kt.class
cp primes.mini bad.mini scale.mini collatz.mini out/
# javap: javac's gcd next to ours
d="$(mktemp -d)"; javac -d "$d" Gcd.java
javap -c -p "$d/Gcd.class" | sed -n '/static int gcd/,/ireturn/p' > out/javac_gcd.out
javap -c -p classes/Primes.class | sed -n '/static int gcd/,/ireturn/p' > out/mini_gcd.out
rm -rf "$d"
# the final, as a terminal session (Java driver; the Kotlin one prints the same)
{
  echo '$ java Minic.java collatz.mini'; java Minic.java collatz.mini 2>&1
  echo '$ java -cp classes Collatz'; java -cp classes Collatz 2>&1
  echo '$ java Minic.java bad.mini; echo "exit code $?"'; java Minic.java bad.mini 2>&1; echo "exit code $?"
} > out/Minic.java.out
./run.sh Minic.kt collatz.mini > out/Minic.kt.out 2>&1; java -cp classes Collatz >> out/Minic.kt.out
echo "Minic.kt (collatz):"; cat out/Minic.kt.out
