package br.ufrn.imd.ecommerce.auditoria;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

import br.ufrn.imd.ecommerce.EcommerceApplication;
import br.ufrn.imd.ecommerce.produto.EstoqueEntrou;
import br.ufrn.imd.ecommerce.produto.adaptador.api.ProdutoApi;
import br.ufrn.imd.ecommerce.produto.adaptador.api.dto.requisicao.CadastrarProdutoRequest;
import br.ufrn.imd.ecommerce.produto.adaptador.api.dto.requisicao.MovimentoEstoqueRequest;
import br.ufrn.imd.ecommerce.produto.adaptador.api.dto.resposta.EstoqueMovimentadoDto;
import br.ufrn.imd.ecommerce.produto.dominio.excecao.EstoqueInsuficienteException;
import br.ufrn.imd.ecommerce.produto.dominio.excecao.ProdutoNaoEncontradoException;
import br.ufrn.imd.ecommerce.venda.adaptador.api.VendaApi;
import br.ufrn.imd.ecommerce.venda.adaptador.api.dto.requisicao.ItemVendaRequest;
import br.ufrn.imd.ecommerce.venda.adaptador.api.dto.requisicao.VendaRequest;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.boot.WebApplicationType;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.testcontainers.postgresql.PostgreSQLContainer;

class AuditoriaPostgresTests {
    @Test
    void reprocessaVendaPendenteAoReiniciarSemDesfazerAOperacao() {
        try (var banco = new PostgreSQLContainer("postgres:18-alpine")) {
            banco.start();

            try (var aplicacao = iniciar(banco)) {
                var produtos = aplicacao.getBean(ProdutoApi.class);
                var vendas = aplicacao.getBean(VendaApi.class);
                var jdbc = aplicacao.getBean(JdbcClient.class);

                produtos.cadastrar(new CadastrarProdutoRequest(1, BigDecimal.ONE, null, 10));
                produtos.cadastrar(new CadastrarProdutoRequest(2, BigDecimal.ONE, null));
                produtos.entrada(2, new MovimentoEstoqueRequest(7));
                produtos.saida(1, new MovimentoEstoqueRequest(2));
                await().untilAsserted(() ->
                        assertThat(
                                        contar(
                                                jdbc,
                                                """
                                                SELECT count(*) FROM event_publication WHERE status = 'COMPLETED'
                                                """))
                                .isEqualTo(3));

                assertThat(movimentos(jdbc))
                        .containsExactlyInAnyOrder(
                                "ENTRADA:1:10:10", "ENTRADA:2:7:7", "SAIDA:1:2:8");

                var transacao =
                        new TransactionTemplate(
                                aplicacao.getBean(PlatformTransactionManager.class));
                transacao.executeWithoutResult(status -> {
                    produtos.entrada(1, new MovimentoEstoqueRequest(1));
                    produtos.cadastrar(new CadastrarProdutoRequest(3, BigDecimal.ONE, null, 20));
                    status.setRollbackOnly();
                });

                assertThat(produtos.consultar(1).getBody().estoque()).isEqualTo(8);
                assertThatThrownBy(() -> produtos.consultar(3))
                        .isInstanceOf(ProdutoNaoEncontradoException.class);
                assertThat(contar(jdbc, "SELECT count(*) FROM event_publication")).isEqualTo(3);

                var pedidoInvalido = new VendaRequest(List.of(new ItemVendaRequest(1, 9)));
                assertThatThrownBy(() -> vendas.vender(pedidoInvalido))
                        .isInstanceOf(EstoqueInsuficienteException.class);
                assertThat(contar(jdbc, "SELECT count(*) FROM event_publication")).isEqualTo(3);

                jdbc.sql(
                                """
                                ALTER TABLE movimento_estoque ADD CONSTRAINT falha_no_segundo_item
                                CHECK (tipo <> 'VENDA' OR codigo <> 2)
                                """)
                        .update();

                var pedido =
                        new VendaRequest(
                                List.of(new ItemVendaRequest(1, 3), new ItemVendaRequest(2, 4)));
                assertThat(vendas.vender(pedido).getStatusCode()).isEqualTo(HttpStatus.CREATED);

                await().untilAsserted(() ->
                        assertThat(
                                        contar(
                                                jdbc,
                                                """
                                                SELECT count(*) FROM event_publication
                                                WHERE status = 'FAILED' AND completion_date IS NULL
                                                """))
                                .isOne());
                assertThat(produtos.consultar(1).getBody().estoque()).isEqualTo(5);
                assertThat(produtos.consultar(2).getBody().estoque()).isEqualTo(3);
                assertThat(movimentos(jdbc)).hasSize(3);

                jdbc.sql("ALTER TABLE movimento_estoque DROP CONSTRAINT falha_no_segundo_item")
                        .update();
            }

            try (var aplicacao = iniciar(banco)) {
                var jdbc = aplicacao.getBean(JdbcClient.class);

                await().untilAsserted(() ->
                        assertThat(
                                        contar(
                                                jdbc,
                                                """
                                                SELECT count(*) FROM event_publication
                                                WHERE status = 'COMPLETED' AND completion_attempts = 2
                                                """))
                                .isOne());
                assertThat(movimentos(jdbc))
                        .containsExactlyInAnyOrder(
                                "ENTRADA:1:10:10",
                                "ENTRADA:2:7:7",
                                "SAIDA:1:2:8",
                                "VENDA:1:3:5",
                                "VENDA:2:4:3");
            }
        }
    }

    @Test
    void eventoReenviadoNaoDuplicaOMovimentoEGuardaOInstanteDaOperacao() {
        try (var banco = new PostgreSQLContainer("postgres:18-alpine")) {
            banco.start();

            try (var aplicacao = iniciar(banco)) {
                var jdbc = aplicacao.getBean(JdbcClient.class);
                var transacao =
                        new TransactionTemplate(
                                aplicacao.getBean(PlatformTransactionManager.class));
                var operacao = Instant.parse("2020-01-02T03:04:05.123456Z");
                var evento = new EstoqueEntrou(UUID.randomUUID(), 1, 5, 5, operacao);

                transacao.executeWithoutResult(status -> aplicacao.publishEvent(evento));
                transacao.executeWithoutResult(status -> aplicacao.publishEvent(evento));

                await().untilAsserted(() ->
                        assertThat(
                                        contar(
                                                jdbc,
                                                """
                                                SELECT count(*) FROM event_publication WHERE status = 'COMPLETED'
                                                """))
                                .isEqualTo(2));
                assertThat(movimentos(jdbc)).containsExactly("ENTRADA:1:5:5");
                assertThat(
                                jdbc.sql("SELECT instante FROM movimento_estoque")
                                        .query(OffsetDateTime.class)
                                        .single()
                                        .toInstant())
                        .isEqualTo(operacao);
            }
        }
    }

    @Test
    void migrationV3PreencheOIdDasLinhasAntigas() {
        try (var banco = new PostgreSQLContainer("postgres:18-alpine")) {
            banco.start();

            try (var aplicacao = iniciar(banco, "--spring.flyway.target=2")) {
                aplicacao
                        .getBean(JdbcClient.class)
                        .sql(
                                """
                                INSERT INTO movimento_estoque
                                    (tipo, codigo, quantidade, estoque_resultante, instante)
                                VALUES ('ENTRADA', 1, 5, 5, now()), ('ENTRADA', 1, 2, 7, now())
                                """)
                        .update();
            }

            try (var aplicacao = iniciar(banco)) {
                assertThat(
                                aplicacao
                                        .getBean(JdbcClient.class)
                                        .sql(
                                                "SELECT count(DISTINCT evento_id) FROM movimento_estoque")
                                        .query(Long.class)
                                        .single())
                        .isEqualTo(2);
            }
        }
    }

    @Test
    void migrationV4PreservaHistoricoERecusaSaidaSemEstoque() {
        try (var banco = new PostgreSQLContainer("postgres:18-alpine")) {
            banco.start();

            try (var aplicacao = iniciar(banco, "--spring.flyway.target=3")) {
                var produtos = aplicacao.getBean(ProdutoApi.class);
                var jdbc = aplicacao.getBean(JdbcClient.class);
                // direto no SQL: neste schema (V3) o adaptador ainda não tem tipo e pontuacao
                jdbc.sql("INSERT INTO produto (codigo, preco, estoque) VALUES (1, 1, 0)").update();
                produtos.entrada(1, new MovimentoEstoqueRequest(5));
                await().untilAsserted(() ->
                        assertThat(movimentos(jdbc)).containsExactly("ENTRADA:1:5:5"));
            }

            try (var aplicacao = iniciar(banco)) {
                var produtos = aplicacao.getBean(ProdutoApi.class);
                var jdbc = aplicacao.getBean(JdbcClient.class);
                assertThatThrownBy(() -> produtos.saida(1, new MovimentoEstoqueRequest(10)))
                        .isInstanceOf(EstoqueInsuficienteException.class);
                assertThat(produtos.saida(1, new MovimentoEstoqueRequest(5)).getBody())
                        .isEqualTo(new EstoqueMovimentadoDto(1, 0));
                assertThat(produtos.entrada(1, new MovimentoEstoqueRequest(3)).getBody())
                        .isEqualTo(new EstoqueMovimentadoDto(1, 3));
                await().untilAsserted(() ->
                        assertThat(movimentos(jdbc))
                                .containsExactlyInAnyOrder(
                                        "ENTRADA:1:5:5", "SAIDA:1:5:0", "ENTRADA:1:3:3"));
            }
        }
    }

    private ConfigurableApplicationContext iniciar(PostgreSQLContainer banco, String... extras) {
        var argumentos =
                new ArrayList<>(
                        List.of(
                                "--spring.datasource.url=" + banco.getJdbcUrl(),
                                "--spring.datasource.username=" + banco.getUsername(),
                                "--spring.datasource.password=" + banco.getPassword()));
        argumentos.addAll(List.of(extras));
        return new SpringApplicationBuilder(EcommerceApplication.class)
                .profiles("postgres")
                .web(WebApplicationType.NONE)
                .run(argumentos.toArray(String[]::new));
    }

    private long contar(JdbcClient jdbc, String consulta) {
        return jdbc.sql(consulta).query(Long.class).single();
    }

    private List<String> movimentos(JdbcClient jdbc) {
        return jdbc.sql(
                        """
                        SELECT concat_ws(':', tipo, codigo, quantidade, estoque_resultante)
                        FROM movimento_estoque
                        """)
                .query(String.class)
                .list();
    }
}
