#!/usr/bin/env bash
# Runs your tests against every seeded bug and prints CAUGHT or MISSED.
#   ./bug-hunt.sh              all bugs, your tests
#   ./bug-hunt.sh 03 07        only these bugs
#   ./bug-hunt.sh --solution   also use the model tests in solution/
cd "$(dirname "$0")" || exit 2

solution=()
numbers=()
for arg in "$@"; do
  if [ "$arg" = "--solution" ]; then solution=(-Psolution); else numbers+=("$arg"); fi
done
if [ ${#numbers[@]} -eq 0 ]; then
  for folder in bugs/*/; do name=$(basename "$folder"); numbers+=("${name%%-*}"); done
fi

log=build/bug-hunt.log
mkdir -p build
gradle() { ./gradlew "$@" ${solution[@]+"${solution[@]}"} --console=plain >"$log" 2>&1; }

echo "First the correct app: all tests must pass."
if ! gradle test; then
  grep -E 'FAILED|error:|^e: ' "$log" | head -20
  echo "Your tests fail without any bug (or do not compile). Fix that first. Full output: $log"
  exit 2
fi

caught=0
for number in "${numbers[@]}"; do
  folder=$(ls -d bugs/"$number"-* 2>/dev/null)
  if [ -z "$folder" ]; then echo "There is no bug $number"; exit 2; fi
  if ! gradle testClasses -Pbug="$number"; then
    echo "Bug $number does not compile with your tests. Full output: $log"; exit 2
  fi
  if gradle test -Pbug="$number" --fail-fast; then
    echo "MISSED  bug $number   hint: $(cat "$folder/HINT.txt")"
  elif test_name=$(grep -m1 -E ' > .* FAILED$' "$log"); then
    caught=$((caught + 1))
    echo "CAUGHT  $(basename "$folder")   by: ${test_name% FAILED}"
  else
    echo "Bug $number: the build broke, but no test failed. Full output: $log"; exit 2
  fi
done
echo "$caught of ${#numbers[@]} bugs caught"
[ "$caught" -eq ${#numbers[@]} ]
