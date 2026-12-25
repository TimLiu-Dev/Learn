#!/usr/bin/env bash
# Runs the local tests against every seeded bug in bugs/ and says which ones your tests catch.
#   ./bug-hunt.sh            bugs 01 to 12
#   ./bug-hunt.sh 03 11      only these bugs
#   ./bug-hunt.sh 13 14      the two extra bugs of the Espresso practice (lesson 0016)
#   ./bug-hunt.sh --solution bugs 01 to 12, with the model tests added (spoiler)
cd "$(dirname "$0")" || exit 1

extra=()
if [ "${1:-}" = "--solution" ]; then extra=(-Psolution); shift; fi
if [ $# -eq 0 ]; then set -- $(ls bugs | cut -d- -f1 | head -12); fi # 13 and 14 only on request

logs=build/bug-hunt
mkdir -p "$logs"

# Unit tests of both modules, plus the comparison with the expected screenshots.
run_tests() { # $1 = log file, the rest are extra Gradle arguments
    local log=$1; shift
    ./gradlew :domain:test :app:verifyRoborazziDebug --continue --console=plain "$@" ${extra[@]+"${extra[@]}"} >"$log" 2>&1
}

echo "Checking that all tests pass without a bug..."
if ! run_tests "$logs/no-bug.log"; then
    echo "They do not, so the hunt cannot start. Fix this first:"
    grep -E '^e: | FAILED$|What went wrong|^Execution failed' "$logs/no-bug.log" | head -20
    echo "Full log: $logs/no-bug.log"
    exit 1
fi

caught=0; total=0; errors=0
for number in "$@"; do
    folder=$(ls bugs | grep "^$number-") || { echo "There is no bug $number."; exit 1; }
    log="$logs/$number.log"
    total=$((total + 1))
    if run_tests "$log" "-Pbug=$number"; then
        printf 'MISSED  %s\n' "$folder"
    elif failed=$(grep -E ' > .* FAILED$' "$log" | sed 's/ FAILED$//' | head -1); [ -n "$failed" ]; then
        caught=$((caught + 1))
        printf 'CAUGHT  %-28s by %s\n' "$folder" "$failed"
    else
        errors=$((errors + 1)) # for example a compile error: that is not a test finding a bug
        printf 'ERROR   %-28s the build broke, see %s\n' "$folder" "$log"
    fi
done
echo "Caught $caught of $total."
[ "$errors" -eq 0 ]
