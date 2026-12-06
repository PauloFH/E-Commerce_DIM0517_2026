package br.ufrn.imd.ecommerce.produto.adaptador.api.dto.resposta;

import br.ufrn.imd.ecommerce.produto.dominio.modelo.TipoProduto;
import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Resultado HTTP de uma consulta de estoque.
 *
 * @param codigo identificador do produto
 * @param estoque unidades disponíveis
 * @param tipo NORMAL, DESTAQUE ou IMPORTADO
 * @param pontuacao pontos de popularidade; nulo para NORMAL e IMPORTADO
 */
public record EstoqueDto(
        Integer codigo,
        Integer estoque,
        TipoProduto tipo,
        @Schema(types = {"integer", "null"}) Integer pontuacao) {}
