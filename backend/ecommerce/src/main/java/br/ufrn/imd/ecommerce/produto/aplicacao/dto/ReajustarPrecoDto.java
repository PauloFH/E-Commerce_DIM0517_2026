package br.ufrn.imd.ecommerce.produto.aplicacao.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.math.BigDecimal;

/**
 * Entrada do caso de uso de reajuste de importados.
 *
 * @param taxa taxa percentual obrigatória e positiva
 */
public record ReajustarPrecoDto(
        @NotNull(message = "produto.reajuste.taxa.obrigatoria")
                @Positive(message = "produto.reajuste.taxa.positiva")
                BigDecimal taxa) {}
