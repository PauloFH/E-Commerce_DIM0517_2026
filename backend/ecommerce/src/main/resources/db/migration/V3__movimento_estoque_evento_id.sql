-- Linhas anteriores recebem um identificador próprio, pois a origem delas não é conhecida.
ALTER TABLE movimento_estoque ADD COLUMN evento_id UUID NOT NULL DEFAULT gen_random_uuid();
ALTER TABLE movimento_estoque ALTER COLUMN evento_id DROP DEFAULT;

-- Reprocessar um evento não duplica: a venda gera um movimento por código.
ALTER TABLE movimento_estoque
    ADD CONSTRAINT movimento_estoque_evento_codigo_uk UNIQUE (evento_id, codigo);
