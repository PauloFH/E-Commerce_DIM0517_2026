package br.ufrn.imd.ecommerce.auditoria.registro;

import static org.assertj.core.api.Assertions.assertThat;

import br.ufrn.imd.ecommerce.auditoria.registro.MovimentoEstoque.Tipo;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class MovimentosEmMemoriaTests {
    private final MovimentosEmMemoria movimentos = new MovimentosEmMemoria();

    private static MovimentoEstoque movimento(UUID evento, int codigo, Instant instante) {
        return new MovimentoEstoque(evento, Tipo.ENTRADA, codigo, 1, 1, instante);
    }

    @Test
    void devolveSoOQueFoiGravadoAgora() {
        var evento = UUID.randomUUID();
        var primeiro = movimento(evento, 1, Instant.parse("2026-11-29T10:00:00Z"));

        assertThat(movimentos.registrar(List.of(primeiro))).containsExactly(primeiro);
        assertThat(movimentos.registrar(List.of(primeiro))).isEmpty();
        assertThat(movimentos.consultar()).containsExactly(primeiro);
    }

    @Test
    void consultaNaOrdemDasOperacoesENaoNaDoProcessamento() {
        var depois = movimento(UUID.randomUUID(), 1, Instant.parse("2026-11-29T10:05:00Z"));
        var antes = movimento(UUID.randomUUID(), 2, Instant.parse("2026-11-29T10:00:00Z"));

        movimentos.registrar(List.of(depois));
        movimentos.registrar(List.of(antes));

        assertThat(movimentos.consultar()).containsExactly(antes, depois);
    }
}
