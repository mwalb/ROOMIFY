-- Refresh legacy Hibernate CHECK constraint on users.role so newer roles like FURNITURE_SELLER are accepted.
ALTER TABLE users DROP CONSTRAINT IF EXISTS users_role_check;
ALTER TABLE users ADD CONSTRAINT users_role_check
    CHECK (role IS NULL OR role IN ('TENANT', 'OWNER', 'DALALI', 'FURNITURE_SELLER', 'GUEST', 'USER', 'ADMIN', 'SUPER_ADMIN'));
