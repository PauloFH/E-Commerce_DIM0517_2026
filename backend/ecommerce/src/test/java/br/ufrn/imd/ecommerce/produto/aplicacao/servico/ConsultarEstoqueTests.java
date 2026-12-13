package br.ufrn.imd.ecommerce.produto.aplicacao.servico;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.ufrn.imd.ecommerce.produto.adaptador.memoria.ProdutoRepositoryEmMemoria;
import br.ufrn.imd.ecommerce.produto.aplicacao.dto.BuscarProdutoDto;
import br.ufrn.imd.ecommerce.produto.aplicacao.dto.CadastrarProdutoDto;
import br.ufrn.imd.ecommerce.produto.aplicacao.dto.MovimentoEstoqueDto;
import br.ufrn.imd.ecommerce.produto.dominio.excecao.ProdutoNaoEncontradoException;
import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Versão 1 · Consultar Estoque")
class ConsultarEstoqueTests {
    private final ProdutoService service = new ProdutoService(new ProdutoRepositoryEmMemoria());

    @Test
    @DisplayName("retorno do estoque correto")
    void retornaOEstoqueCorreto() {
        service.cadastrar(new CadastrarProdutoDto(123, new BigDecimal("59.90")));
        service.entrada(new MovimentoEstoqueDto(123, 15));

        assertThat(service.consultar(new BuscarProdutoDto(123)).getEstoque()).isEqualTo(15);
    }

    @Test
    @DisplayName("erro para produto inexistente")
    void erroParaProdutoInexistente() {
        assertThatThrownBy(() -> service.consultar(new BuscarProdutoDto(999)))
                .isInstanceOf(ProdutoNaoEncontradoException.class)
                .hasMessage("produto.nao.encontrado");
    }
}
