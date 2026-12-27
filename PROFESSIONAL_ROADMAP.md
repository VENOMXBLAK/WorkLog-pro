# WorkLog Pro — Professional Edition

## Approved profile
- Personal use, one employee profile, offline-first.
- Manual attendance records; no GPS or automatic tracking.
- Detailed configurable payroll.

## Approved calculation defaults
- Daily rate = monthly salary / configured work days in month.
- Late arrival deduction is calculated per minute.
- Permission minutes are deducted minute-for-minute.
- Overtime is paid at the ordinary hourly rate.
- Annual leave balance = annual allowance minus leave entries.
- Initial workday length is 8 hours and must be editable.
- Forgotten fingerprint is a record, not automatic absence.
- Leave swaps do not automatically consume annual leave.
- Manual deductions are explicit; no employer policy is invented.

## Delivery phases
1. Professional core: settings model, attendance records, monthly calendar and payroll engine.
2. Payroll UI: salary breakdown, editable records, leave ledger and calculation explanations.
3. Reports: monthly/yearly summaries, CSV and PDF export.
4. Security: backup/restore and optional app lock.
5. Regression tests and release APK.

## Data safety
Existing SharedPreferences data under the `worklog` key must remain readable during migration. Never clear old preferences as part of an upgrade.

## Status
`PayrollCalculator.kt` is the first isolated calculation layer. UI integration, persistence migration, calendar, reports, backup and device acceptance testing remain to be completed. A successful CI build alone is not device acceptance.