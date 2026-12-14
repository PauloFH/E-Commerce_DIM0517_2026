ALTER TABLE produto
    DROP CONSTRAINT produto_tipo_check,
    ADD CONSTRAINT produto_tipo_check CHECK (tipo IN ('NORMAL', 'DESTAQUE', 'IMPORTADO'));
