package br.ufrn.imd.ecommerce.auditoria;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

import br.ufrn.imd.ecommerce.auditoria.registro.MovimentoEstoque;
import br.ufrn.imd.ecommerce.auditoria.registro.MovimentoEstoque.Tipo;
import br.ufrn.imd.ecommerce.auditoria.registro.MovimentosEmMemoria;
import br.ufrn.imd.ecommerce.produto.adaptador.api.ProdutoApi;
import br.ufrn.imd.ecommerce.produto.adaptador.api.dto.requisicao.CadastrarProdutoRequest;
import br.ufrn.imd.ecommerce.produto.adaptador.api.dto.requisicao.MovimentoEstoqueRequest;
import br.ufrn.imd.ecommerce.produto.dominio.excecao.EstoqueInsuficienteException;
import br.ufrn.imd.ecommerce.venda.VendaRealizada;
import br.ufrn.imd.ecommerce.venda.adaptador.api.VendaApi;
import br.ufrn.imd.ecommerce.venda.adaptador.api.dto.requisicao.ItemVendaRequest;
import br.ufrn.imd.ecommerce.venda.adaptador.api.dto.requisicao.VendaRequest;
import jakarta.validation.ConstraintViolationException;
import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.modulith.test.ApplicationModuleTest;
import org.springframework.modulith.test.Scenario;

@ApplicationModuleTest(extraIncludes = {"produto", "venda", "compartilhado"})
class AuditoriaMemoriaTests {
    private static final Instant OPERACAO = Instant.parse("2026-03-04T05:06:07.123456Z");

    @TestConfiguration
    static class RelogioFixo {
        @Bean
        @Primary
        Clock relogioFixo() {
            return Clock.fixed(OPERACAO, ZoneOffset.UTC);
        }
    }

    @Autowired private ProdutoApi produtos;
    @Autowired private VendaApi vendas;
    @Autowired private MovimentosEmMemoria movimentos;

    @Test
    void registraEntradaSaidaEVendaAgrupada(Scenario scenario) {
        produtos.cadastrar(new CadastrarProdutoRequest(321, new BigDecimal("2.50"), null));
        produtos.entrada(321, new MovimentoEstoqueRequest(10));
        produtos.saida(321, new MovimentoEstoqueRequest(2));
        assertThatThrownBy(() -> produtos.saida(321, new MovimentoEstoqueRequest(0)))
                .isInstanceOf(ConstraintViolationException.class);

        var pedido =
                new VendaRequest(
                        List.of(new ItemVendaRequest(321, 1), new ItemVendaRequest(321, 2)));

        scenario.stimulate(tx -> vendas.vender(pedido))
                .andWaitForStateChange(
                        movimentos::consultar,
                        registros ->
                                registros.stream()
                                                .filter(registro -> registro.codigo() == 321)
                                                .count()
                                        == 3)
                .andVerifyEvents(eventos ->
                        assertThat(eventos.ofType(VendaRealizada.class))
                                .extracting(VendaRealizada::itens)
                                .containsExactly(List.of(new VendaRealizada.Item(321, 3, 5))));

        var registros = movimentos.consultar();
        assertThat(registros)
                .filteredOn(registro -> registro.codigo() == 321)
                .extracting(
                        MovimentoEstoque::tipo,
                        MovimentoEstoque::codigo,
                        MovimentoEstoque::quantidade,
                        MovimentoEstoque::estoqueResultante)
                .containsExactlyInAnyOrder(
                        tuple(Tipo.ENTRADA, 321, 10, 10),
                        tuple(Tipo.SAIDA, 321, 2, 8),
                        tuple(Tipo.VENDA, 321, 3, 5));
        assertThat(registros)
                .filteredOn(registro -> registro.codigo() == 321)
                .extracting(MovimentoEstoque::instante)
                .containsOnly(OPERACAO);
    }

    @Test
    void saidaRecusadaPorFaltaDeEstoqueNaoRegistraMovimento(Scenario scenario) {
        produtos.cadastrar(new CadastrarProdutoRequest(322, BigDecimal.ONE, null));
        produtos.entrada(322, new MovimentoEstoqueRequest(3));

        assertThatThrownBy(() -> produtos.saida(322, new MovimentoEstoqueRequest(5)))
                .isInstanceOf(EstoqueInsuficienteException.class);
        produtos.saida(322, new MovimentoEstoqueRequest(3));

        scenario.stimulate(tx -> produtos.consultar(322))
                .andWaitForStateChange(
                        movimentos::consultar,
                        registros ->
                                registros.stream()
                                                .filter(registro -> registro.codigo() == 322)
                                                .count()
                                        == 2)
                .andVerify(registros ->
                        assertThat(registros)
                                .filteredOn(registro -> registro.codigo() == 322)
                                .extracting(
                                        MovimentoEstoque::tipo, MovimentoEstoque::estoqueResultante)
                                .containsExactlyInAnyOrder(
                                        tuple(Tipo.ENTRADA, 3), tuple(Tipo.SAIDA, 0)));
    }
}
