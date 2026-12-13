ALTER TABLE produto
    DROP CONSTRAINT produto_preco_check,
    ADD CONSTRAINT produto_preco_check CHECK (preco >= 0);
