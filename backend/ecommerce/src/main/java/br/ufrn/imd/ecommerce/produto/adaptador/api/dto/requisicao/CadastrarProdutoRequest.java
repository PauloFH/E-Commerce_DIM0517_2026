package br.ufrn.imd.ecommerce.produto.adaptador.api.dto.requisicao;

import br.ufrn.imd.ecommerce.produto.dominio.modelo.TipoProduto;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;

/**
 * Corpo HTTP do cadastro; restrições são executadas nos DTOs da aplicação.
 *
 * @param codigo identificador positivo obrigatório
 * @param preco preço não negativo obrigatório em reais
 * @param tipo NORMAL, DESTAQUE ou IMPORTADO; opcional, ausente vale NORMAL
 * @param estoque saldo inicial em unidades, opcional e com padrão zero
 */
public record CadastrarProdutoRequest(
        Integer codigo,
        BigDecimal preco,
        @Schema(defaultValue = "NORMAL") TipoProduto tipo,
        @Schema(
                        types = {"integer", "null"},
                        minimum = "0",
                        defaultValue = "0")
                @PositiveOrZero(message = "produto.estoque.inicial.nao.negativo")
                Integer estoque) {

    /** Cria uma requisição com o estoque inicial omitido. */
    public CadastrarProdutoRequest(Integer codigo, BigDecimal preco, TipoProduto tipo) {
        this(codigo, preco, tipo, null);
    }
}
