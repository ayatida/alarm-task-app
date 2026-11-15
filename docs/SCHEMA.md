# Backend Schema Document

## Local Database (Room)
- `alarms` Table:
  - `id` (Integer, Primary Key, AutoGenerate)
  - `hour` (Integer)
  - `minute` (Integer)
  - `taskName` (String)
  - `isEnabled` (Boolean)