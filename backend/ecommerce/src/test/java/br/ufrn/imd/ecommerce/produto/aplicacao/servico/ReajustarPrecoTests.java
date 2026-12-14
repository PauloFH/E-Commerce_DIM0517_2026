package br.ufrn.imd.ecommerce.produto.aplicacao.servico;

import static org.assertj.core.api.Assertions.assertThat;

import br.ufrn.imd.ecommerce.produto.adaptador.memoria.ProdutoRepositoryEmMemoria;
import br.ufrn.imd.ecommerce.produto.aplicacao.dto.BuscarProdutoDto;
import br.ufrn.imd.ecommerce.produto.aplicacao.dto.CadastrarProdutoDto;
import br.ufrn.imd.ecommerce.produto.aplicacao.dto.ReajustarPrecoDto;
import br.ufrn.imd.ecommerce.produto.dominio.modelo.ReajustePreco;
import br.ufrn.imd.ecommerce.produto.dominio.modelo.TipoProduto;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;

class ReajustarPrecoTests {
    private final ProdutoService service = new ProdutoService(new ProdutoRepositoryEmMemoria());

    @Test
    void importaSemPontosECalculaApenasNaPreviaAteAplicar() {
        var produto =
                service.cadastrar(
                        new CadastrarProdutoDto(
                                321, new BigDecimal("200.00"), TipoProduto.IMPORTADO));
        assertThat(produto.getTipo()).isEqualTo(TipoProduto.IMPORTADO);
        assertThat(produto.getEstoque()).isZero();
        assertThat(produto.getPontuacao()).isNull();

        var taxa = new BigDecimal("10.5");
        var esperado = new ReajustePreco(321, new BigDecimal("200.00"), new BigDecimal("221.00"));

        assertThat(service.consultarReajuste(null))
                .containsExactly(new ReajustePreco(321, produto.getPreco(), produto.getPreco()));
        assertThat(service.consultarReajuste(taxa)).containsExactly(esperado);
        assertThat(service.consultar(new BuscarProdutoDto(321)).getPreco())
                .isEqualByComparingTo("200.00");

        assertThat(service.reajustar(new ReajustarPrecoDto(taxa))).containsExactly(esperado);
        assertThat(service.consultar(new BuscarProdutoDto(321)).getPreco())
                .isEqualByComparingTo("221.00");
    }

    @Test
    void arredondaApenasOPrecoFinalEUsaHalfUp() {
        service.cadastrar(
                new CadastrarProdutoDto(1, new BigDecimal("0.25"), TipoProduto.IMPORTADO));

        assertThat(
                        service.consultarReajuste(new BigDecimal("1.9999999999999999"))
                                .getFirst()
                                .preco())
                .isEqualByComparingTo("0.25");
        assertThat(service.consultarReajuste(new BigDecimal("2")).getFirst().preco())
                .isEqualByComparingTo("0.26");
    }

    @Test
    void semImportadosRetornaListaVazia() {
        service.cadastrar(new CadastrarProdutoDto(1, BigDecimal.ONE));

        assertThat(service.consultarReajuste(null)).isEmpty();
        assertThat(service.consultarReajuste(BigDecimal.TEN)).isEmpty();
        assertThat(service.reajustar(new ReajustarPrecoDto(BigDecimal.TEN))).isEmpty();
    }
}
