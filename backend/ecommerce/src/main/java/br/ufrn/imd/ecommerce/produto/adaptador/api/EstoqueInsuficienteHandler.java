package br.ufrn.imd.ecommerce.produto.adaptador.api;

import br.ufrn.imd.ecommerce.produto.dominio.excecao.EstoqueInsuficienteException;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** Responde a falta de estoque da saída e da venda com o corpo simples exigido pelo contrato. */
@RestControllerAdvice
class EstoqueInsuficienteHandler {

    /**
     * A frase é sempre em português, independentemente do {@code Accept-Language}.
     *
     * @param exception produto sem estoque suficiente
     * @return 409 com {@code {"erro": "Estoque insuficiente para o produto <codigo>"}}
     */
    @ExceptionHandler(EstoqueInsuficienteException.class)
    ResponseEntity<Map<String, String>> estoqueInsuficiente(
            EstoqueInsuficienteException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("erro", exception.getMessage()));
    }
}
