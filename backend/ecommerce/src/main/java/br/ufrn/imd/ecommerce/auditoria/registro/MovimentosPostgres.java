package br.ufrn.imd.ecommerce.auditoria.registro;

import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import org.springframework.context.annotation.Profile;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

/** Persiste os movimentos na transação do listener; o movimento já gravado é ignorado. */
@Component
@Profile("postgres")
class MovimentosPostgres implements Movimentos {
    private final JdbcClient jdbc;

    MovimentosPostgres(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<MovimentoEstoque> registrar(List<MovimentoEstoque> movimentos) {
        List<MovimentoEstoque> gravados = new ArrayList<>();
        for (MovimentoEstoque movimento : movimentos) {
            int linhas =
                    jdbc.sql(
                                    """
                                    INSERT INTO movimento_estoque
                                        (evento_id, tipo, codigo, quantidade, estoque_resultante, instante)
                                    VALUES (?, ?, ?, ?, ?, ?)
                                    ON CONFLICT (evento_id, codigo) DO NOTHING
                                    """)
                            .params(
                                    movimento.eventoId(),
                                    movimento.tipo().name(),
                                    movimento.codigo(),
                                    movimento.quantidade(),
                                    movimento.estoqueResultante(),
                                    movimento.instante().atOffset(ZoneOffset.UTC))
                            .update();
            if (linhas > 0) {
                gravados.add(movimento);
            }
        }
        return gravados;
    }
}
