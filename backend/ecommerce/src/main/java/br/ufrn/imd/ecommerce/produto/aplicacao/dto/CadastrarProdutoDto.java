package br.ufrn.imd.ecommerce.produto.aplicacao.dto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;
import java.math.BigDecimal;

/**
 * Entrada do cadastro, com restrições verificadas pelo serviço.
 *
 * @param codigo identificador obrigatório e positivo
 * @param preco preço obrigatório e não negativo em reais
 */
public record CadastrarProdutoDto(
        @NotNull(message = "produto.codigo.obrigatorio")
                @Positive(message = "produto.codigo.positivo")
                Integer codigo,
        @NotNull(message = "produto.preco.obrigatorio")
                @PositiveOrZero(message = "produto.preco.nao.negativo")
                BigDecimal preco) {}
