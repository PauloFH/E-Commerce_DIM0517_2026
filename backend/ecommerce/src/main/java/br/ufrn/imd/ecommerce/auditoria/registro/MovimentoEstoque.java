package br.ufrn.imd.ecommerce.auditoria.registro;

import java.time.Instant;
import java.util.UUID;

/**
 * Registro de unidades movimentadas e do saldo após a operação. O instante é o da operação, em UTC,
 * e {@code eventoId} identifica o evento de origem: no mesmo evento, cada código vale um movimento.
 */
public record MovimentoEstoque(
        UUID eventoId,
        Tipo tipo,
        int codigo,
        int quantidade,
        int estoqueResultante,
        Instant instante) {
    public enum Tipo {
        ENTRADA,
        SAIDA,
        VENDA
    }
}
