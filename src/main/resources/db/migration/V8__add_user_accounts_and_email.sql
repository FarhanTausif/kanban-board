-- V8: accounts for Spring Security authentication and management.
--
-- Every account gets a case-insensitively unique email and username. Existing rows are given a
-- non-deliverable placeholder email; rows carrying the old local-user '!' marker are disabled because that
-- value can never authenticate. Passwords remain encoded hashes only (ADR-0024, ADR-0025).

ALTER TABLE users
    ADD COLUMN email VARCHAR(254);

UPDATE users
SET email = 'user-' || id::text || '@legacy.invalid'
WHERE email IS NULL;

UPDATE users
SET enabled = FALSE
WHERE password_hash = '!';

ALTER TABLE users
    ALTER COLUMN email SET NOT NULL,
    ADD CONSTRAINT chk_users_email_not_blank CHECK (btrim(email) <> '');

CREATE UNIQUE INDEX uq_users_email_lower ON users (lower(email));
CREATE UNIQUE INDEX uq_users_username_lower ON users (lower(username));
