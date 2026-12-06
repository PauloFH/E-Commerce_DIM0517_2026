ALTER TABLE produto
    ADD COLUMN tipo      TEXT    NOT NULL DEFAULT 'NORMAL' CHECK (tipo IN ('NORMAL', 'DESTAQUE')),
    ADD COLUMN pontuacao INTEGER CHECK (pontuacao IS NULL OR pontuacao >= 0),
    ADD CONSTRAINT produto_pontuacao_so_do_destaque CHECK ((tipo = 'DESTAQUE') = (pontuacao IS NOT NULL));
