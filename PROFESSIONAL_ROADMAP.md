# WorkLog Pro — Professional Edition

## Approved profile
- Personal use, one employee profile, offline-first.
- Manual attendance records; no GPS or automatic tracking.
- Detailed configurable payroll.

## Implemented
- Dark Arabic RTL interface and manual attendance records.
- Attendance check-in/check-out duration, including overnight shifts.
- Monthly dashboard, calendar, filters, editable records, and annual summary.
- Annual leave and unpaid leave as separate record types.
- Payroll calculation for lateness, permissions, overtime, bonuses, manual deductions, unpaid leave, absence, and half-days.
- Duplicate-date deduction priority: unpaid leave, then absence, then half-day.
- CSV exports, monthly PDF report, and audit CSV.
- JSON backup/restore with validation and bounded input size.
- Optional password-encrypted portable backup using AES-GCM.
- Optional PIN gate using salted PBKDF2 hashes, with progressive temporary lockout after repeated incorrect attempts.
- Local salary settings, attendance records, and audit history encrypted together with AES-256-GCM using a non-exportable Android Keystore key.
- Legacy plaintext work data is migrated only after encrypted write/read-back verification; legacy keys are retained until verification succeeds.
- Bounded audit history (last 300 entries).
- Atomic backup restore: preferences are committed before in-memory data is replaced.
- Atomic local record loading: malformed local data is not partially loaded.
- Collision-safe record IDs remain unique when entries are created in the same millisecond or the device clock moves backwards.
- CSV exports neutralize spreadsheet formula injection in untrusted text fields.
- Payroll rejects non-finite monetary inputs.
- Unit tests for payroll, leave balances, attendance time, attendance summaries, deduction overlap, PIN security, backup encryption, and bounded backup reading.

## Calculation defaults
- Daily rate = monthly salary / configured work days in month.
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
- Existing SharedPreferences values under the `worklog` key remain readable.
- PIN protects app entry; the PIN verifier and retry metadata remain in private SharedPreferences. Work records, salary settings, and audit history are stored in an AES-GCM encrypted payload.
- Password-encrypted portable backups use a separate key derived from the backup password. The local encrypted payload uses an Android Keystore key and is not portable to another installation.
- Audit history is bounded and useful for review, but is not tamper-proof.
- Restore validates the full backup before asking for confirmation and commits replacement values together.
- Device acceptance testing remains pending; CI success is not proof of device-level correctness.

## Release status
- Current app version: 4.9 (versionCode 31).
- GitHub Actions workflow runs `testDebugUnitTest` and `assembleDebug`.
- Continue with device acceptance testing, backup/restore testing, and review of real payroll examples before treating the app as production-ready.


## WorkLog Pro 5.0 implementation notes
- Local data encryption uses AES/GCM/NoPadding with a 256-bit Android Keystore key, a fresh 96-bit IV per encryption, and a 128-bit authentication tag.
- If local decryption fails, the app blocks access rather than silently replacing encrypted data with defaults. Restore from a previously exported backup if the Keystore key is unavailable.
- The local encrypted storage path is compile/CI-validated; real-device upgrade, migration, restore, and key-loss behavior still require acceptance testing.
