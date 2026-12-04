package br.ufrn.imd.ecommerce.produto.adaptador.postgres;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.ufrn.imd.ecommerce.produto.adaptador.ProdutoRepositoryContrato;
import br.ufrn.imd.ecommerce.produto.aplicacao.porta.ProdutoRepository;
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
                                        + " WHERE table_name = 'produto'")
                        .query(String.class)
                        .list();

        assertThat(colunas)
                .containsExactlyInAnyOrder("codigo", "preco", "estoque", "tipo", "pontuacao");
    }

    @Test
    void bancoRecusaTipoEPontuacaoIncoerentes() {
        var jdbc = JdbcClient.create(BancoDeTeste.limpo());

        for (String valores :
                new String[] {
                    "'DESTAQUE', NULL", "'NORMAL', 0", "'DESTAQUE', -1", "'NORMAL', -1"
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
