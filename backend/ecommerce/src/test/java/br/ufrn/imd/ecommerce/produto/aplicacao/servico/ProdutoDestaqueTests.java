package br.ufrn.imd.ecommerce.produto.aplicacao.servico;

import static org.assertj.core.api.Assertions.assertThat;

import br.ufrn.imd.ecommerce.produto.adaptador.memoria.ProdutoRepositoryEmMemoria;
import br.ufrn.imd.ecommerce.produto.aplicacao.dto.BuscarProdutoDto;
import br.ufrn.imd.ecommerce.produto.aplicacao.dto.CadastrarProdutoDto;
import br.ufrn.imd.ecommerce.produto.dominio.modelo.TipoProduto;
import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Versão 1.1 · Produto Destaque")
class ProdutoDestaqueTests {
    private final ProdutoService service = new ProdutoService(new ProdutoRepositoryEmMemoria());

    @Test
    @DisplayName("cadastro sem tipo cria produto NORMAL sem pontuação")
    void cadastroSemTipoCriaNormalSemPontuacao() {
        var criado = service.cadastrar(new CadastrarProdutoDto(1, new BigDecimal("10.00"), null));

        assertThat(criado.getTipo()).isEqualTo(TipoProduto.NORMAL);
        assertThat(criado.getPontuacao()).isNull();
        var salvo = service.consultar(new BuscarProdutoDto(1));
        assertThat(salvo.getTipo()).isEqualTo(TipoProduto.NORMAL);
        assertThat(salvo.getPontuacao()).isNull();
    }

    @Test
    @DisplayName("cadastro com tipo NORMAL explícito também não tem pontuação")
    void cadastroNormalExplicitoSemPontuacao() {
        var criado =
                service.cadastrar(
                        new CadastrarProdutoDto(1, new BigDecimal("10.00"), TipoProduto.NORMAL));

        assertThat(criado.getTipo()).isEqualTo(TipoProduto.NORMAL);
        assertThat(criado.getPontuacao()).isNull();
    }

    @Test
    @DisplayName("cadastro DESTAQUE começa com 10 pontos")
    void cadastroDestaqueComecaComDezPontos() {
        var criado =
                service.cadastrar(
                        new CadastrarProdutoDto(2, new BigDecimal("10.00"), TipoProduto.DESTAQUE));

        assertThat(criado.getTipo()).isEqualTo(TipoProduto.DESTAQUE);
        assertThat(criado.getPontuacao()).isEqualTo(10);
        assertThat(criado.getEstoque()).isZero();
        var salvo = service.consultar(new BuscarProdutoDto(2));
        assertThat(salvo.getTipo()).isEqualTo(TipoProduto.DESTAQUE);
        assertThat(salvo.getPontuacao()).isEqualTo(10);
    }
}
