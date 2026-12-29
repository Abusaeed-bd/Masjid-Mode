#!/usr/bin/env bash
# Creates the permanent signing key. Run it once, on a computer or Codespace that only you use.
set -euo pipefail
cd "$(dirname "$0")/.."
command -v keytool >/dev/null || { echo "Java (keytool) is needed. / Java দরকার।"; exit 1; }
[ ! -e signing-key ] || { echo "signing-key/ already exists. Do not make a second key. / চাবি আগে থেকেই আছে।"; exit 1; }
umask 077
mkdir signing-key
set +o pipefail
password=$(LC_ALL=C tr -dc 'A-Za-z0-9' < /dev/urandom | head -c 32)
set -o pipefail
printf '%s' "$password" > signing-key/SIGNING_PASSWORD.txt
keytool -genkeypair -keystore signing-key/masjid-mode.p12 -storetype PKCS12 \
  -storepass:file signing-key/SIGNING_PASSWORD.txt -alias masjidmode \
  -keyalg RSA -keysize 4096 -validity 18250 -dname "CN=Masjid Mode"
base64 < signing-key/masjid-mode.p12 | tr -d '\n' > signing-key/SIGNING_KEY.txt
echo "Done. Next: docs/SIGNING.md / হয়ে গেছে। পরের ধাপ docs/SIGNING.md-তে।"
