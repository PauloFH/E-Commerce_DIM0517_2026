package br.ufrn.imd.ecommerce.produto.dominio.modelo;

/** Tipo do produto; só o destaque acumula pontuação de popularidade. */
public enum TipoProduto {
    /** Produto comum, sem pontuação. */
    NORMAL(null),
    /** Produto com pontuação inteira de popularidade, que começa em 10. */
    DESTAQUE(10),
    /** Produto sem pontuação, sujeito ao reajuste em lote. */
    IMPORTADO(null);

    private final Integer pontuacaoInicial;

    TipoProduto(Integer pontuacaoInicial) {
        this.pontuacaoInicial = pontuacaoInicial;
    }

    /**
     * @return pontuação do cadastro, ou nulo se o tipo não pontua
     */
    public Integer getPontuacaoInicial() {
        return pontuacaoInicial;
    }
}
