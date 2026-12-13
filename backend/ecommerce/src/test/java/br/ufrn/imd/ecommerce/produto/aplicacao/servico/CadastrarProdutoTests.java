package br.ufrn.imd.ecommerce.produto.aplicacao.servico;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.ufrn.imd.ecommerce.produto.adaptador.memoria.ProdutoRepositoryEmMemoria;
import br.ufrn.imd.ecommerce.produto.aplicacao.dto.BuscarProdutoDto;
import br.ufrn.imd.ecommerce.produto.aplicacao.dto.CadastrarProdutoDto;
import br.ufrn.imd.ecommerce.produto.aplicacao.dto.MovimentoEstoqueDto;
import br.ufrn.imd.ecommerce.produto.dominio.excecao.ProdutoJaExisteException;
import java.math.BigDecimal;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

@DisplayName("Versão 1 · Cadastrar Produto")
class CadastrarProdutoTests {
    private final ProdutoService service = new ProdutoService(new ProdutoRepositoryEmMemoria());

    @Test
    @DisplayName("produto criado com o código e o preço informados e estoque igual a zero")
    void criaComCodigoPrecoEEstoqueZero() {
        var criado = service.cadastrar(new CadastrarProdutoDto(123, new BigDecimal("59.90")));

        assertThat(criado.getCodigo()).isEqualTo(123);
        assertThat(criado.getPreco()).isEqualByComparingTo("59.90");
        assertThat(criado.getEstoque()).isZero();
        var salvo = service.consultar(new BuscarProdutoDto(123));
        assertThat(salvo.getPreco()).isEqualByComparingTo("59.90");
        assertThat(salvo.getEstoque()).isZero();
    }

    @Test
    @DisplayName("rejeição de código já cadastrado")
    void rejeitaCodigoJaCadastrado() {
        service.cadastrar(new CadastrarProdutoDto(123, new BigDecimal("59.90")));
        service.entrada(new MovimentoEstoqueDto(123, 15));

        assertThatThrownBy(() ->
                        service.cadastrar(new CadastrarProdutoDto(123, new BigDecimal("10.00"))))
                .isInstanceOf(ProdutoJaExisteException.class)
                .hasMessage("produto.ja.existe");
        var existente = service.consultar(new BuscarProdutoDto(123));
        assertThat(existente.getPreco()).isEqualByComparingTo("59.90");
        assertThat(existente.getEstoque()).isEqualTo(15);
    }
}
