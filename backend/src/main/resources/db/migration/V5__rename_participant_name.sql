-- Same name as in docs/database.md: it is the name shown in the meeting, which can differ from the account's later on
ALTER TABLE participants RENAME COLUMN name TO display_name;
