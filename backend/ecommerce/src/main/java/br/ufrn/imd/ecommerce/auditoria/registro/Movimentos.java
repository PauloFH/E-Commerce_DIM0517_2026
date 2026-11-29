package br.ufrn.imd.ecommerce.auditoria.registro;

import java.util.List;

/** Armazena todos os movimentos de uma operação como uma unidade. */
public interface Movimentos {
    /**
     * Grava os movimentos ainda não registrados; o mesmo evento e código não entram duas vezes.
     *
     * @param movimentos movimentos de uma operação
     * @return os movimentos gravados agora, sem os que já existiam
     */
    List<MovimentoEstoque> registrar(List<MovimentoEstoque> movimentos);
}
