package br.ufrn.imd.ecommerce.produto.adaptador.api;

import br.ufrn.imd.ecommerce.compartilhado.api.Problema;
import br.ufrn.imd.ecommerce.produto.adaptador.api.dto.requisicao.CadastrarProdutoRequest;
import br.ufrn.imd.ecommerce.produto.adaptador.api.dto.requisicao.MovimentoEstoqueRequest;
import br.ufrn.imd.ecommerce.produto.adaptador.api.dto.requisicao.ReajustarPrecoRequest;
import br.ufrn.imd.ecommerce.produto.adaptador.api.dto.resposta.EstoqueDto;
import br.ufrn.imd.ecommerce.produto.adaptador.api.dto.resposta.EstoqueMovimentadoDto;
import br.ufrn.imd.ecommerce.produto.adaptador.api.dto.resposta.ProdutoDto;
import br.ufrn.imd.ecommerce.produto.adaptador.api.dto.resposta.ProdutoReajustadoDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.enums.ParameterIn;
import io.swagger.v3.oas.annotations.media.ArraySchema;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

/** Contrato HTTP e documentação OpenAPI, separados da implementação do controller. */
@Tag(name = "Produtos", description = "Cadastro, consulta e reposição de estoque")
@RequestMapping("/loja/produto")
public interface ProdutoApi {
    /**
     * Cadastra com estoque inicial opcional, sem sobrescrever códigos existentes.
     *
     * @param request código positivo e preço não negativo em reais, ambos obrigatórios, além de
     *     tipo e estoque inicial opcionais
     * @return 201 com código, preço, estoque gravado, tipo e pontuação do produto criado; 400 se
     *     inválido ou 409 se duplicado
     */
    @Operation(
            summary = "Cadastrar produto",
            description =
                    "Código inteiro positivo e preço não negativo em reais, ambos obrigatórios. O tipo é opcional: NORMAL (padrão, sem pontuação), DESTAQUE (começa com 10 pontos e ganha 1 a cada 10 unidades vendidas) ou IMPORTADO (sem pontuação). O estoque inicial aceita um inteiro não negativo. O campo ausente ou nulo equivale a zero.")
    @Parameter(
            name = "Accept-Language",
            in = ParameterIn.HEADER,
            description = "Idioma das mensagens de erro: pt-BR ou en; padrão pt-BR.",
            schema = @Schema(type = "string"),
            example = "en")
    @ApiResponse(
            responseCode = "201",
            description = "Produto criado com o estoque inicial",
            content =
                    @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = ProdutoDto.class),
                            examples =
                                    @ExampleObject(
                                            value =
                                                    "{\"codigo\":123,\"preco\":59.90,\"estoque\":20,\"tipo\":\"DESTAQUE\",\"pontuacao\":10}")))
    @ApiResponse(
            responseCode = "400",
            description = "Entrada inválida",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = Problema.class)))
    @ApiResponse(
            responseCode = "409",
            description = "Código já cadastrado",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = Problema.class)))
    @PostMapping(consumes = "application/json", produces = "application/json")
    ResponseEntity<ProdutoDto> cadastrar(
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                            required = true,
                            content =
                                    @Content(
                                            mediaType = "application/json",
                                            schema =
                                                    @Schema(
                                                            implementation =
                                                                    CadastrarProdutoRequest.class,
                                                            requiredProperties = {
                                                                "codigo", "preco"
                                                            }),
                                            examples =
                                                    @ExampleObject(
                                                            value =
                                                                    "{\"codigo\":123,\"preco\":59.90,\"tipo\":\"DESTAQUE\",\"estoque\":20}")))
                    @RequestBody
                    CadastrarProdutoRequest request);

    /**
     * Consulta os preços ou simula o reajuste sem gravar.
     *
     * @param taxa taxa percentual positiva opcional
     * @return 200 com os importados em ordem de código, ou 400 se a taxa for inválida
     */
    @Operation(
            summary = "Consultar reajuste de importados",
            description =
                    "Sem taxa, devolve os preços vigentes em ambos os campos de preço. Com taxa, calcula a prévia sem gravar. Sem importados, retorna uma lista vazia.")
    @Parameter(
            name = "Accept-Language",
            in = ParameterIn.HEADER,
            description = "Idioma das mensagens de erro: pt-BR ou en; padrão pt-BR.",
            schema = @Schema(type = "string"),
            example = "en")
    @ApiResponse(
            responseCode = "200",
            description = "Preços em ordem de código",
            content =
                    @Content(
                            mediaType = "application/json",
                            array =
                                    @ArraySchema(
                                            schema =
                                                    @Schema(
                                                            implementation =
                                                                    ProdutoReajustadoDto.class))))
    @ApiResponse(
            responseCode = "400",
            description = "Taxa inválida ou preço fora do limite",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = Problema.class)))
    @GetMapping(value = "/reajuste", produces = "application/json")
    ResponseEntity<List<ProdutoReajustadoDto>> consultarReajuste(
            @Parameter(description = "Taxa percentual positiva para a prévia", example = "10.5")
                    @RequestParam(name = "taxa", required = false)
                    BigDecimal taxa);

    /**
     * Aplica a taxa a todos os importados em uma operação atômica.
     *
     * @param request taxa percentual obrigatória e positiva
     * @return 200 com os preços em ordem de código, ou 400 se o reajuste for inválido
     */
    @Operation(
            summary = "Reajustar preços de importados",
            description =
                    "Aplica preço × (1 + taxa/100) com duas casas e arredondamento HALF_UP. Sem importados, retorna uma lista vazia. Operação não idempotente: cada chamada bem-sucedida reaplica a taxa.")
    @Parameter(
            name = "Accept-Language",
            in = ParameterIn.HEADER,
            description = "Idioma das mensagens de erro: pt-BR ou en; padrão pt-BR.",
            schema = @Schema(type = "string"),
            example = "en")
    @ApiResponse(
            responseCode = "200",
            description = "Preços anteriores e gravados, em ordem de código",
            content =
                    @Content(
                            mediaType = "application/json",
                            array =
                                    @ArraySchema(
                                            schema =
                                                    @Schema(
                                                            implementation =
                                                                    ProdutoReajustadoDto.class)),
                            examples =
                                    @ExampleObject(
                                            value =
                                                    "[{\"codigo\":321,\"precoAnterior\":200.00,\"preco\":221.00}]")))
    @ApiResponse(
            responseCode = "400",
            description = "Taxa inválida ou preço fora do limite. Nenhum preço é alterado.",
            content =
                    @Content(
                            mediaType = "application/problem+json",
                            schema = @Schema(implementation = Problema.class)))
    @PutMapping(value = "/reajuste", consumes = "application/json", produces = "application/json")
    ResponseEntity<List<ProdutoReajustadoDto>> reajustar(
            @RequestBody ReajustarPrecoRequest request);

    /**
     * Consulta o estoque pelo identificador, sem expor o preço.
     *
     * @param codigo identificador inteiro positivo
     * @return 200 com código, estoque, tipo e pontuação; 400 se inválido ou 404 se ausente
     */
    @Operation(
            summary = "Consultar estoque",
            description =
                    "Retorna código, estoque em unidades inteiras, tipo e pontuação (nula para NORMAL e IMPORTADO), sem preço.")
    @Parameter(
            name = "Accept-Language",
            in = ParameterIn.HEADER,
            description = "Idioma das mensagens de erro: pt-BR ou en; padrão pt-BR.",
            schema = @Schema(type = "string"),
            example = "en")
    @ApiResponse(
            responseCode = "200",
            description = "Estoque encontrado",
            content =
                    @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = EstoqueDto.class),
                            examples =
                                    @ExampleObject(
                                            value =
                                                    "{\"codigo\":123,\"estoque\":15,\"tipo\":\"DESTAQUE\",\"pontuacao\":10}")))
    @ApiResponse(
            responseCode = "400",
            description = "Código inválido",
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
                            schema = @Schema(implementation = Problema.class)))
    @GetMapping(value = "/{codigo}/estoque", produces = "application/json")
    ResponseEntity<EstoqueDto> consultar(
            @Parameter(
                            description = "Identificador inteiro positivo",
                            example = "1",
                            schema = @Schema(type = "integer", format = "int32", minimum = "1"))
                    @PathVariable("codigo")
                    Integer codigo);

    /**
     * Acrescenta unidades ao estoque; repetir a requisição acrescenta novamente.
     *
     * @param codigo identificador inteiro positivo
     * @param request quantidade inteira positiva obrigatória
     * @return 200 com código e novo estoque; 400 se inválido ou exceder o limite inteiro; 404 se
     *     ausente
     */
    @Operation(
            summary = "Repor estoque",
            description =
                    "Quantidade inteira positiva obrigatória. Operação não idempotente: cada chamada soma novamente. Estoque limitado a 2147483647 unidades.")
    @Parameter(
            name = "Accept-Language",
            in = ParameterIn.HEADER,
            description = "Idioma das mensagens de erro: pt-BR ou en; padrão pt-BR.",
            schema = @Schema(type = "string"),
            example = "en")
    @ApiResponse(
            responseCode = "200",
            description = "Estoque atualizado",
            content =
                    @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = EstoqueMovimentadoDto.class),
                            examples = @ExampleObject(value = "{\"codigo\":123,\"estoque\":25}")))
    @ApiResponse(
            responseCode = "400",
            description = "Entrada inválida ou limite de estoque excedido",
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
                            schema = @Schema(implementation = Problema.class)))
    @PutMapping(
            value = "/{codigo}/entrada",
            consumes = "application/json",
            produces = "application/json")
    ResponseEntity<EstoqueMovimentadoDto> entrada(
            @Parameter(
                            description = "Identificador inteiro positivo",
                            example = "1",
                            schema = @Schema(type = "integer", format = "int32", minimum = "1"))
                    @PathVariable("codigo")
                    Integer codigo,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                            required = true,
                            content =
                                    @Content(
                                            mediaType = "application/json",
                                            schema =
                                                    @Schema(
                                                            implementation =
                                                                    MovimentoEstoqueRequest.class,
                                                            requiredProperties = {"quantidade"}),
                                            examples =
                                                    @ExampleObject(value = "{\"quantidade\":10}")))
                    @RequestBody
                    MovimentoEstoqueRequest request);

    /**
     * Retira unidades do estoque; repetir a requisição retira novamente.
     *
     * @param codigo identificador inteiro positivo
     * @param request quantidade inteira positiva obrigatória
     * @return 200 com código e novo estoque; 400 se inválido; 404 se ausente; 409 se a quantidade
     *     passar do estoque
     */
    @Operation(
            summary = "Retirar estoque",
            description =
                    "Quantidade inteira positiva obrigatória. Operação não idempotente: cada chamada subtrai novamente. A saída nunca deixa o estoque negativo: retirar exatamente o estoque zera, e retirar mais responde 409 sem alterar nada.")
    @Parameter(
            name = "Accept-Language",
            in = ParameterIn.HEADER,
            description = "Idioma das mensagens de erro: pt-BR ou en; padrão pt-BR.",
            schema = @Schema(type = "string"),
            example = "en")
    @ApiResponse(
            responseCode = "200",
            description = "Estoque atualizado",
            content =
                    @Content(
                            mediaType = "application/json",
                            schema = @Schema(implementation = EstoqueMovimentadoDto.class),
                            examples = @ExampleObject(value = "{\"codigo\":123,\"estoque\":5}")))
    @ApiResponse(
            responseCode = "400",
            description = "Saída inválida",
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
                            schema = @Schema(implementation = Problema.class)))
    @ApiResponse(
            responseCode = "409",
            description = "Estoque insuficiente; nada foi alterado. A frase é sempre em português.",
            content =
                    @Content(
                            mediaType = "application/json",
                            schema = @Schema(type = "object"),
                            examples =
                                    @ExampleObject(
                                            value =
                                                    "{\"erro\":\"Estoque insuficiente para o produto 123\"}")))
    @PutMapping(
            value = "/{codigo}/saida",
            consumes = "application/json",
            produces = "application/json")
    ResponseEntity<EstoqueMovimentadoDto> saida(
            @Parameter(
                            description = "Identificador inteiro positivo",
                            example = "1",
                            schema = @Schema(type = "integer", format = "int32", minimum = "1"))
                    @PathVariable("codigo")
                    Integer codigo,
            @io.swagger.v3.oas.annotations.parameters.RequestBody(
                            required = true,
                            content =
                                    @Content(
                                            mediaType = "application/json",
                                            schema =
                                                    @Schema(
                                                            implementation =
                                                                    MovimentoEstoqueRequest.class,
                                                            requiredProperties = {"quantidade"}),
                                            examples =
                                                    @ExampleObject(value = "{\"quantidade\":10}")))
                    @RequestBody
                    MovimentoEstoqueRequest request);
}
