package br.ufrn.imd.ecommerce.auditoria.registro;

import java.util.LinkedHashMap;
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

    private final Map<Chave, MovimentoEstoque> historico = new LinkedHashMap<>();

    @Override
    public synchronized void registrar(List<MovimentoEstoque> movimentos) {
        movimentos.forEach(movimento ->
                historico.putIfAbsent(
                        new Chave(movimento.eventoId(), movimento.codigo()), movimento));
    }

    public synchronized List<MovimentoEstoque> consultar() {
        return List.copyOf(historico.values());
    }
}
