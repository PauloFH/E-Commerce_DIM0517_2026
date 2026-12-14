package br.ufrn.imd.ecommerce.produto.aplicacao.dto;

import br.ufrn.imd.ecommerce.produto.dominio.modelo.TipoProduto;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;

/**
 * Entrada do cadastro, com restrições verificadas pelo serviço.
 *
 * @param codigo identificador obrigatório e positivo
 * @param preco preço obrigatório e não negativo em reais
 * @param tipo tipo opcional; nulo equivale a NORMAL
 * @param estoque saldo inicial em unidades, opcional e com padrão zero
 */
public record CadastrarProdutoDto(
        @NotNull(message = "produto.codigo.obrigatorio")
                @Positive(message = "produto.codigo.positivo")
                Integer codigo,
        @NotNull(message = "produto.preco.obrigatorio")
                @PositiveOrZero(message = "produto.preco.nao.negativo")
                BigDecimal preco,
        TipoProduto tipo,
        @PositiveOrZero(message = "produto.estoque.inicial.nao.negativo") Integer estoque) {

    /** Cadastro do tipo informado com estoque inicial omitido. */
    public CadastrarProdutoDto(Integer codigo, BigDecimal preco, TipoProduto tipo) {
        this(codigo, preco, tipo, null);
    }

    /**
     * Cadastro de produto NORMAL.
     *
     * @param codigo identificador obrigatório e positivo
     * @param preco preço obrigatório e não negativo em reais
     */
    public CadastrarProdutoDto(Integer codigo, BigDecimal preco) {
        this(codigo, preco, null, null);
    }
}
