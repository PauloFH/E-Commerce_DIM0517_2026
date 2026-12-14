package br.ufrn.imd.ecommerce.produto.estoque;

import java.math.BigDecimal;

/**
 * Situação de um produto depois de uma baixa de estoque, exposta aos outros módulos.
 *
 * @param preco preço unitário em reais
 * @param estoque unidades disponíveis após a baixa
 * @param pontuacao pontos de popularidade após a baixa; nulo se o produto não pontua
 */
public record ItemBaixado(BigDecimal preco, int estoque, Integer pontuacao) {}
