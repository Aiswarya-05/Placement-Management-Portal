-- Non-destructive migration for Module 3: Admin Job Management.
-- Safe to run against existing MySQL databases (preserves all jobs and applications).
-- Run manually if managing schema outside Hibernate ddl-auto=update.
-- Check INFORMATION_SCHEMA before running if unsure whether columns already exist.

ALTER TABLE jobs
    ADD COLUMN eligibility VARCHAR(500) NULL,
    ADD COLUMN required_skills VARCHAR(500) NULL,
    ADD COLUMN application_deadline DATE NULL,
    ADD COLUMN active BOOLEAN NULL DEFAULT TRUE;

UPDATE jobs
SET active = TRUE
WHERE active IS NULL;
