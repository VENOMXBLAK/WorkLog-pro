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
Core payroll, attendance, leave balance, monthly calendar, editable records, annual summaries, CSV/PDF exports, and JSON backup/restore are implemented. Version 3.0 builds successfully. Version 3.1 adds live monthly dashboard metrics for attendance days, actual work hours, and estimated net pay. Version 3.2 disables Android automatic app-data backup; the in-app JSON backup and restore remain available. Device acceptance testing remains pending; a successful CI build alone is not device acceptance.