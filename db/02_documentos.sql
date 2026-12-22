-- PostgreSQL, bases existentes. Faça backup e valide a restauração antes de aplicar.
-- Sem regravar cadastros antigos. Em banco vazio o Hibernate cria essas colunas.
BEGIN;
SET LOCAL lock_timeout = '5s';
ALTER TABLE aluno
    ADD COLUMN IF NOT EXISTS tipo_documento varchar(10),
    ADD COLUMN IF NOT EXISTS numero_documento varchar(30);
ALTER TABLE professor
    ADD COLUMN IF NOT EXISTS tipo_documento varchar(10),
    ADD COLUMN IF NOT EXISTS numero_documento varchar(30),
    ALTER COLUMN cpf DROP NOT NULL;
CREATE UNIQUE INDEX IF NOT EXISTS uk_aluno_estrangeiro ON aluno (tipo_documento, numero_documento);
CREATE UNIQUE INDEX IF NOT EXISTS uk_professor_estrangeiro ON professor (tipo_documento, numero_documento);
COMMIT;
