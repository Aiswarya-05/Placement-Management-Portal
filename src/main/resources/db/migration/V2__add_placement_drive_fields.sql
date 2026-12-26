-- Non-destructive migration for Module 4: Admin Placement Management.
-- Safe to run against existing MySQL databases (preserves all placement records).
-- Placement remains a standalone drive/announcement table (no FK to companies).
-- Check INFORMATION_SCHEMA before running if unsure whether columns already exist.

ALTER TABLE placements
    ADD COLUMN required_skills VARCHAR(500) NULL,
    ADD COLUMN drive_date DATE NULL,
    ADD COLUMN registration_deadline DATE NULL,
    ADD COLUMN status VARCHAR(30) NULL DEFAULT 'UPCOMING',
    ADD COLUMN active BOOLEAN NULL DEFAULT TRUE;

UPDATE placements
SET status = 'UPCOMING'
WHERE status IS NULL;

UPDATE placements
SET active = TRUE
WHERE active IS NULL;
