package br.ufrn.imd.ecommerce.produto.dominio.modelo;

import java.math.BigDecimal;

/**
 * Produto imutável; preço em reais e estoque em unidades inteiras. A pontuação é nula para quem não
 * é destaque.
 */
public final class Produto {
    private final Integer codigo;
    private final BigDecimal preco;
    private final Integer estoque;
    private final TipoProduto tipo;
    private final Integer pontuacao;

    /**
     * Constrói um produto NORMAL, sem pontuação.
     *
     * @param codigo identificador do produto
     * @param preco preço em reais
     * @param estoque quantidade em unidades
     */
    public Produto(Integer codigo, BigDecimal preco, Integer estoque) {
        this(codigo, preco, estoque, TipoProduto.NORMAL, null);
    }

    /**
     * Constrói um retrato do produto com valores previamente validados pela aplicação.
     *
     * @param codigo identificador do produto
     * @param preco preço em reais
     * @param estoque quantidade em unidades
     * @param tipo tipo do produto
     * @param pontuacao pontos de popularidade, nulo se o tipo não pontua
     */
    public Produto(
            Integer codigo,
            BigDecimal preco,
            Integer estoque,
            TipoProduto tipo,
            Integer pontuacao) {
        this.codigo = codigo;
        this.preco = preco;
        this.estoque = estoque;
        this.tipo = tipo;
        this.pontuacao = pontuacao;
    }

    /**
     * @return identificador do produto
     */
    public Integer getCodigo() {
        return codigo;
    }

    /**
     * @return preço em reais
     */
    public BigDecimal getPreco() {
        return preco;
    }

    /**
     * @return quantidade em unidades
     */
    public Integer getEstoque() {
        return estoque;
    }

    /**
     * @return tipo do produto
     */
    public TipoProduto getTipo() {
        return tipo;
    }

    /**
     * @return pontos de popularidade, nulo se o tipo não pontua
     */
    public Integer getPontuacao() {
        return pontuacao;
    }
}
