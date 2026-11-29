package br.ufrn.imd.ecommerce.produto;

import java.time.Instant;
import java.util.UUID;

/**
 * Entrada de unidades no estoque de um produto. {@code id} e {@code instante} identificam a
 * operação e podem ser nulos em eventos gravados antes de existirem.
 */
public record EstoqueEntrou(
        UUID id, Integer codigo, Integer quantidade, Integer estoque, Instant instante) {}
