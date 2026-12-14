package br.ufrn.imd.ecommerce.produto.aplicacao.servico;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.ufrn.imd.ecommerce.produto.EstoqueEntrou;
import br.ufrn.imd.ecommerce.produto.adaptador.memoria.ProdutoRepositoryEmMemoria;
import br.ufrn.imd.ecommerce.produto.aplicacao.dto.BuscarProdutoDto;
import br.ufrn.imd.ecommerce.produto.aplicacao.dto.CadastrarProdutoDto;
import br.ufrn.imd.ecommerce.produto.aplicacao.dto.MovimentoEstoqueDto;
import br.ufrn.imd.ecommerce.produto.dominio.excecao.ProdutoJaExisteException;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.ArrayList;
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
    void gravaSaldoInicialEPublicaSomenteParaCadastroPositivo() {
        var repositorio = new ProdutoRepositoryEmMemoria();
        var eventos = new ArrayList<Object>();
        var instante = Instant.parse("2026-03-04T05:06:07Z");

        try (var factory = Validation.buildDefaultValidatorFactory()) {
            var cadastro =
                    new ProdutoService(
                            repositorio,
                            factory.getValidator(),
                            eventos::add,
                            Clock.fixed(instante, ZoneOffset.UTC));

            assertThat(cadastro.cadastrar(new CadastrarProdutoDto(1, BigDecimal.ONE)).getEstoque())
                    .isZero();
            assertThat(
                            cadastro.cadastrar(new CadastrarProdutoDto(2, BigDecimal.ONE, null, 0))
                                    .getEstoque())
                    .isZero();
            assertThat(
                            cadastro.cadastrar(new CadastrarProdutoDto(3, BigDecimal.ONE, null, 20))
                                    .getEstoque())
                    .isEqualTo(20);
            assertThatThrownBy(() ->
                            cadastro.cadastrar(new CadastrarProdutoDto(3, BigDecimal.ONE, null, 5)))
                    .isInstanceOf(ProdutoJaExisteException.class);
            assertThatThrownBy(() ->
                            cadastro.cadastrar(
                                    new CadastrarProdutoDto(4, BigDecimal.ONE, null, -1)))
                    .isInstanceOf(ConstraintViolationException.class);
        }

        assertThat(repositorio.buscar(3).orElseThrow().getEstoque()).isEqualTo(20);
        assertThat(repositorio.buscar(4)).isEmpty();
        assertThat(eventos)
                .singleElement()
                .isInstanceOfSatisfying(
                        EstoqueEntrou.class,
                        evento -> {
                            assertThat(evento.id()).isNotNull();
                            assertThat(evento.codigo()).isEqualTo(3);
                            assertThat(evento.quantidade()).isEqualTo(20);
                            assertThat(evento.estoque()).isEqualTo(20);
                            assertThat(evento.instante()).isEqualTo(instante);
                        });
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
