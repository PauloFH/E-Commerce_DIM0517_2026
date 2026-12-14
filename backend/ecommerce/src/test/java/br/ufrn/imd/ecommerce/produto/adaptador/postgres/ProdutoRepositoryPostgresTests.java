package br.ufrn.imd.ecommerce.produto.adaptador.postgres;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.ufrn.imd.ecommerce.produto.adaptador.ProdutoRepositoryContrato;
import br.ufrn.imd.ecommerce.produto.aplicacao.porta.ProdutoRepository;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.simple.JdbcClient;

class ProdutoRepositoryPostgresTests extends ProdutoRepositoryContrato {
    @Override
    protected ProdutoRepository criarRepository() {
        return new ProdutoRepositoryPostgres(BancoDeTeste.limpo());
    }

    @Test
    void tabelaTemSomenteCodigoPrecoEstoqueTipoEPontuacao() {
        var colunas =
                JdbcClient.create(BancoDeTeste.limpo())
                        .sql(
                                "SELECT column_name FROM information_schema.columns"
                                        + " WHERE table_name = 'produto' AND table_schema = current_schema()")
                        .query(String.class)
                        .list();

        assertThat(colunas)
                .containsExactlyInAnyOrder("codigo", "preco", "estoque", "tipo", "pontuacao");
    }

    @Test
    void migrationV6AceitaImportadoEPreservaProdutosDaV5() {
        var dataSource = BancoDeTeste.limpo();
        var jdbc = JdbcClient.create(dataSource);
        Flyway.configure()
                .dataSource(dataSource)
                .schemas("produto_v6")
                .target("5")
                .load()
                .migrate();
        jdbc.sql(
                        """
                        INSERT INTO produto_v6.produto (codigo, preco, estoque, tipo, pontuacao)
                        VALUES (1, 10, 3, 'NORMAL', NULL), (2, 20, 7, 'DESTAQUE', 23)
                        """)
                .update();

        Flyway.configure().dataSource(dataSource).schemas("produto_v6").load().migrate();
        jdbc.sql(
                        """
                        INSERT INTO produto_v6.produto (codigo, preco, estoque, tipo, pontuacao)
                        VALUES (3, 200, 4, 'IMPORTADO', NULL)
                        """)
                .update();

        assertThat(
                        jdbc.sql(
                                        """
                                        SELECT concat_ws(':', codigo, preco, estoque, tipo, pontuacao)
                                        FROM produto_v6.produto ORDER BY codigo
                                        """)
                                .query(String.class)
                                .list())
                .containsExactly(
                        "1:10.00:3:NORMAL", "2:20.00:7:DESTAQUE:23", "3:200.00:4:IMPORTADO");
    }

    @Test
    void bancoRecusaTipoEPontuacaoIncoerentes() {
        var jdbc = JdbcClient.create(BancoDeTeste.limpo());

        for (String valores :
                new String[] {
                    "'DESTAQUE', NULL",
                    "'NORMAL', 0",
                    "'DESTAQUE', -1",
                    "'NORMAL', -1",
                    "'IMPORTADO', 0"
                }) {
            assertThatThrownBy(() ->
                            jdbc.sql(
                                            "INSERT INTO produto (codigo, preco, estoque, tipo, pontuacao)"
                                                    + " VALUES (50, 1, 0, "
                                                    + valores
                                                    + ")")
                                    .update())
                    .isInstanceOf(DataIntegrityViolationException.class);
        }
    }
}
