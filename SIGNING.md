# Stable signing — RecoverChat V2.5.1 Build 8

Package remains com.recoverchat.app, versionCode 8. Never generate a new key during CI. The manual workflow Signed APK and AAB builds the selected variant, signs both artifacts with the same permanent key, verifies both certificates against the pinned SHA-256 and fails if the key changes. No key material is uploaded as an artifact. Standard public CI remains unsigned. Default commercial uses AdMob test units; choose release for offline testing.

## Owner setup (one time)
Use your existing RecoverChat key if one was already registered with Google Play. Do not create a new key for an existing registration. If this is the first release, generate a dedicated RSA upload key on your own PC and keep a secure backup. Use setup-signing.ps1 on Windows (Java 17+ keytool and GitHub CLI gh required; authenticate as moyassin1000). The script will not silently overwrite a key or existing secrets. Keep the PKCS12 and its password separately, offline. Never commit them or send passwords in chat.

Alternatively configure the GitHub environment play-release with RC_UPLOAD_KEYSTORE_BASE64, RC_STORE_PASSWORD, RC_KEY_ALIAS, RC_KEY_PASSWORD, RC_CERT_SHA256. SHA-256 is the fingerprint of the certificate, not the keystore file hash. Keep branch main restricted to trusted maintainers; review any workflow change before signing. GitHub secrets cannot be retrieved by the connector used here.

After setup run Actions > Signed APK and AAB > Run workflow on main. Select commercial (AdMob test) or release (offline). The two ZIP artifacts contain RecoverChat.apk and RecoverChat.aab respectively. Do not upload both variants with the same versionCode to Google Play.

## Important distinction
APK signed locally with the upload key installs on compatible Android devices, subject to Play Protect and other device policies. AAB goes to Play Console; it is not directly installable. Play App Signing may sign distributed APKs with a different app-signing certificate from your upload key. To support direct APK and Play updates of each other, choose your own app-signing key at first Play setup (secure Google PEPK procedure), or install Play-delivered versions consistently. If already registered, follow existing Play certificates rather than changing the key. Old debug-signed APKs cannot update in place to a new release certificate; back up data before any uninstall. Signing alone cannot guarantee approval or remove Play Protect warnings.

Official: https://developer.android.com/studio/publish/app-signing
https://docs.github.com/en/actions/how-tos/write-workflows/choose-what-workflows-do/use-secrets

The manual signing workflow now also uploads a combined SIGNED-APK-AAB ZIP with both files and certificate fingerprint. Standard CI separately provides a test APK and unsigned AAB together, clearly labeled; do not use that test package as a signed release.
