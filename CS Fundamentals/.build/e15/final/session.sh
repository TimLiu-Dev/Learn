#!/bin/bash
# Replays the E15 final's session; $1 = the command that runs the vault (e.g. "java -jar vault.jar")
V="$1"
set -u
p() { printf '$ %s\n' "$*"; eval "$*"; }
vault() { $V "$@"; }
p 'umask 077; head -c 24 /dev/urandom | base64 > ~/.e15-vault-pass   # outside the repo, owner-only'
p 'export VAULT_PASS_FILE=~/.e15-vault-pass'
p 'vault init'
p 'printf "Wi-Fi: correct horse battery staple\n" > notes.txt'
p 'vault encrypt notes.txt notes.vault'
p 'xxd -l 64 notes.vault'
p 'vault decrypt notes.vault back.txt && cat back.txt'
p 'cp notes.vault evil.vault; printf "\x00" | dd of=evil.vault bs=1 seek=90 conv=notrunc 2>/dev/null'
p 'vault decrypt evil.vault out.txt; echo "exit $?"; ls out.txt'
p 'vault rotate notes.vault'
p 'xxd -l 16 notes.vault'
p 'vault decrypt notes.vault back2.txt && cat back2.txt'
p 'keytool -list -keystore vault.p12 -storepass:file "$VAULT_PASS_FILE" | grep master'
