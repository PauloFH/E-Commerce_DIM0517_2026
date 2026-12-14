package br.ufrn.imd.ecommerce.produto.dominio.modelo;

import java.math.BigDecimal;
import java.util.Objects;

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
     * @throws NullPointerException se o tipo for nulo
     * @throws IllegalArgumentException se o destaque não tiver pontuação não negativa ou o normal
     *     tiver pontuação
     */
    public Produto(
            Integer codigo,
            BigDecimal preco,
            Integer estoque,
            TipoProduto tipo,
            Integer pontuacao) {
        Objects.requireNonNull(tipo, "tipo");

        if ((tipo == TipoProduto.DESTAQUE) != (pontuacao != null)) {
            throw new IllegalArgumentException("Só o destaque tem pontuação");
        }

        if (pontuacao != null && pontuacao < 0) {
            throw new IllegalArgumentException("Pontuação não pode ser negativa");
        }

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

    /**
     * Pontos que uma venda desta quantidade rende a um destaque: 1 a cada 10 unidades, em divisão
     * inteira.
     *
     * @param quantidade unidades vendidas, positivas
     * @return pontos ganhos
     */
    public static int pontosDaVenda(int quantidade) {
        return quantidade / 10;
    }

    /**
     * Pontuação depois de vender a quantidade; só o destaque pontua e o total satura em {@link
     * Integer#MAX_VALUE}.
     *
     * @param quantidade unidades vendidas, positivas
     * @return nova pontuação, ou a atual se o produto não pontua
     */
    public Integer pontuacaoAposVenda(int quantidade) {
        if (tipo != TipoProduto.DESTAQUE) {
            return pontuacao;
        }

        return (int) Math.min((long) pontuacao + pontosDaVenda(quantidade), Integer.MAX_VALUE);
    }
}
