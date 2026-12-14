package br.ufrn.imd.ecommerce.produto.adaptador.api.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.ufrn.imd.ecommerce.produto.aplicacao.porta.ProdutoRepository;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest
@AutoConfigureMockMvc
class ProdutoApiTests {
    private static final AtomicInteger CODIGOS = new AtomicInteger(1000);
    @Autowired private MockMvc mvc;
    @Autowired private ProdutoRepository repository;

    @Test
    void cadastraConsultaERepoeComContratoHttp() throws Exception {
        int codigo = CODIGOS.incrementAndGet();
        cadastrar(codigo, 15);
        mvc.perform(get("/loja/produto/{codigo}/estoque", codigo))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.codigo").value(codigo))
                .andExpect(jsonPath("$.preco").doesNotExist())
                .andExpect(jsonPath("$.*", hasSize(4)))
                .andExpect(jsonPath("$.estoque").value(15))
                .andExpect(jsonPath("$.tipo").value("NORMAL"))
                .andExpect(jsonPath("$.pontuacao").value(nullValue()));
        mvc.perform(
                        put("/loja/produto/{codigo}/entrada", codigo)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"quantidade\":10}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo").value(codigo))
                .andExpect(jsonPath("$.estoque").value(25))
                .andExpect(jsonPath("$.*", hasSize(2)));
        mvc.perform(get("/loja/produto/{codigo}/estoque", codigo))
                .andExpect(jsonPath("$.estoque").value(25));
    }

    @ParameterizedTest
    @ValueSource(strings = {"null", "0", "20"})
    void cadastraComEstoqueInicial(String estoque) throws Exception {
        int codigo = CODIGOS.incrementAndGet();
        int saldo = estoque.equals("null") ? 0 : Integer.parseInt(estoque);

        mvc.perform(
                        post("/loja/produto")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"codigo\":%d,\"preco\":59.90,\"estoque\":%s}"
                                                .formatted(codigo, estoque)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estoque").value(saldo));
        mvc.perform(get("/loja/produto/{codigo}/estoque", codigo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estoque").value(saldo));
    }

    @Test
    void recusaEstoqueInicialNegativo() throws Exception {
        int codigo = CODIGOS.incrementAndGet();

        mvc.perform(
                        post("/loja/produto")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"codigo\":%d,\"preco\":59.90,\"estoque\":-1}"
                                                .formatted(codigo)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[0].campo").value("estoque"))
                .andExpect(
                        jsonPath("$.erros[0].chave").value("produto.estoque.inicial.nao.negativo"));
        mvc.perform(get("/loja/produto/{codigo}/estoque", codigo)).andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {"2.5", "\"20\"", "true", "2147483648"})
    void recusaEstoqueInicialForaDoTipoInteiro(String estoque) throws Exception {
        int codigo = CODIGOS.incrementAndGet();

        mvc.perform(
                        post("/loja/produto")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"codigo\":%d,\"preco\":59.90,\"estoque\":%s}"
                                                .formatted(codigo, estoque)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigoErro").value("requisicao.json.invalido"));
        assertThat(repository.buscar(codigo)).isEmpty();
    }

    @Test
    void consultaEAplicaReajusteApenasComTaxaValida() throws Exception {
        mvc.perform(get("/loja/produto/reajuste"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
        mvc.perform(
                        put("/loja/produto/reajuste")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"taxa\":10.5}"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));

        int codigo = CODIGOS.incrementAndGet();
        mvc.perform(
                        post("/loja/produto")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"codigo\":%d,\"preco\":200.00,\"tipo\":\"IMPORTADO\"}"
                                                .formatted(codigo)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipo").value("IMPORTADO"))
                .andExpect(jsonPath("$.estoque").value(0))
                .andExpect(jsonPath("$.pontuacao").value(nullValue()));
        mvc.perform(get("/loja/produto/{codigo}/estoque", codigo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("IMPORTADO"))
                .andExpect(jsonPath("$.pontuacao").value(nullValue()));

        mvc.perform(get("/loja/produto/reajuste").param("taxa", "10.5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codigo").value(codigo))
                .andExpect(jsonPath("$[0].precoAnterior").value(200.00))
                .andExpect(jsonPath("$[0].preco").value(221.00));

        for (String invalido :
                new String[] {
                    "{}",
                    "{\"taxa\":null}",
                    "{\"taxa\":0}",
                    "{\"taxa\":-10}",
                    "{\"taxa\":\"10.5\"}",
                    "{\"taxa\":true}"
                }) {
            mvc.perform(
                            put("/loja/produto/reajuste")
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content(invalido))
                    .andExpect(status().isBadRequest())
                    .andExpect(
                            content()
                                    .contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        }
        mvc.perform(get("/loja/produto/reajuste").param("taxa", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[0].campo").value("taxa"));
        mvc.perform(
                        put("/loja/produto/reajuste")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"taxa\":10000000000}"))
                .andExpect(status().isBadRequest())
                .andExpect(
                        jsonPath("$.codigoErro").value("produto.reajuste.preco.limite.excedido"));
        mvc.perform(get("/loja/produto/reajuste"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].precoAnterior").value(200.00))
                .andExpect(jsonPath("$[0].preco").value(200.00));

        mvc.perform(
                        put("/loja/produto/reajuste")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"taxa\":10.5}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].codigo").value(codigo))
                .andExpect(jsonPath("$[0].precoAnterior").value(200.00))
                .andExpect(jsonPath("$[0].preco").value(221.00));
        mvc.perform(get("/loja/produto/reajuste"))
                .andExpect(jsonPath("$[0].precoAnterior").value(221.00))
                .andExpect(jsonPath("$[0].preco").value(221.00));
    }

    @Test
    void cadastraDestaqueComDezPontos() throws Exception {
        int codigo = CODIGOS.incrementAndGet();
        mvc.perform(
                        post("/loja/produto")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"codigo\":"
                                                + codigo
                                                + ",\"preco\":59.90,\"tipo\":\"DESTAQUE\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipo").value("DESTAQUE"))
                .andExpect(jsonPath("$.pontuacao").value(10));
    }

    @Test
    void consultaDeDestaqueTrazTipoEPontuacao() throws Exception {
        int codigo = CODIGOS.incrementAndGet();
        mvc.perform(
                        post("/loja/produto")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"codigo\":"
                                                + codigo
                                                + ",\"preco\":59.90,\"tipo\":\"DESTAQUE\"}"))
                .andExpect(status().isCreated());
        mvc.perform(get("/loja/produto/{codigo}/estoque", codigo))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("DESTAQUE"))
                .andExpect(jsonPath("$.pontuacao").value(10))
                .andExpect(jsonPath("$.*", hasSize(4)));
    }

    @ParameterizedTest
    @ValueSource(strings = {"\"XYZ\"", "\"destaque\"", "1", "\"1\"", "\"0\"", "true", "\"\""})
    void tipoDesconhecidoRetorna400(String valor) throws Exception {
        mvc.perform(
                        post("/loja/produto")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"codigo\":"
                                                + CODIGOS.incrementAndGet()
                                                + ",\"preco\":59.90,\"tipo\":"
                                                + valor
                                                + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.codigoErro").value("requisicao.json.invalido"));
    }

    @Test
    void duplicacaoPreservaProdutoERetorna409() throws Exception {
        int codigo = CODIGOS.incrementAndGet();
        cadastrar(codigo, 5);
        mvc.perform(
                        post("/loja/produto")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"codigo\":" + codigo + ",\"preco\":99}"))
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.detail").value("O produto " + codigo + " já existe."))
                .andExpect(jsonPath("$.argumentos[0]").value(codigo));
        mvc.perform(get("/loja/produto/{codigo}/estoque", codigo))
                .andExpect(jsonPath("$.estoque").value(5));
    }

    @Test
    void produtoAusenteRetorna404() throws Exception {
        int codigo = CODIGOS.incrementAndGet();
        mvc.perform(get("/loja/produto/{codigo}/estoque", codigo))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("about:blank"))
                .andExpect(jsonPath("$.title").value("Não encontrado"))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Produto " + codigo + " não encontrado."))
                .andExpect(jsonPath("$.instance").value("/loja/produto/" + codigo + "/estoque"));
        mvc.perform(
                        put("/loja/produto/{codigo}/entrada", codigo)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"quantidade\":1}"))
                .andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {"2.5", "\"10\"", "\"abc\"", "true", "2147483648", "\"\""})
    void rejeitaCoercaoDeInteiros(String valor) throws Exception {
        mvc.perform(
                        post("/loja/produto")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"codigo\":" + valor + ",\"preco\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("O corpo da requisição é inválido."));
        mvc.perform(
                        put("/loja/produto/1/entrada")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"quantidade\":" + valor + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("O corpo da requisição é inválido."))
                .andExpect(jsonPath("$.codigoErro").value("requisicao.json.invalido"));
        saida(1, "{\"quantidade\":" + valor + "}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("O corpo da requisição é inválido."))
                .andExpect(jsonPath("$.codigoErro").value("requisicao.json.invalido"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"\"59.90\"", "\"abc\"", "true", "\"\""})
    void rejeitaCoercaoDoPreco(String valor) throws Exception {
        mvc.perform(
                        post("/loja/produto")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        "{\"codigo\":"
                                                + CODIGOS.incrementAndGet()
                                                + ",\"preco\":"
                                                + valor
                                                + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("O corpo da requisição é inválido."));
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "null", "{", "[]"})
    void rejeitaCorpoAusenteNuloOuMalformado(String corpo) throws Exception {
        mvc.perform(post("/loja/produto").contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.type").value("about:blank"))
                .andExpect(jsonPath("$.title").value("Requisição inválida"))
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.instance").value("/loja/produto"));
        mvc.perform(
                        put("/loja/produto/1/entrada")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(corpo))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        saida(1, corpo)
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
    }

    @ParameterizedTest
    @ValueSource(
            strings = {
                "{}",
                "{\"codigo\":null,\"preco\":null}",
                "{\"codigo\":0,\"preco\":1}",
                "{\"codigo\":-1,\"preco\":1}"
            })
    void validaCadastroNoServico(String corpo) throws Exception {
        mvc.perform(post("/loja/produto").contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.detail").value("Os dados da requisição são inválidos."))
                .andExpect(jsonPath("$.erros[0].campo").isString())
                .andExpect(jsonPath("$.erros[0].mensagem").isString())
                .andExpect(jsonPath("$.erros[0].valor").doesNotExist());
    }

    @Test
    void precoZeroCadastraProdutoComEstoqueZero() throws Exception {
        int codigo = CODIGOS.incrementAndGet();
        mvc.perform(
                        post("/loja/produto")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"codigo\":" + codigo + ",\"preco\":0}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.codigo").value(codigo))
                .andExpect(jsonPath("$.preco").value(0))
                .andExpect(jsonPath("$.estoque").value(0));

        var salvo = repository.buscar(codigo).orElseThrow();
        assertThat(salvo.getPreco()).isZero();
        assertThat(salvo.getEstoque()).isZero();
    }

    @Test
    void precoNegativoRetorna400SemCadastrar() throws Exception {
        int codigo = CODIGOS.incrementAndGet();
        mvc.perform(
                        post("/loja/produto")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"codigo\":" + codigo + ",\"preco\":-1}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[0].campo").value("preco"))
                .andExpect(jsonPath("$.erros[0].chave").value("produto.preco.nao.negativo"))
                .andExpect(
                        jsonPath("$.erros[0].mensagem")
                                .value("O preço do produto não pode ser negativo."));
        mvc.perform(get("/loja/produto/{codigo}/estoque", codigo)).andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"quantidade\":null}"})
    void validaReposicaoNoServico(String corpo) throws Exception {
        mvc.perform(
                        put("/loja/produto/1/entrada")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(corpo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Os dados da requisição são inválidos."))
                .andExpect(jsonPath("$.codigoErro").value("requisicao.dados.invalidos"));
        saida(1, corpo)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Os dados da requisição são inválidos."))
                .andExpect(jsonPath("$.codigoErro").value("requisicao.dados.invalidos"));
    }

    @Test
    void parametroInvalidoEValidacaoDeCodigoRetornam400() throws Exception {
        mvc.perform(get("/loja/produto/abc/estoque"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("O parâmetro da requisição é inválido."));
        mvc.perform(get("/loja/produto/0/estoque"))
                .andExpect(status().isBadRequest())
                .andExpect(
                        jsonPath("$.erros[0].mensagem")
                                .value("O código do produto deve ser positivo."));
        mvc.perform(
                        put("/loja/produto/-1/entrada")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"quantidade\":1}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void estouroRetorna400SemAlteracao() throws Exception {
        int codigo = CODIGOS.incrementAndGet();
        cadastrar(codigo, Integer.MAX_VALUE);
        mvc.perform(
                        put("/loja/produto/{codigo}/entrada", codigo)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"quantidade\":1}"))
                .andExpect(status().isBadRequest())
                .andExpect(
                        jsonPath("$.detail")
                                .value(
                                        "O estoque do produto "
                                                + codigo
                                                + " excede o limite permitido."));
        mvc.perform(get("/loja/produto/{codigo}/estoque", codigo))
                .andExpect(jsonPath("$.estoque").value(Integer.MAX_VALUE));
    }

    @Test
    void traduzErrosConformeIdiomaEUsaPortuguesComoPadrao() throws Exception {
        mvc.perform(get("/loja/produto/1234567/estoque").header("Accept-Language", "en"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.title").value("Not Found"))
                .andExpect(jsonPath("$.detail").value("Product 1234567 not found."))
                .andExpect(jsonPath("$.argumentos[0]").value(1234567));
        mvc.perform(get("/loja/produto/1234567/estoque").header("Accept-Language", "fr"))
                .andExpect(jsonPath("$.title").value("Não encontrado"))
                .andExpect(jsonPath("$.detail").value("Produto 1234567 não encontrado."));
        mvc.perform(
                        get("/loja/produto/1234567/estoque")
                                .header("Accept-Language", "fr, en;q=0.9, pt-BR;q=0.5"))
                .andExpect(jsonPath("$.detail").value("Product 1234567 not found."));
        mvc.perform(get("/loja/produto/0/estoque").header("Accept-Language", "en-US"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Bad Request"))
                .andExpect(jsonPath("$.detail").value("The request data is invalid."))
                .andExpect(jsonPath("$.erros[0].campo").value("codigo"))
                .andExpect(
                        jsonPath("$.erros[0].mensagem").value("The product code must be positive."))
                .andExpect(jsonPath("$.erros[0].chave").value("produto.codigo.positivo"))
                .andExpect(jsonPath("$.erros[0].valor").doesNotExist())
                .andExpect(jsonPath("$.codigoErro").value("requisicao.dados.invalidos"));
        mvc.perform(
                        post("/loja/produto")
                                .header("Accept-Language", "en")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{"))
                .andExpect(jsonPath("$.detail").value("The request body is invalid."));
        mvc.perform(get("/loja/produto/abc/estoque").header("Accept-Language", "en"))
                .andExpect(jsonPath("$.detail").value("The request parameter is invalid."))
                .andExpect(jsonPath("$.codigoErro").value("requisicao.parametro.invalido"));
    }

    @Test
    void saidaSubtraiDoEstoqueComContratoHttp() throws Exception {
        int codigo = CODIGOS.incrementAndGet();
        cadastrar(codigo, 15);
        saida(codigo, "{\"quantidade\":10}")
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.codigo").value(codigo))
                .andExpect(jsonPath("$.estoque").value(5))
                .andExpect(jsonPath("$.*", hasSize(2)));
        mvc.perform(get("/loja/produto/{codigo}/estoque", codigo))
                .andExpect(jsonPath("$.estoque").value(5));
    }

    @Test
    void saidaQueZeraOEstoqueRetorna200() throws Exception {
        int codigo = CODIGOS.incrementAndGet();
        cadastrar(codigo, 15);
        saida(codigo, "{\"quantidade\":15}")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.codigo").value(codigo))
                .andExpect(jsonPath("$.estoque").value(0));
        mvc.perform(get("/loja/produto/{codigo}/estoque", codigo))
                .andExpect(jsonPath("$.estoque").value(0));
    }

    @Test
    void saidaMaiorQueOEstoqueRetorna409ComCorpoExatoSemAlterar() throws Exception {
        int codigo = CODIGOS.incrementAndGet();
        cadastrar(codigo, 5);
        var esperado = "{\"erro\":\"Estoque insuficiente para o produto " + codigo + "\"}";
        saida(codigo, "{\"quantidade\":10}")
                .andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(content().json(esperado, true));
        saida(codigo, "{\"quantidade\":10}", "en")
                .andExpect(status().isConflict())
                .andExpect(content().json(esperado, true));
        mvc.perform(get("/loja/produto/{codigo}/estoque", codigo))
                .andExpect(jsonPath("$.estoque").value(5));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void entradaESaidaComQuantidadeInvalidaRetornam400SemAlterar(int quantidade) throws Exception {
        int codigo = CODIGOS.incrementAndGet();
        cadastrar(codigo, 5);
        String corpo = "{\"quantidade\":" + quantidade + "}";

        mvc.perform(
                        put("/loja/produto/{codigo}/entrada", codigo)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(corpo))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[0].campo").value("quantidade"))
                .andExpect(jsonPath("$.erros[0].chave").value("produto.quantidade.positiva"));
        mvc.perform(get("/loja/produto/{codigo}/estoque", codigo))
                .andExpect(jsonPath("$.estoque").value(5));

        saida(codigo, corpo)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erros[0].campo").value("quantidade"))
                .andExpect(jsonPath("$.erros[0].chave").value("produto.quantidade.positiva"));
        mvc.perform(get("/loja/produto/{codigo}/estoque", codigo))
                .andExpect(jsonPath("$.estoque").value(5));
    }

    @Test
    void saidaDeProdutoAusenteRetorna404() throws Exception {
        int codigoAusente = CODIGOS.incrementAndGet();
        saida(codigoAusente, "{\"quantidade\":1}")
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(
                        jsonPath("$.detail").value("Produto " + codigoAusente + " não encontrado."))
                .andExpect(jsonPath("$.codigoErro").value("produto.nao.encontrado"));
    }

    @Test
    void saidaComCodigoInvalidoRetorna400() throws Exception {
        saida(0, "{\"quantidade\":1}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Os dados da requisição são inválidos."))
                .andExpect(jsonPath("$.erros[0].chave").value("produto.codigo.positivo"))
                .andExpect(jsonPath("$.codigoErro").value("requisicao.dados.invalidos"));
    }

    private ResultActions saida(int codigo, String corpo) throws Exception {
        return saida(codigo, corpo, "pt-BR");
    }

    private ResultActions saida(int codigo, String corpo, String idioma) throws Exception {
        return mvc.perform(
                put("/loja/produto/{codigo}/saida", codigo)
                        .header("Accept-Language", idioma)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpo));
    }

    private void cadastrar(int codigo, int estoque) throws Exception {
        mvc.perform(
                        post("/loja/produto")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"codigo\":" + codigo + ",\"preco\":59.90}"))
                .andExpect(status().isCreated())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.codigo").value(codigo))
                .andExpect(jsonPath("$.preco").value(59.90))
                .andExpect(jsonPath("$.estoque").value(0))
                .andExpect(jsonPath("$.tipo").value("NORMAL"))
                .andExpect(jsonPath("$.pontuacao").value(nullValue()))
                .andExpect(jsonPath("$.*", hasSize(5)));

        if (estoque > 0) {
            mvc.perform(
                            put("/loja/produto/{codigo}/entrada", codigo)
                                    .contentType(MediaType.APPLICATION_JSON)
                                    .content("{\"quantidade\":" + estoque + "}"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.codigo").value(codigo))
                    .andExpect(jsonPath("$.estoque").value(estoque));
        }
    }
}
