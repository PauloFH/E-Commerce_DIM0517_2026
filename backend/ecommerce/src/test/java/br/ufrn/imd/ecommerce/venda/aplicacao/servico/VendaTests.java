package br.ufrn.imd.ecommerce.venda.aplicacao.servico;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.ufrn.imd.ecommerce.produto.adaptador.memoria.ProdutoRepositoryEmMemoria;
import br.ufrn.imd.ecommerce.produto.aplicacao.dto.BuscarProdutoDto;
import br.ufrn.imd.ecommerce.produto.aplicacao.dto.CadastrarProdutoDto;
import br.ufrn.imd.ecommerce.produto.aplicacao.dto.MovimentoEstoqueDto;
import br.ufrn.imd.ecommerce.produto.aplicacao.servico.ProdutoService;
import br.ufrn.imd.ecommerce.produto.dominio.excecao.ProdutoNaoEncontradoException;
import br.ufrn.imd.ecommerce.venda.aplicacao.dto.ItemVenda;
import br.ufrn.imd.ecommerce.venda.aplicacao.dto.ItemVendido;
import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Versão 1 · Venda")
class VendaTests {
    private final ProdutoService produtos = new ProdutoService(new ProdutoRepositoryEmMemoria());
    private final VendaService service = new VendaService(produtos);

    @BeforeEach
    void cadastrarProdutosDaEspecificacao() {
        cadastrar(123, "59.90", 15);
        cadastrar(456, "69.90", 8);
    }

    @Test
    @DisplayName("baixa do estoque de todos os itens e cálculo correto do total")
    void baixaTodosOsItensECalculaOTotal() {
        var venda = service.vender(List.of(new ItemVenda(123, 2), new ItemVenda(456, 1)));

        assertThat(venda.total()).isEqualTo(new BigDecimal("189.70"));
        assertThat(venda.itens())
                .containsExactly(
                        new ItemVendido(123, 2, new BigDecimal("119.80"), 13, null),
                        new ItemVendido(456, 1, new BigDecimal("69.90"), 7, null));
        assertThat(estoque(123)).isEqualTo(13);
        assertThat(estoque(456)).isEqualTo(7);
    }

    @Test
    @DisplayName("venda com produto inexistente não altera o estoque de nenhum item")
    void produtoInexistenteNaoAlteraNenhumEstoque() {
        assertThatThrownBy(() ->
                        service.vender(
                                List.of(
                                        new ItemVenda(123, 2),
                                        new ItemVenda(456, 1),
                                        new ItemVenda(999, 1))))
                .isInstanceOf(ProdutoNaoEncontradoException.class)
                .hasMessage("produto.nao.encontrado");
        assertThat(estoque(123)).isEqualTo(15);
        assertThat(estoque(456)).isEqualTo(8);
    }

    private void cadastrar(int codigo, String preco, int estoque) {
        produtos.cadastrar(new CadastrarProdutoDto(codigo, new BigDecimal(preco)));
        produtos.entrada(new MovimentoEstoqueDto(codigo, estoque));
    }

    private int estoque(int codigo) {
        return produtos.consultar(new BuscarProdutoDto(codigo)).getEstoque();
    }
}
