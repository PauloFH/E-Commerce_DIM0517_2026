package br.ufrn.imd.ecommerce.produto.adaptador.api.dto.resposta;

/**
 * Resultado HTTP de uma entrada ou saída de estoque.
 *
 * @param codigo identificador do produto
 * @param estoque unidades disponíveis após a operação
 */
public record EstoqueMovimentadoDto(Integer codigo, Integer estoque) {}
