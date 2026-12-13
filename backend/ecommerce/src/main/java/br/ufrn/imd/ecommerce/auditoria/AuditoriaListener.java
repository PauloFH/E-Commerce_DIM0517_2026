package br.ufrn.imd.ecommerce.auditoria;

import br.ufrn.imd.ecommerce.auditoria.registro.MovimentoEstoque;
import br.ufrn.imd.ecommerce.auditoria.registro.MovimentoEstoque.Tipo;
import br.ufrn.imd.ecommerce.auditoria.registro.Movimentos;
import br.ufrn.imd.ecommerce.produto.EstoqueEntrou;
import br.ufrn.imd.ecommerce.produto.EstoqueSaiu;
import br.ufrn.imd.ecommerce.venda.VendaRealizada;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.modulith.events.ApplicationModuleListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

/**
 * Registra as movimentações depois da confirmação da operação de estoque. Eventos gravados antes de
 * existirem id e instante chegam com ambos nulos: recebem um id novo, para duas operações iguais
 * não virarem um movimento só, e o instante do processamento.
 */
@Component
class AuditoriaListener {
    private static final Logger LOG = LoggerFactory.getLogger(AuditoriaListener.class);
    private final Movimentos movimentos;

    AuditoriaListener(Movimentos movimentos) {
        this.movimentos = movimentos;
    }

    @ApplicationModuleListener
    public void aoEntrar(EstoqueEntrou evento) {
        registrar(
                List.of(
                        new MovimentoEstoque(
                                idOuNovo(evento.id()),
                                Tipo.ENTRADA,
                                evento.codigo(),
                                evento.quantidade(),
                                evento.estoque(),
                                instanteOuAgora(evento.instante()))));
    }

    @ApplicationModuleListener
    public void aoSair(EstoqueSaiu evento) {
        registrar(
                List.of(
                        new MovimentoEstoque(
                                idOuNovo(evento.id()),
                                Tipo.SAIDA,
                                evento.codigo(),
                                evento.quantidade(),
                                evento.estoque(),
                                instanteOuAgora(evento.instante()))));
    }

    @ApplicationModuleListener
    public void aoVender(VendaRealizada evento) {
        UUID id = idOuNovo(evento.id());
        Instant instante = instanteOuAgora(evento.instante());
        var registros =
                evento.itens().stream()
                        .map(item ->
                                new MovimentoEstoque(
                                        id,
                                        Tipo.VENDA,
                                        item.codigo(),
                                        item.quantidade(),
                                        item.estoque(),
                                        instante))
                        .toList();
        registrar(registros);
    }

    private static UUID idOuNovo(UUID id) {
        return id != null ? id : UUID.randomUUID();
    }

    private static Instant instanteOuAgora(Instant instante) {
        return instante != null ? instante : Instant.now();
    }

    /** Só anuncia os registros gravados agora, depois que a transação de auditoria confirma. */
    private void registrar(List<MovimentoEstoque> registros) {
        List<MovimentoEstoque> gravados = movimentos.registrar(registros);

        TransactionSynchronizationManager.registerSynchronization(
                new TransactionSynchronization() {
                    @Override
                    public void afterCommit() {
                        gravados.forEach(
                                movimento -> LOG.info("Movimento de estoque: {}", movimento));
                    }
                });
    }
}
