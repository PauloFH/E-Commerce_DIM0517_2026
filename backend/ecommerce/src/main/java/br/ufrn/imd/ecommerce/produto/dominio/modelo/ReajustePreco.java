package br.ufrn.imd.ecommerce.produto.dominio.modelo;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * Preços vigente e reajustado de um produto, em reais.
 *
 * @param codigo identificador do produto
 * @param precoAnterior preço antes do reajuste
 * @param preco preço calculado ou gravado
 */
public record ReajustePreco(Integer codigo, BigDecimal precoAnterior, BigDecimal preco) {
    private static final BigDecimal PRECO_MAXIMO = new BigDecimal("9999999999.99");

    /**
     * Calcula o preço final sem arredondar a taxa ou o resultado intermediário.
     *
     * @param produto produto com o preço vigente
     * @param taxa taxa percentual positiva
     * @return preços antes e depois do cálculo, sem mudar o produto
     * @throws ArithmeticException se o preço arredondado exceder a capacidade do banco
     */
    public static ReajustePreco calcular(Produto produto, BigDecimal taxa) {
        BigDecimal anterior = produto.getPreco();
        BigDecimal fator = BigDecimal.ONE.add(taxa.movePointLeft(2));
        BigDecimal novo = anterior.multiply(fator).setScale(2, RoundingMode.HALF_UP);

        if (novo.compareTo(PRECO_MAXIMO) > 0) {
            throw new ArithmeticException("Preço ultrapassa a capacidade de NUMERIC(12,2)");
        }

        return new ReajustePreco(produto.getCodigo(), anterior, novo);
    }
}
