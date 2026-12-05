# RecoverChat V2.4 Build 6 — official internal test

The release variant targets Android 16 (API 36). It excludes advertising and billing SDKs and has no direct Internet permission. Debug retains optional test ad code, not for distribution. Notification access is still sensitive and necessary to the local, opt-in history feature. Do not disable Play Protect, misrepresent the permission, or use the app on someone else's device. Google may still decline the app.

## Signing (owner action)
If Play Console already registered an upload key for com.recoverchat.app, use that key. Otherwise generate a dedicated upload keystore on your own computer using Android Studio's Generate Signed Bundle / APK wizard or keytool. Back it up securely. Do not post credentials in chats, issues or repository files.

Create GitHub environment play-release restricted to main and store the following four environment secrets: RC_UPLOAD_KEYSTORE_BASE64 (base64 of the keystore), RC_STORE_PASSWORD, RC_KEY_ALIAS, RC_KEY_PASSWORD. Review workflow changes before signing. Run "Sign AAB for Google Play" manually on main. Download RecoverChat-Play-Signed-AAB, extract RecoverChat-Play-Release.aab. The regular build is unsigned and cannot be uploaded to the standard test track as-is.

## Internal testing
In Play Console create/select RecoverChat (package com.recoverchat.app), set up Play App Signing, Test and release > Testing > Internal testing > Create new release. Upload the signed AAB, add your own Google account to the tester list, review disclosures, roll out the internal release, and open the tester opt-in link from Google Play. Internal testing does not guarantee production approval.

## Acceptance
Verify installation with Play Protect enabled; permission prompt after clear disclosure; on-device WhatsApp notifications only; likely verification code exclusion (heuristic); local text encryption; pause/revoke/delete; media selection/copy; authentication; encrypted text backup; Android 16 behavior. No direct network access in release, no SDK monetization in this test. Media remains app-private without separate encryption and manual export may use a user-selected cloud provider. Complete remaining translations, media encryption, public policy and store disclosures before commercial rollout.

Official guidance: https://developers.google.com/android/play-protect/warning-dev-guidance
https://support.google.com/googleplay/android-developer/answer/9842756
https://support.google.com/googleplay/android-developer/answer/9845334

Build 8 signing instructions supersede the earlier workflow details: see SIGNING.md. Both APK and AAB are signed with the pinned key by the manual workflow.
