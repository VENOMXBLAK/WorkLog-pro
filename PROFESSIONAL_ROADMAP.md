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
- Optional PIN gate using salted PBKDF2 hashes.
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
- PIN protects app entry only; local SharedPreferences values are not encrypted at rest.
- Encrypted backup protects the exported backup file; it does not encrypt the app's local database/preferences.
- Audit history is bounded and useful for review, but is not tamper-proof.
- Restore validates the full backup before asking for confirmation and commits replacement values together.
- Device acceptance testing remains pending; CI success is not proof of device-level correctness.

## Release status
- Current app version: 4.7 (versionCode 29).
- GitHub Actions workflow runs `testDebugUnitTest` and `assembleDebug`.
- Continue with device acceptance testing, backup/restore testing, and review of real payroll examples before treating the app as production-ready.
