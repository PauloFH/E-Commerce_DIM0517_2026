package br.ufrn.imd.ecommerce.auditoria;

import static org.assertj.core.api.Assertions.assertThat;

import br.ufrn.imd.ecommerce.auditoria.registro.MovimentoEstoque;
import br.ufrn.imd.ecommerce.auditoria.registro.MovimentosEmMemoria;
import br.ufrn.imd.ecommerce.produto.EstoqueEntrou;
import br.ufrn.imd.ecommerce.produto.EstoqueSaiu;
import br.ufrn.imd.ecommerce.venda.VendaRealizada;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import tools.jackson.databind.json.JsonMapper;

class AuditoriaListenerTests {
    private static final Instant OPERACAO = Instant.parse("2020-01-02T03:04:05.123456Z");
    private final MovimentosEmMemoria movimentos = new MovimentosEmMemoria();
    private final AuditoriaListener listener = new AuditoriaListener(movimentos);

    @BeforeEach
    void abrirSincronizacao() {
        TransactionSynchronizationManager.initSynchronization();
    }

    @AfterEach
    void fecharSincronizacao() {
        TransactionSynchronizationManager.clearSynchronization();
    }

    @Test
    void eventoEntregueDuasVezesGeraUmMovimento() {
        var entrada = new EstoqueEntrou(UUID.randomUUID(), 1, 5, 5, OPERACAO);
        var saida = new EstoqueSaiu(UUID.randomUUID(), 1, 2, 3, OPERACAO);
        var venda =
                new VendaRealizada(
                        UUID.randomUUID(),
                        BigDecimal.TEN,
                        List.of(new VendaRealizada.Item(1, 1, 2), new VendaRealizada.Item(2, 4, 0)),
                        OPERACAO);

        for (int entrega = 0; entrega < 2; entrega++) {
            listener.aoEntrar(entrada);
            listener.aoSair(saida);
            listener.aoVender(venda);
        }

        assertThat(movimentos.consultar()).hasSize(4);
    }

    @Test
    void usaOInstanteDaOperacaoEmVezDoDoProcessamento() {
        listener.aoEntrar(new EstoqueEntrou(UUID.randomUUID(), 1, 5, 5, OPERACAO));
        listener.aoVender(
                new VendaRealizada(
                        UUID.randomUUID(),
                        BigDecimal.ONE,
                        List.of(new VendaRealizada.Item(1, 1, 4)),
                        OPERACAO));

        assertThat(movimentos.consultar())
                .extracting(MovimentoEstoque::instante)
                .containsOnly(OPERACAO);
    }

    // sem id não dá para reconhecer o reenvio: duas operações antigas iguais não podem virar uma só
    @Test
    void eventoAntigoSemIdNemInstanteDeserializaENuncaPerdeMovimento() {
        var json = JsonMapper.builder().build();
        var entrada =
                json.readValue(
                        "{\"codigo\":1,\"quantidade\":5,\"estoque\":5}", EstoqueEntrou.class);
        var venda =
                json.readValue(
                        "{\"total\":3.00,\"itens\":[{\"codigo\":1,\"quantidade\":1,\"estoque\":4}]}",
                        VendaRealizada.class);

        assertThat(entrada.id()).isNull();
        assertThat(entrada.instante()).isNull();

        for (int entrega = 0; entrega < 2; entrega++) {
            listener.aoEntrar(entrada);
            listener.aoVender(venda);
        }

        assertThat(movimentos.consultar())
                .hasSize(4)
                .allSatisfy(movimento -> {
                    assertThat(movimento.eventoId()).isNotNull();
                    assertThat(movimento.instante()).isNotNull();
                });
    }
}
