#!/bin/sh
# Runs the three scanners and writes results/*.sarif.
#   sh scan.sh                          your rules (starter/rules.yml) on app/
#   sh scan.sh solution solution/app    the solution
# OSV-Scanner asks the public database osv.dev, and sends the names and versions of the libraries.
set -eu
cd "$(dirname "$0")"
rules="${1:-starter}/rules.yml"
app="${2:-app}"
mkdir -p results
rm -f results/semgrep.sarif results/osv-scanner.sarif results/gitleaks.sarif   # old results must never look like new ones

semgrep scan --metrics=off --quiet --no-git-ignore --sarif --config "$rules" "$app" > results/semgrep.sarif

# Exit code 1 means "found something". The gate decides about that. Every other code is a real error.
osv-scanner scan source --recursive --no-ignore --format sarif --output-file results/osv.tmp "$app" || [ $? -eq 1 ]
# OSV-Scanner writes the full path of your home folder. It does not belong into a repository.
sed -e "s|file://[^\"]*/$app/|$app/|g" -e "s|$PWD/||g" results/osv.tmp > results/osv-scanner.sarif
rm results/osv.tmp

gitleaks dir "$app" --no-banner --redact --config gitleaks.toml --exit-code 0 --report-format sarif --report-path results/gitleaks.sarif
