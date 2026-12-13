package br.ufrn.imd.ecommerce.auditoria.registro;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/** Histórico volátil, restrito à instância atual; ignora o movimento já registrado. */
@Component
@Profile("!postgres")
public class MovimentosEmMemoria implements Movimentos {
    private record Chave(UUID eventoId, int codigo) {}

    private final Map<Chave, MovimentoEstoque> historico = new HashMap<>();

    @Override
    public synchronized List<MovimentoEstoque> registrar(List<MovimentoEstoque> movimentos) {
        List<MovimentoEstoque> gravados = new ArrayList<>();
        for (MovimentoEstoque movimento : movimentos) {
            if (historico.putIfAbsent(
                            new Chave(movimento.eventoId(), movimento.codigo()), movimento)
                    == null) {
                gravados.add(movimento);
            }
        }
        return gravados;
    }

    /**
     * @return os movimentos na ordem das operações, e não na do processamento dos eventos
     */
    public synchronized List<MovimentoEstoque> consultar() {
        return historico.values().stream()
                .sorted(Comparator.comparing(MovimentoEstoque::instante))
                .toList();
    }
}
