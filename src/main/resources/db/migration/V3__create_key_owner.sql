-- The subject an ApiKey is issued to, scoped to exactly one Application.
--
-- A KeyOwner is a data record: it never authenticates and never signs in. The person who
-- manages keys is an Operator, identified only by the audit columns.
CREATE TABLE key_owner (
    id             UUID        PRIMARY KEY,
    application_id UUID        NOT NULL REFERENCES application (id),
    email          TEXT        NOT NULL,
    deleted_at     TIMESTAMPTZ,

    date_created   TIMESTAMPTZ NOT NULL,
    created_by     TEXT        NOT NULL,
    date_updated   TIMESTAMPTZ NOT NULL,
    updated_by     TEXT        NOT NULL
);

-- Email is unique per Application, not globally: the same person may legitimately hold
-- keys in several tenants. Partial, so a withdrawn KeyOwner does not reserve an address
-- forever — re-adding creates a new row and keeps the two episodes distinct.
CREATE UNIQUE INDEX uq_key_owner_application_email_live
    ON key_owner (application_id, email)
    WHERE deleted_at IS NULL;

-- Every read path filters by application; cascade on Application withdrawal scans by it.
CREATE INDEX idx_key_owner_application ON key_owner (application_id);
