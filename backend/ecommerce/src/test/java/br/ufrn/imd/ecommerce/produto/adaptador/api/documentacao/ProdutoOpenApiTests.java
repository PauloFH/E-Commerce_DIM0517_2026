package br.ufrn.imd.ecommerce.produto.adaptador.api.documentacao;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ProdutoOpenApiTests {
    @Autowired private MockMvc mvc;

    @Test
    void documentaEstoqueInicialOpcional() throws Exception {
        String schema = "$.components.schemas.CadastrarProdutoRequest";
        String estoque = schema + ".properties.estoque";

        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(
                        jsonPath(
                                        "$.paths['/loja/produto'].post.requestBody.content['application/json'].schema.required")
                                .value(containsInAnyOrder("codigo", "preco")))
                .andExpect(jsonPath(estoque + ".type").value(containsInAnyOrder("integer", "null")))
                .andExpect(jsonPath(estoque + ".minimum").value(0))
                .andExpect(jsonPath(estoque + ".default").value(0))
                .andExpect(
                        jsonPath(
                                        "$.paths['/loja/produto'].post.responses['201'].content['application/json'].example.estoque")
                                .value(20));
    }

    @Test
    void interfacePublicaComSchemasERespostasDeProduto() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths.*.*", hasSize(7)))
                .andExpect(
                        jsonPath("$.paths['/loja/produto'].post.summary")
                                .value("Cadastrar produto"))
                .andExpect(
                        jsonPath(
                                        "$.paths['/loja/produto'].post.responses['201'].content['application/json'].schema['$ref']")
                                .value("#/components/schemas/ProdutoDto"))
                .andExpect(
                        jsonPath(
                                        "$.paths['/loja/produto'].post.responses['400'].content['application/problem+json']")
                                .exists())
                .andExpect(
                        jsonPath(
                                        "$.paths['/loja/produto'].post.responses['409'].content['application/problem+json'].schema['$ref']")
                                .value("#/components/schemas/Problema"))
                .andExpect(
                        jsonPath("$.components.schemas.Problema.properties.argumentos.type")
                                .value("array"))
                .andExpect(
                        jsonPath("$.components.schemas.Problema.properties.erros.items['$ref']")
                                .value("#/components/schemas/ErroCampo"))
                .andExpect(
                        jsonPath("$.components.schemas.Problema.properties.codigoErro.type")
                                .value("string"))
                .andExpect(jsonPath("$.components.schemas.ErroCampo.properties.*", hasSize(3)))
                .andExpect(jsonPath("$.components.schemas.ErroCampo.properties.campo").exists())
                .andExpect(jsonPath("$.components.schemas.ErroCampo.properties.chave").exists())
                .andExpect(jsonPath("$.components.schemas.ErroCampo.properties.mensagem").exists())
                .andExpect(
                        jsonPath(
                                        "$.paths['/loja/produto/{codigo}/estoque'].get.responses['200'].content['application/json']")
                                .exists())
                .andExpect(
                        jsonPath("$.paths['/loja/produto/{codigo}/estoque'].get.responses['404']")
                                .exists())
                .andExpect(
                        jsonPath(
                                "$.paths['/loja/produto/{codigo}/entrada'].put.description",
                                containsString("não idempotente")))
                .andExpect(
                        jsonPath("$.paths['/loja/produto/{codigo}/entrada'].put.responses['400']")
                                .exists())
                .andExpect(
                        jsonPath("$.paths['/loja/produto/{codigo}/entrada'].put.responses['404']")
                                .exists())
                .andExpect(
                        jsonPath(
                                "$.paths['/loja/produto/{codigo}/saida'].put.description",
                                containsString("não idempotente")))
                .andExpect(
                        jsonPath(
                                        "$.paths['/loja/produto/{codigo}/saida'].put.responses['200'].content['application/json'].schema['$ref']")
                                .value("#/components/schemas/EstoqueMovimentadoDto"))
                .andExpect(
                        jsonPath(
                                        "$.paths['/loja/produto/{codigo}/saida'].put.responses['200'].content['application/json'].example.estoque")
                                .value(5))
                .andExpect(
                        jsonPath(
                                        "$.paths['/loja/produto/{codigo}/saida'].put.responses['400'].description")
                                .value("Saída inválida"))
                .andExpect(
                        jsonPath(
                                        "$.paths['/loja/produto/{codigo}/saida'].put.responses['409'].content['application/json'].example.erro")
                                .value("Estoque insuficiente para o produto 123"))
                .andExpect(
                        jsonPath("$.paths['/loja/produto/{codigo}/saida'].put.responses['404']")
                                .exists())
                .andExpect(
                        jsonPath("$.components.schemas.ProdutoDto.properties.codigo.type")
                                .value("integer"))
                .andExpect(
                        jsonPath("$.components.schemas.ProdutoDto.properties.preco.type")
                                .value("number"))
                .andExpect(
                        jsonPath("$.components.schemas.ProdutoDto.properties.estoque.type")
                                .value("integer"))
                .andExpect(jsonPath("$.components.schemas.EstoqueDto.properties.*", hasSize(4)))
                .andExpect(
                        jsonPath("$.components.schemas.EstoqueDto.properties.pontuacao.type")
                                .value(containsInAnyOrder("integer", "null")))
                .andExpect(
                        jsonPath("$.components.schemas.ProdutoDto.properties.pontuacao.type")
                                .value(containsInAnyOrder("integer", "null")))
                .andExpect(
                        jsonPath(
                                        "$.components.schemas.ItemVendidoResponse.properties.pontuacao.type")
                                .value(containsInAnyOrder("integer", "null")))
                .andExpect(
                        jsonPath(
                                        "$.components.schemas.CadastrarProdutoRequest.properties.tipo.default")
                                .value("NORMAL"))
                .andExpect(
                        jsonPath(
                                "$.components.schemas.EstoqueMovimentadoDto.properties.*",
                                hasSize(2)))
                .andExpect(
                        jsonPath("$.components.schemas.EstoqueDto.properties.codigo.type")
                                .value("integer"))
                .andExpect(
                        jsonPath(
                                        "$.paths['/loja/produto/{codigo}/estoque'].get.responses['200'].content['application/json'].schema['$ref']")
                                .value("#/components/schemas/EstoqueDto"))
                .andExpect(
                        jsonPath(
                                "$.paths['/loja/produto'].post.requestBody.content['application/json'].schema.required",
                                containsInAnyOrder("codigo", "preco")))
                .andExpect(
                        jsonPath(
                                "$.paths['/loja/produto/{codigo}/entrada'].put.requestBody.content['application/json'].schema.required",
                                contains("quantidade")))
                .andExpect(
                        jsonPath(
                                "$.paths['/loja/produto/{codigo}/saida'].put.requestBody.content['application/json'].schema.required",
                                contains("quantidade")));
    }

    @Test
    void documentaConsultaEReajusteDosImportados() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(
                        jsonPath(
                                "$.components.schemas.CadastrarProdutoRequest.properties.tipo.enum",
                                containsInAnyOrder("NORMAL", "DESTAQUE", "IMPORTADO")))
                .andExpect(
                        jsonPath(
                                "$.components.schemas.ReajustarPrecoRequest.required",
                                contains("taxa")))
                .andExpect(
                        jsonPath(
                                        "$.components.schemas.ProdutoReajustadoDto.properties.precoAnterior.type")
                                .value("number"))
                .andExpect(
                        jsonPath("$.components.schemas.ProdutoReajustadoDto.properties.preco.type")
                                .value("number"))
                .andExpect(
                        jsonPath(
                                "$.paths['/loja/produto/reajuste'].get.parameters[?(@.name == 'taxa')].in",
                                contains("query")))
                .andExpect(
                        jsonPath(
                                        "$.paths['/loja/produto/reajuste'].get.responses['200'].content['application/json'].schema.items['$ref']")
                                .value("#/components/schemas/ProdutoReajustadoDto"))
                .andExpect(
                        jsonPath(
                                        "$.paths['/loja/produto/reajuste'].put.responses['200'].content['application/json'].schema.items['$ref']")
                                .value("#/components/schemas/ProdutoReajustadoDto"))
                .andExpect(
                        jsonPath(
                                        "$.paths['/loja/produto/reajuste'].put.responses['400'].content['application/problem+json'].schema['$ref']")
                                .value("#/components/schemas/Problema"));
    }

    @Test
    void documentaIdiomaDasMensagensEmTodasAsOperacoes() throws Exception {
        for (String operacao :
                new String[] {
                    "['/loja/produto'].post",
                    "['/loja/produto/{codigo}/estoque'].get",
                    "['/loja/produto/{codigo}/entrada'].put",
                    "['/loja/produto/{codigo}/saida'].put",
                    "['/loja/produto/reajuste'].get",
                    "['/loja/produto/reajuste'].put",
                    "['/loja/venda'].post"
                }) {
            String parametro = "$.paths" + operacao + ".parameters[?(@.name == 'Accept-Language')]";
            mvc.perform(get("/v3/api-docs"))
                    .andExpect(jsonPath(parametro + ".in", contains("header")))
                    .andExpect(jsonPath(parametro + ".example", contains("en")))
                    .andExpect(jsonPath(parametro + ".schema.type", contains("string")));
        }
    }

    @Test
    void swaggerUiEstaDisponivel() throws Exception {
        mvc.perform(get("/swagger-ui/index.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Swagger UI")));
    }
}
