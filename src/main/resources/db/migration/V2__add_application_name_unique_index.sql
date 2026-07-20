-- Application names must be unique among *live* rows only.
--
-- A plain UNIQUE constraint would count soft-deleted rows, so a withdrawn Application
-- would reserve its name permanently: the operator would be told the name is taken while
-- looking at a list that does not contain it.
--
-- Enforced in the database rather than by a read-then-write check in the service, which
-- would race under concurrent creation.
CREATE UNIQUE INDEX uq_application_name_live
    ON application (name)
    WHERE deleted_at IS NULL;
