-- Security V202 creates security_password_credentials before this migration.
-- Preserve every existing BCrypt/PHC value and the canonical Identity UUID.
INSERT INTO security_password_credentials (
    subject_id, password_hash, version, created_at, updated_at
)
SELECT id, password_hash, 0, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP
  FROM identity_users
ON CONFLICT (subject_id) DO NOTHING;

-- Never silently overwrite an existing Security credential or drop an
-- Identity hash that was not copied byte-for-byte.
DO $$
DECLARE
    unmigrated_count BIGINT;
BEGIN
    SELECT COUNT(*)
      INTO unmigrated_count
      FROM identity_users i
      LEFT JOIN security_password_credentials c ON c.subject_id = i.id
     WHERE c.subject_id IS NULL
        OR c.password_hash <> i.password_hash;

    IF unmigrated_count > 0 THEN
        RAISE EXCEPTION
            'Identity credential cutover aborted: % user credentials are missing or differ in Security',
            unmigrated_count;
    END IF;
END;
$$;

ALTER TABLE identity_users DROP COLUMN password_hash;
