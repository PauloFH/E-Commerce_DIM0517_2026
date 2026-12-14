package br.ufrn.imd.ecommerce.produto.adaptador.api.dto.resposta;

import br.ufrn.imd.ecommerce.produto.dominio.modelo.TipoProduto;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

/**
 * Representação HTTP de um produto.
 *
 * @param codigo identificador
 * @param preco preço em reais
 * @param estoque unidades disponíveis
 * @param tipo NORMAL, DESTAQUE ou IMPORTADO
 * @param pontuacao pontos de popularidade; nulo para NORMAL e IMPORTADO
 */
public record ProdutoDto(
        Integer codigo,
        BigDecimal preco,
        Integer estoque,
        TipoProduto tipo,
        @Schema(types = {"integer", "null"}) Integer pontuacao) {}
