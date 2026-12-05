# RecoverChat — V1.0 Build 1

Android notification history for WhatsApp and WhatsApp Business. Independent app, not affiliated with Meta. For use on your own device only.

This first version stores newly received visible notification text after explicit opt-in, locally encrypted using Android Keystore. It does not access WhatsApp databases, recover old messages, guarantee detection of deletions, or upload messages. A deletion notice is displayed as a notice only, never as proof that a specific message was deleted. Media and advertising are not implemented yet.

Build: JDK 17, Gradle 8.11.1, Android SDK 35. Run `gradle :app:assembleDebug :app:testDebugUnitTest`. GitHub Actions builds debug APK and unsigned release AAB. Test on a real device before distribution. No secrets or signing keys in this public repository.

Privacy: default seven-day retention, manual clear, disable capture at any time. No network permission. No backups. Do not use to monitor other people's devices.

All rights reserved. No license granted to copy or redistribute.
