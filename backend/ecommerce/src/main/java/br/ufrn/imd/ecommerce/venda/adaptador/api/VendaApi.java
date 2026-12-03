package br.ufrn.imd.ecommerce.venda.adaptador.api;

import br.ufrn.imd.ecommerce.compartilhado.api.Problema;
import br.ufrn.imd.ecommerce.venda.adaptador.api.dto.requisicao.VendaRequest;
import br.ufrn.imd.ecommerce.venda.adaptador.api.dto.resposta.VendaResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

/** Contrato HTTP e documentação OpenAPI, separados da implementação do controller. */
@Tag(name = "Vendas", description = "Registro de vendas com baixa de estoque")
@RequestMapping("/loja/venda")
public interface VendaApi {
    /**
     * Registra uma venda: baixa o estoque de cada produto e calcula o total.
     *
     * @param request um ou mais itens, cada um com código e quantidade positivos
     * @return 201 com total e itens vendidos; 400 se inválida; 404 se algum produto não existir;
     *     409 se algum item estiver sem estoque
     */
    @Operation(
            summary = "Registrar venda",
            description =
                    "Recebe um ou mais itens com código e quantidade positivos, baixa o estoque de cada produto e calcula o total. A venda é atômica: se algum item for inválido, inexistente ou sem estoque, nenhum estoque muda. Itens com o mesmo código têm as quantidades somadas e aparecem uma única vez na resposta. Na mesma operação, cada produto DESTAQUE vendido ganha quantidade / 10 pontos de popularidade (divisão inteira, depois de somar as repetições do código); venda recusada não pontua e produto NORMAL não tem pontuação. Cada item da resposta traz a pontuacao resultante, nula para NORMAL. Operação não idempotente: cada chamada bem-sucedida baixa o estoque novamente.")
    @Parameter(
            name = "Accept-Language",
            in = ParameterIn.HEADER,
            description = "Idioma das mensagens de erro: pt-BR ou en; padrão pt-BR.",
            schema = @Schema(type = "string"),
            example = "en")
    @ApiResponse(
            responseCode = "201",
            description = "Venda registrada",
            content =
                    @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = VendaResponse.class),
                            examples =
                                    @ExampleObject(
                                            value =
                                                    "{\"total\":189.70,\"itens\":[{\"codigo\":123,\"quantidade\":2,\"subtotal\":119.80,\"estoque\":13,\"pontuacao\":null},{\"codigo\":456,\"quantidade\":1,\"subtotal\":69.90,\"estoque\":7,\"pontuacao\":null}]}")))
    @ApiResponse(
            responseCode = "400",
            description = "Lista de itens ausente ou vazia, ou item inválido",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = Problema.class)))
    @ApiResponse(
            responseCode = "404",
            description = "Produto não encontrado",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = Problema.class),
                            examples =
                                    @ExampleObject(
                                            value =
                                                    "{\"type\":\"about:blank\",\"title\":\"Not Found\",\"status\":404,\"detail\":\"produto.nao.encontrado\",\"instance\":\"/loja/venda\",\"argumentos\":[999]}")))
    @ApiResponse(
            responseCode = "409",
            description =
                    "Estoque insuficiente: informa o primeiro item sem estoque, na ordem recebida; nenhum estoque muda. A frase é sempre em português.",
            content =
                    @Content(
                            mediaType = "application/json",
                            schema = @Schema(type = "object"),
                            examples =
                                    @ExampleObject(
                                            value =
                                                    "{\"erro\":\"Estoque insuficiente para o produto 123\"}")))
    @PostMapping(consumes = "application/json", produces = "application/json")
    ResponseEntity<VendaResponse> vender(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                            required = true,
                            content =
                                    @Content(
                                            mediaType = "application/json",
                                            schema =
                                                    @Schema(
                                                            implementation = VendaRequest.class,
                                                            requiredProperties = {"itens"}),
                                            examples =
                                                    @ExampleObject(
                                                            value =
                                                                    "{\"itens\":[{\"codigo\":123,\"quantidade\":2},{\"codigo\":456,\"quantidade\":1}]}")))
                    @RequestBody
                    VendaRequest request);
}
