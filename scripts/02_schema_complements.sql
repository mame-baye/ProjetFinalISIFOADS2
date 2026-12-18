-- Complement reproductible au schema genere par ddl-auto=update (a executer avec tp_api sur la base tp_rest).
-- Idempotent : peut etre rejoue sans erreur.
-- Raison : "update" ne corrige pas les contraintes deja presentes et n'ajoute pas les CHECK.

DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'uk_users_email') THEN
        ALTER TABLE users ADD CONSTRAINT uk_users_email UNIQUE (email);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_users_role') THEN
        ALTER TABLE users ADD CONSTRAINT ck_users_role CHECK (role IN ('USER', 'ADMIN'));
    END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'ck_products_price_positive') THEN
        ALTER TABLE products ADD CONSTRAINT ck_products_price_positive CHECK (price > 0);
    END IF;
END $$;
