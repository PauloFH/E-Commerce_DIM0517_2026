-- Linhas anteriores recebem um identificador próprio, pois a origem delas não é conhecida. O default
-- fica para que uma instância ainda sem esta versão continue conseguindo gravar.
ALTER TABLE movimento_estoque ADD COLUMN evento_id UUID NOT NULL DEFAULT gen_random_uuid();

-- Reprocessar um evento não duplica: a venda gera um movimento por código.
ALTER TABLE movimento_estoque
    ADD CONSTRAINT movimento_estoque_evento_codigo_uk UNIQUE (evento_id, codigo);
