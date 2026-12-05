# Release checklist
- Verify APK/AAB build and install on Android 8, 12, 14, 15 and newer supported versions.
- Verify actual WhatsApp notification formats, duplicate behavior, group names, permission revoke and restart; deletion notices are not verified matches.
- Test media import/duplicates/share/delete/storage cap; test optional periodic folder copying and built-in preview; no guarantee of recovery before scans.
- Verify device lock and retention; review encryption and secure erase limitations.
- Review Google Play target API at submission, Data Safety, permission disclosure, Google Ads privacy and independent branding.
- Add publisher contact and privacy policy URL; configure production signing in secrets and real AdMob units only after approval.
- Pending: reliable deletion/edited-message matching where possible, additional languages, native ads, production billing, backup/export, store assets and device testing.
