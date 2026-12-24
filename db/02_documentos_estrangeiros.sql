-- Faça backup e teste em um banco de TESTE antes de aplicar em produção.
BEGIN;
ALTER TABLE aluno ADD COLUMN IF NOT EXISTS nacionalidade VARCHAR(255);
ALTER TABLE aluno ADD COLUMN IF NOT EXISTS passaporte VARCHAR(255);
ALTER TABLE aluno ADD COLUMN IF NOT EXISTS rne VARCHAR(255);
ALTER TABLE professor ADD COLUMN IF NOT EXISTS nacionalidade VARCHAR(255);
ALTER TABLE professor ADD COLUMN IF NOT EXISTS passaporte VARCHAR(255);
ALTER TABLE professor ADD COLUMN IF NOT EXISTS rne VARCHAR(255);
-- ddl-auto=update NÃO remove NOT NULL: necessário para professor estrangeiro sem CPF
ALTER TABLE professor ALTER COLUMN cpf DROP NOT NULL;
UPDATE aluno SET cpf = NULL WHERE cpf = '';
COMMIT;
