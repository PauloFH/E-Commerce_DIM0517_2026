package br.ufrn.imd.ecommerce.produto.adaptador.api.dto.requisicao;

import br.ufrn.imd.ecommerce.produto.dominio.modelo.TipoProduto;
import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

/**
 * Corpo HTTP do cadastro; restrições são executadas nos DTOs da aplicação.
 *
 * @param codigo identificador positivo obrigatório
 * @param preco preço não negativo obrigatório em reais
 * @param tipo NORMAL, DESTAQUE ou IMPORTADO; opcional, ausente vale NORMAL
 */
public record CadastrarProdutoRequest(
        Integer codigo, BigDecimal preco, @Schema(defaultValue = "NORMAL") TipoProduto tipo) {}
