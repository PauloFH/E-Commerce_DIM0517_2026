package br.ufrn.imd.ecommerce.produto.dominio.excecao;

/**
 * Estoque menor que a quantidade pedida; nada foi alterado. Não é uma {@code ExcecaoNegocio}: a API
 * responde com um corpo próprio, e não com Problem Detail.
 */
public final class EstoqueInsuficienteException extends RuntimeException {
    private final Integer codigo;

    /**
     * @param codigo código do produto sem estoque suficiente
     */
    public EstoqueInsuficienteException(Integer codigo) {
        super("Estoque insuficiente para o produto " + codigo);
        this.codigo = codigo;
    }

    /**
     * @return código do produto sem estoque suficiente
     */
    public Integer getCodigo() {
        return codigo;
    }
}
