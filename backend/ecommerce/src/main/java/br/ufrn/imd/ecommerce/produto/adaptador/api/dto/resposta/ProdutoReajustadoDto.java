package br.ufrn.imd.ecommerce.produto.adaptador.api.dto.resposta;

import java.math.BigDecimal;

/**
 * Um item da consulta, prévia ou aplicação do reajuste.
 *
 * @param codigo identificador do importado
 * @param precoAnterior preço vigente antes do reajuste, em reais
 * @param preco preço consultado, calculado ou gravado, em reais
 */
public record ProdutoReajustadoDto(Integer codigo, BigDecimal precoAnterior, BigDecimal preco) {}
