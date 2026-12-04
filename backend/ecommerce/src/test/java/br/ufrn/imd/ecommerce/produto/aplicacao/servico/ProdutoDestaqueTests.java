package br.ufrn.imd.ecommerce.produto.aplicacao.servico;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.ufrn.imd.ecommerce.produto.adaptador.memoria.ProdutoRepositoryEmMemoria;
import br.ufrn.imd.ecommerce.produto.aplicacao.dto.BuscarProdutoDto;
import br.ufrn.imd.ecommerce.produto.aplicacao.dto.CadastrarProdutoDto;
import br.ufrn.imd.ecommerce.produto.aplicacao.dto.MovimentoEstoqueDto;
import br.ufrn.imd.ecommerce.produto.dominio.modelo.Produto;
import br.ufrn.imd.ecommerce.produto.dominio.modelo.TipoProduto;
import java.math.BigDecimal;
import java.util.Map;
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

    @Test
    @DisplayName("baixa de itens soma quantidade / 10 pontos só ao destaque")
    void baixaSomaPontosSoAoDestaque() {
        service.cadastrar(
                new CadastrarProdutoDto(2, new BigDecimal("10.00"), TipoProduto.DESTAQUE));
        service.cadastrar(new CadastrarProdutoDto(3, new BigDecimal("10.00"), TipoProduto.NORMAL));
        service.entrada(new MovimentoEstoqueDto(2, 100));
        service.entrada(new MovimentoEstoqueDto(3, 100));

        var baixados = service.baixarItens(Map.of(2, 54, 3, 54));

        assertThat(baixados.get(2).pontuacao()).isEqualTo(15);
        assertThat(baixados.get(3).pontuacao()).isNull();

        assertThat(service.consultar(new BuscarProdutoDto(2)).getPontuacao()).isEqualTo(15);
        assertThat(service.consultar(new BuscarProdutoDto(3)).getPontuacao()).isNull();
    }

    @Test
    @DisplayName("a pontuação satura em Integer.MAX_VALUE em vez de estourar")
    void pontuacaoSaturaNoLimite() {
        var produto =
                new Produto(5, BigDecimal.ONE, 100, TipoProduto.DESTAQUE, Integer.MAX_VALUE - 2);

        assertThat(produto.pontuacaoAposVenda(50)).isEqualTo(Integer.MAX_VALUE);
    }

    @Test
    @DisplayName("só o destaque ganha pontos na venda")
    void soODestaqueGanhaPontos() {
        var normal = new Produto(5, BigDecimal.ONE, 100, TipoProduto.NORMAL, null);
        var destaque = new Produto(7, BigDecimal.ONE, 100, TipoProduto.DESTAQUE, 10);

        assertThat(normal.pontuacaoAposVenda(50)).isNull();
        assertThat(destaque.pontuacaoAposVenda(54)).isEqualTo(15);
        assertThat(destaque.pontuacaoAposVenda(9)).isEqualTo(10);
    }

    @Test
    @DisplayName("o produto recusa tipo e pontuação incoerentes")
    void recusaTipoEPontuacaoIncoerentes() {
        assertThatThrownBy(() -> new Produto(1, BigDecimal.ONE, 1, null, null))
                .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new Produto(1, BigDecimal.ONE, 1, TipoProduto.DESTAQUE, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Produto(1, BigDecimal.ONE, 1, TipoProduto.NORMAL, 0))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Produto(1, BigDecimal.ONE, 1, TipoProduto.DESTAQUE, -1))
                .isInstanceOf(IllegalArgumentException.class);
        assertThat(new Produto(1, BigDecimal.ONE, 1, TipoProduto.DESTAQUE, 0).getPontuacao())
                .isZero();
    }
}
