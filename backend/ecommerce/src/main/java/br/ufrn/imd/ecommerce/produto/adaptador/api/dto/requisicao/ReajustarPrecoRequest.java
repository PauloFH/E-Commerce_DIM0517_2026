package br.ufrn.imd.ecommerce.produto.adaptador.api.dto.requisicao;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

/**
 * Corpo do reajuste de preços.
 *
 * @param taxa taxa percentual obrigatória e positiva
 */
public record ReajustarPrecoRequest(
        @Schema(requiredMode = Schema.RequiredMode.REQUIRED, example = "10.5") BigDecimal taxa) {}
