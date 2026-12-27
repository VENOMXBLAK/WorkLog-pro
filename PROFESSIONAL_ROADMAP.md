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
- PIN protects app entry; the PIN verifier and retry metadata remain in private SharedPreferences. The PIN is not the encryption key.
- Work records, salary settings, and audit history are stored in an AES-GCM encrypted payload.
- The local encrypted payload depends on the Android Keystore key and is not portable to another installation.
- Password-encrypted portable backups use a separate key derived from the backup password.
- Audit history is bounded and useful for review, but is not tamper-proof.
- If the Keystore key is lost or invalidated, local encrypted data may be unreadable. The recovery screen accepts a previously exported backup; it cannot reconstruct data without one.
- Android backup is disabled for this app. Keep an independent backup in a safe location.
- A successful CI build is not proof of device-level correctness.

## Release status — 5.0
- App version: 5.0 (versionCode 32).
- Latest CI run: [Build 5.0](https://github.com/VENOMXBLAK/WorkLog-pro/actions/runs/52171491703).
- Debug APK artifact: `WorkLog-Pro-APK` (about 904 KB); artifact expires 2027-03-27.
- CI completed `testDebugUnitTest` and `assembleDebug` successfully.
- The in-app recovery screen blocks normal use when local decryption fails instead of silently starting with empty data. A user can import a previously exported backup.

## Required device acceptance tests before production use
1. Install over the prior version without clearing app data; verify salary, settings, records, and audit history remain.
2. Export a normal JSON backup and a password-encrypted backup; store copies outside the phone.
3. Import each backup and compare record counts, dates, notes, salary settings, and payroll totals.
4. Try a wrong backup password and a malformed backup; verify existing data remains unchanged.
5. Enable PIN, enter incorrect PINs through each lockout threshold, then verify correct PIN unlocks after the lock expires.
6. Force-stop and reopen the app; verify data persists and PIN relocks according to settings.
7. Test on the actual target phone after OS/app updates. Do not clear app data or uninstall until a backup has been verified.

## Next development gate
- Complete the device acceptance checklist above.
- Review payroll calculations against real examples and the user's actual workplace policy.
- Only then prepare a production/release-signed build. The current CI artifact is a debug APK, not a signed production release.
