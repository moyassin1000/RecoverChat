#!/usr/bin/env bash
set -euo pipefail
export LC_ALL=C
case "${VARIANT:-}" in release|commercial) ;; *) echo "Invalid variant"; exit 1 ;; esac
: "${RC_KEYSTORE:?}" "${RC_STORE_PASSWORD:?}" "${RC_KEY_ALIAS:?}" "${RC_KEY_PASSWORD:?}" "${RC_CERT:?}"
umask 077
work="$(mktemp -d)"
trap 'rm -rf "$work"' EXIT
printf '%s' "$RC_KEYSTORE" | base64 --decode > "$work/upload.p12"
normalize() { tr -d ':[:space:]' | tr '[:lower:]' '[:upper:]'; }
expected="$(printf '%s' "$RC_CERT" | normalize)"
[[ "$expected" =~ ^[0-9A-F]{64}$ ]] || { echo "Invalid pinned SHA-256"; exit 1; }
actual="$(keytool -exportcert -keystore "$work/upload.p12" -storepass:env RC_STORE_PASSWORD -alias "$RC_KEY_ALIAS" | sha256sum | cut -d' ' -f1 | normalize)"
[[ "$expected" == "$actual" ]] || { echo "Permanent key mismatch: signing aborted"; exit 1; }
sdk="${ANDROID_SDK_ROOT:-${ANDROID_HOME:?Android SDK missing}}"
tools="$sdk/build-tools/35.0.0"
mapfile -t apks < <(find "app/build/outputs/apk/$VARIANT" -type f -name '*-unsigned.apk')
[[ "${#apks[@]}" -eq 1 ]] || { echo "Expected one unsigned APK"; exit 1; }
bundle="app/build/outputs/bundle/$VARIANT/app-$VARIANT.aab"
test -f "$bundle"
mkdir -p signed
"$tools/zipalign" -P 16 -f 4 "${apks[0]}" "$work/aligned.apk"
"$tools/apksigner" sign --ks "$work/upload.p12" --ks-key-alias "$RC_KEY_ALIAS" --ks-pass env:RC_STORE_PASSWORD --key-pass env:RC_KEY_PASSWORD --out signed/RecoverChat.apk "$work/aligned.apk"
"$tools/apksigner" verify --verbose --print-certs signed/RecoverChat.apk > "$work/apk-cert.txt"
apkcert="$(sed -n 's/^Signer #1 certificate SHA-256 digest: //p' "$work/apk-cert.txt" | normalize)"
[[ "$apkcert" == "$expected" ]] || { echo "APK signature mismatch"; exit 1; }
jarsigner -keystore "$work/upload.p12" -storepass:env RC_STORE_PASSWORD -keypass:env RC_KEY_PASSWORD -digestalg SHA-256 -sigalg SHA256withRSA -signedjar signed/RecoverChat.aab "$bundle" "$RC_KEY_ALIAS"
jarsigner -verify signed/RecoverChat.aab
aabcert="$(keytool -printcert -jarfile signed/RecoverChat.aab | sed -n 's/^[[:space:]]*SHA256: //p' | head -n 1 | normalize)"
[[ "$aabcert" == "$expected" ]] || { echo "AAB signature mismatch"; exit 1; }
printf '%s\n' "$actual" > signed/certificate.sha256
echo "Verified identical pinned SHA-256 for APK and AAB."
