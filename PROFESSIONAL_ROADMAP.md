# WorkLog Pro — Professional Edition

## Approved profile
- Personal use, one employee profile, offline-first.
- Manual attendance records; no GPS or automatic tracking.
- Detailed configurable payroll.

## Implemented
- Dark Arabic RTL interface and manual attendance records.
- Check-in/check-out duration, including overnight shifts.
- Monthly dashboard, calendar, filters, editable records, and annual summary.
- Annual leave and unpaid leave as separate record types.
- Detailed payroll: lateness, permissions, overtime, bonuses, manual deductions, unpaid leave, absence, and half-days.
- Duplicate-date deduction priority: unpaid leave, then absence, then half-day.
- CSV exports, monthly PDF report, and audit CSV.
- JSON backup/restore with validation and bounded input size.
- Optional password-encrypted portable backup using AES-GCM.
- Optional PIN gate using salted PBKDF2 hashes and progressive temporary lockout.
- Local salary settings, attendance records, and audit history encrypted together using AES-256-GCM with an Android Keystore key.
- Legacy plaintext work data is removed only after encrypted write/read-back verification.
- Recovery screen blocks normal use when local decryption fails and allows import of an independently exported backup.
- Bounded audit history (last 300 entries).
- Atomic backup restore and all-or-nothing local record loading.
- Collision-safe record IDs, including same-millisecond creation and clock rollback.
- CSV formula-injection neutralization for untrusted text fields.
- Payroll rejects non-finite monetary inputs.
- Unit tests cover payroll, leave balances, attendance time and summaries, deduction overlap, PIN security, backup encryption, bounded backup reading, CSV encoding, and record IDs.

## Calculation defaults
- Daily rate = monthly salary / configured work days.
- Hourly rate = daily rate / configured work hours per day.
- Late and permission minutes are deducted at the minute rate.
- Overtime is paid at the ordinary minute rate.
- Unpaid leave and manually recorded absence deduct one daily rate.
- Half-day deducts half a daily rate.
- Annual leave balance is reduced only by annual leave entries.
- Forgotten fingerprint is a record, not automatic absence.
- Leave swaps do not consume annual leave automatically.
- No employer-specific payroll policy is assumed.

## Data safety boundaries
- PIN protects app entry; its verifier and retry metadata remain in private SharedPreferences. PIN is not the encryption key.
- Work records, salary settings, and audit history are stored in an AES-GCM encrypted payload.
- The local encrypted payload depends on the Android Keystore key and is not portable to another installation.
- Password-encrypted portable backups use a separate key derived from the backup password.
- Audit history is bounded and useful for review, but is not tamper-proof.
- If the Keystore key is lost or invalidated, local encrypted data may be unreadable. The recovery screen cannot reconstruct data without a previously exported backup.
- Android backup is disabled. Keep independent backups outside the phone.
- CI success does not prove device-level correctness.

## Version 5.2 build and signing
- App version: 5.0 (versionCode 32).
- CI runs unit tests and builds a Debug APK on each push.
- The workflow now supports an optional signed Release APK when all four private GitHub Actions Secrets are configured: `WORKLOG_KEYSTORE_BASE64`, `WORKLOG_STORE_PASSWORD`, `WORKLOG_KEY_ALIAS`, and `WORKLOG_KEY_PASSWORD`.
- Follow [RELEASE_GUIDE_AR.md](RELEASE_GUIDE_AR.md) to create and protect a signing key. Never commit the keystore or passwords.
- Debug APKs are signed with the CI runner's debug key and should be treated as test builds, not stable update packages.
- Release APK is not produced until the owner supplies a persistent signing key through repository secrets.

## Device acceptance tests still required
1. Install over the previous app without clearing data; verify salary, settings, records, and audit history.
2. Export both ordinary JSON and password-encrypted backups to storage outside the app.
3. Import each backup and compare records, dates, notes, settings, and payroll totals.
4. Try a wrong backup password and malformed backup; verify existing data is unchanged.
5. Test PIN lockout thresholds and unlock after each timeout.
6. Force-stop and reopen; verify persistence and PIN relock.
7. Test after Android/app updates on the actual target phone. Do not clear app data or uninstall until a backup has been verified.

## Production readiness gate
- Configure and retain the user's private signing key.
- Build and verify the signed Release APK.
- Complete the device acceptance tests above.
- Compare payroll results against real examples and the actual workplace policy.
- Only then treat the app as production-ready.


## WorkLog Pro 5.2 — half-day leave and Play readiness
- Half-day action opens a chooser: half annual leave (0.5 day from annual balance) or half unpaid leave (0.5 daily-rate salary deduction).
- Full unpaid leave takes precedence over half unpaid leave, which takes precedence over absence, then legacy generic half-day deduction for the same date.
- Annual balance tracks half-day annual leave in half-day units and de-duplicates same-date entries.
- CI uses Android SDK 36 / targetSdk 36, aligned with Google Play new-app API requirement effective 31 August 2026.
- Remaining store-release work: verify signed AAB with permanent upload key; complete privacy policy and Data safety declarations; provide store listing assets and content rating; run internal/closed testing and device acceptance tests; verify backup restore and upgrade path.
