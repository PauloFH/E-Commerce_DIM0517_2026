package br.ufrn.imd.ecommerce.produto;

import java.time.Instant;
import java.util.UUID;

/**
 * Saída de unidades do estoque de um produto. {@code id} e {@code instante} identificam a operação
 * e podem ser nulos em eventos gravados antes de existirem.
 */
public record EstoqueSaiu(
        UUID id, Integer codigo, Integer quantidade, Integer estoque, Instant instante) {}
