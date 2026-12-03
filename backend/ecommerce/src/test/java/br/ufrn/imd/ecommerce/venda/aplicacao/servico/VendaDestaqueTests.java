package br.ufrn.imd.ecommerce.venda.aplicacao.servico;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.ufrn.imd.ecommerce.produto.adaptador.memoria.ProdutoRepositoryEmMemoria;
import br.ufrn.imd.ecommerce.produto.aplicacao.dto.BuscarProdutoDto;
import br.ufrn.imd.ecommerce.produto.aplicacao.dto.CadastrarProdutoDto;
import br.ufrn.imd.ecommerce.produto.aplicacao.dto.MovimentoEstoqueDto;
import br.ufrn.imd.ecommerce.produto.aplicacao.servico.ProdutoService;
import br.ufrn.imd.ecommerce.produto.dominio.excecao.EstoqueInsuficienteException;
import br.ufrn.imd.ecommerce.produto.dominio.excecao.ProdutoNaoEncontradoException;
import br.ufrn.imd.ecommerce.produto.dominio.modelo.TipoProduto;
import br.ufrn.imd.ecommerce.venda.aplicacao.dto.ItemVenda;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Versão 1.1 · Produto Destaque · pontuação na venda")
class VendaDestaqueTests {
    private final ProdutoService produtos = new ProdutoService(new ProdutoRepositoryEmMemoria());
    private final VendaService vendas = new VendaService(produtos);

    private void cadastrarComEstoque(int codigo, TipoProduto tipo, int estoque) {
        produtos.cadastrar(new CadastrarProdutoDto(codigo, new BigDecimal("10.00"), tipo));
        produtos.entrada(new MovimentoEstoqueDto(codigo, estoque));
    }

    private void vender(ItemVenda... itens) {
        vendas.vender(List.of(itens));
    }

    private Integer pontuacao(int codigo) {
        return produtos.consultar(new BuscarProdutoDto(codigo)).getPontuacao();
    }

    @Test
    @DisplayName("venda de 54 unidades soma 5 pontos ao destaque")
    void vendaDeCinquentaEQuatroSomaCincoPontos() {
        cadastrarComEstoque(2, TipoProduto.DESTAQUE, 100);

        vender(new ItemVenda(2, 54));

        assertThat(pontuacao(2)).isEqualTo(15);
    }

    @Test
    @DisplayName("o item vendido traz a pontuação resultante do destaque e null do normal")
    void itemVendidoTrazAPontuacaoResultante() {
        cadastrarComEstoque(2, TipoProduto.DESTAQUE, 100);
        cadastrarComEstoque(3, TipoProduto.NORMAL, 100);

        var itens = vendas.vender(List.of(new ItemVenda(2, 54), new ItemVenda(3, 54))).itens();

        assertThat(itens.get(0).pontuacao()).isEqualTo(15);
        assertThat(itens.get(1).pontuacao()).isNull();
    }

    @Test
    @DisplayName("venda de 9 unidades não soma pontos")
    void vendaDeNoveNaoSomaPontos() {
        cadastrarComEstoque(2, TipoProduto.DESTAQUE, 100);

        vender(new ItemVenda(2, 9));

        assertThat(pontuacao(2)).isEqualTo(10);
    }

    @Test
    @DisplayName("códigos repetidos na venda são somados antes da conta (6 + 6 dão 1 ponto)")
    void codigosRepetidosSaoSomadosAntesDaConta() {
        cadastrarComEstoque(2, TipoProduto.DESTAQUE, 100);

        vender(new ItemVenda(2, 6), new ItemVenda(2, 6));

        assertThat(pontuacao(2)).isEqualTo(11);
    }

    @Test
    @DisplayName("os pontos acumulam entre vendas, sem guardar o resto da divisão")
    void pontosAcumulamEntreVendas() {
        cadastrarComEstoque(2, TipoProduto.DESTAQUE, 100);

        vender(new ItemVenda(2, 25));
        vender(new ItemVenda(2, 25));

        assertThat(pontuacao(2)).isEqualTo(14);
    }

    @Test
    @DisplayName("venda recusada por estoque insuficiente não muda a pontuação")
    void vendaRecusadaNaoPontua() {
        cadastrarComEstoque(2, TipoProduto.DESTAQUE, 100);
        cadastrarComEstoque(3, TipoProduto.NORMAL, 5);

        assertThatThrownBy(() -> vender(new ItemVenda(2, 50), new ItemVenda(3, 6)))
                .isInstanceOf(EstoqueInsuficienteException.class);

        assertThat(pontuacao(2)).isEqualTo(10);
        assertThat(produtos.consultar(new BuscarProdutoDto(2)).getEstoque()).isEqualTo(100);
    }

    @Test
    @DisplayName("venda com produto inexistente não muda a pontuação")
    void vendaComProdutoInexistenteNaoPontua() {
        cadastrarComEstoque(2, TipoProduto.DESTAQUE, 100);

        assertThatThrownBy(() -> vender(new ItemVenda(2, 50), new ItemVenda(99, 1)))
                .isInstanceOf(ProdutoNaoEncontradoException.class);

        assertThat(pontuacao(2)).isEqualTo(10);
    }

    @Test
    @DisplayName("produto normal continua sem pontuação depois da venda")
    void produtoNormalNaoPontua() {
        cadastrarComEstoque(3, TipoProduto.NORMAL, 100);

        vender(new ItemVenda(3, 54));

        assertThat(pontuacao(3)).isNull();
        assertThat(produtos.consultar(new BuscarProdutoDto(3)).getEstoque()).isEqualTo(46);
    }

    @Test
    @DisplayName("só o destaque da mesma venda pontua")
    void soODestaqueDaMesmaVendaPontua() {
        cadastrarComEstoque(2, TipoProduto.DESTAQUE, 100);
        cadastrarComEstoque(3, TipoProduto.NORMAL, 100);

        vender(new ItemVenda(2, 30), new ItemVenda(3, 30));

        assertThat(pontuacao(2)).isEqualTo(13);
        assertThat(pontuacao(3)).isNull();
    }
}
