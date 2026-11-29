package br.ufrn.imd.ecommerce.venda;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Venda concluída e seus itens agrupados por produto. {@code id} e {@code instante} identificam a
 * operação e podem ser nulos em eventos gravados antes de existirem.
 */
public record VendaRealizada(UUID id, BigDecimal total, List<Item> itens, Instant instante) {
    public VendaRealizada {
        itens = List.copyOf(itens);
    }

    /** Dados de estoque de um item vendido. */
    public record Item(Integer codigo, Integer quantidade, Integer estoque) {}
}
