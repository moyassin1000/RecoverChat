# Release checklist
- Verify APK/AAB build and install on Android 8, 12, 14, 15 and newer supported versions.
- Verify actual WhatsApp notification formats, duplicate behavior, group names, permission revoke and restart; deletion notices are not verified matches.
- Test media import/duplicates/share/delete/storage cap; test optional periodic folder copying and built-in preview; no guarantee of recovery before scans.
- Verify device lock and retention; review encryption and secure erase limitations.
- Review Google Play target API at submission, Data Safety, permission disclosure, Google Ads privacy and independent branding.
- Add publisher contact and privacy policy URL; configure production signing in secrets and real AdMob units only after approval.
- Pending: validate same-event candidate heuristics (never claim certainty), complete and professionally review long disclosures and remaining strings in eight additional languages, validate native test ads and encrypted message backups, production billing product and verification, store assets and device testing.

## V2.4 internal test
- API 36 and offline release dependency isolation; audit merged permissions in CI.
- Owner configures upload key secrets and signs using manual workflow. Standard build unsigned.
- Confirm installation through Play internal testing without disabling Play Protect. No approval guarantee.
- Test likely verification-code filtering and permission revocation; complete privacy contact and commercial review. No real ads or billing in release.

## V2.5
- Test both variants, check offline permission audit, layout/RTL/dark mode and filters on a device.
- Commercial variant: test units only; verify UMP and reward behavior, configure live IDs separately, update store privacy disclosures before publication. No production ad delivery or billing enabled.
