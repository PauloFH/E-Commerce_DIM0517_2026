package br.ufrn.imd.ecommerce.produto.adaptador.postgres;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import br.ufrn.imd.ecommerce.produto.aplicacao.porta.ProdutoRepository;
import br.ufrn.imd.ecommerce.produto.dominio.modelo.Produto;
import java.math.BigDecimal;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("postgres")
class ProdutoPostgresProfileTests {
    @DynamicPropertySource
    static void banco(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", BancoDeTeste::url);
        registry.add("spring.datasource.username", BancoDeTeste::usuario);
        registry.add("spring.datasource.password", BancoDeTeste::senha);
    }

    @Autowired private ProdutoRepository repository;
    @Autowired private Flyway flyway;
    @Autowired private MockMvc mvc;

    @Test
    void profilePostgresMigraOBancoEUsaOAdaptadorPostgres() {
        assertThat(repository).isInstanceOf(ProdutoRepositoryPostgres.class);
        assertThat(flyway.info().current().getVersion().getVersion()).isEqualTo("7");
        assertThat(repository.inserir(new Produto(900_001, new BigDecimal("59.90"), 0))).isTrue();
        assertThat(repository.buscar(900_001).orElseThrow().getPreco())
                .isEqualByComparingTo("59.90");
    }

    @Test
    void saidaAcimaDoSaldoRetorna409ESemAlterarNoPostgres() throws Exception {
        int codigo = 900_002;
        assertThat(repository.inserir(new Produto(codigo, BigDecimal.ONE, 5))).isTrue();

        mvc.perform(
                        put("/loja/produto/{codigo}/saida", codigo)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"quantidade\":10}"))
                .andExpect(status().isConflict())
                .andExpect(
                        content()
                                .json(
                                        "{\"erro\":\"Estoque insuficiente para o produto "
                                                + codigo
                                                + "\"}",
                                        true));
        assertThat(repository.buscar(codigo).orElseThrow().getEstoque()).isEqualTo(5);
    }

    @Test
    void cadastroPersistePrecoZeroNoPostgres() throws Exception {
        int codigo = 900_003;
        mvc.perform(
                        post("/loja/produto")
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"codigo\":" + codigo + ",\"preco\":0}"))
                .andExpect(status().isCreated());
        assertThat(repository.buscar(codigo).orElseThrow().getPreco()).isEqualByComparingTo("0");
    }

    @Test
    void tabelaRecusaPrecoNegativo() {
        var produto = new Produto(900_004, new BigDecimal("-0.01"), 0);
        assertThatThrownBy(() -> repository.inserir(produto))
                .isInstanceOf(DataIntegrityViolationException.class)
                .hasMessageContaining("produto_preco_check");
    }
}
