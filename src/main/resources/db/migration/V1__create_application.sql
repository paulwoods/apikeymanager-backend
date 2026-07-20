-- The Application table: the unit of tenancy.
--
-- Audit columns are NOT NULL and populated by JPA auditing. The _by columns are plain
-- text holding the acting Operator's identity, never foreign keys, so that removing a
-- person can never break the audit trail.
--
-- NOTE: the partial unique index on name is deliberately absent at this commit. It is
-- added in the migration that turns ApplicationRepositoryTest green.
CREATE TABLE application (
    id           UUID        PRIMARY KEY,
    name         TEXT        NOT NULL,
    deleted_at   TIMESTAMPTZ,

    date_created TIMESTAMPTZ NOT NULL,
    created_by   TEXT        NOT NULL,
    date_updated TIMESTAMPTZ NOT NULL,
    updated_by   TEXT        NOT NULL
);
