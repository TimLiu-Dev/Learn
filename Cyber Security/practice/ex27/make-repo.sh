#!/bin/sh
# Builds a small Git repository in work/ with an accident in its history. All keys are invented.
set -eu
cd "$(dirname "$0")"
if [ -e work ]; then echo "work/ exists already. Rename or delete it first."; exit 1; fi
mkdir work && cd work
git init -q -b main .
save() { git add -A && git -c user.name="Practice" -c user.email="practice@splitsafe.test" -c commit.gpgsign=false -c core.hooksPath=/dev/null commit -q -m "$1"; }

mkdir -p src config
echo 'class App { fun start() = println("SplitSafe") }' > src/App.kt
save "Start"
cat > config/pay.properties <<'END'
pay.url=https://pay.example.com
pay.key=demo_live_51f0c2aa77d9
END
save "Add payment provider"
cat > src/Mail.kt <<'END'
class Mail { private val password = "Wk7-rTz3_Lq9VbX2mNc8Hd" }
END
save "Send receipts by email"
cat > config/pay.properties <<'END'
pay.url=https://pay.example.com
pay.key=${PAY_KEY}
END
save "Read key from environment"
echo 'class Report { val title = "Monthly report" }' > src/Report.kt
save "Add report"
rm src/Mail.kt
save "Remove unused class"
echo "Ready: $(pwd)"
