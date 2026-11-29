package br.ufrn.imd.ecommerce.produto.aplicacao.servico;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.ufrn.imd.ecommerce.produto.adaptador.memoria.ProdutoRepositoryEmMemoria;
import br.ufrn.imd.ecommerce.produto.aplicacao.dto.BuscarProdutoDto;
import br.ufrn.imd.ecommerce.produto.aplicacao.dto.CadastrarProdutoDto;
import br.ufrn.imd.ecommerce.produto.aplicacao.dto.MovimentoEstoqueDto;
import br.ufrn.imd.ecommerce.produto.dominio.excecao.ProdutoNaoEncontradoException;
import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Versão 1 · Saída de Estoque")
class SaidaEstoqueTests {
    private final ProdutoService service = new ProdutoService(new ProdutoRepositoryEmMemoria());

    @BeforeEach
    void cadastrarProdutoComEstoque() {
        service.cadastrar(new CadastrarProdutoDto(123, new BigDecimal("59.90")));
        service.entrada(new MovimentoEstoqueDto(123, 15));
    }

    @Test
    @DisplayName("caso normal")
    void subtraiAQuantidadeDoEstoque() {
        assertThat(service.saida(new MovimentoEstoqueDto(123, 10))).isEqualTo(5);
        assertThat(service.consultar(new BuscarProdutoDto(123)).getEstoque()).isEqualTo(5);
    }

    @Test
    @DisplayName("erro para produto inexistente")
    void erroParaProdutoInexistente() {
        assertThatThrownBy(() -> service.saida(new MovimentoEstoqueDto(999, 1)))
                .isInstanceOf(ProdutoNaoEncontradoException.class)
                .hasMessage("produto.nao.encontrado");
    }

    @Test
    @DisplayName("saída maior que o estoque é permitida e deixa o estoque negativo")
    void saidaMaiorQueOEstoqueDeixaNegativo() {
        assertThat(service.saida(new MovimentoEstoqueDto(123, 20))).isEqualTo(-5);
        assertThat(service.consultar(new BuscarProdutoDto(123)).getEstoque()).isEqualTo(-5);
    }
}
