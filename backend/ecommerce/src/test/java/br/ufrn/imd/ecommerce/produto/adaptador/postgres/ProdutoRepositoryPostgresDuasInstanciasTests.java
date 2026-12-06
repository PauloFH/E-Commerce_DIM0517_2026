package br.ufrn.imd.ecommerce.produto.adaptador.postgres;

import static org.assertj.core.api.Assertions.assertThat;

import br.ufrn.imd.ecommerce.produto.aplicacao.porta.ResultadoBaixa;
import br.ufrn.imd.ecommerce.produto.dominio.modelo.Produto;
import br.ufrn.imd.ecommerce.produto.dominio.modelo.ReajustePreco;
import br.ufrn.imd.ecommerce.produto.dominio.modelo.TipoProduto;
import com.zaxxer.hikari.HikariDataSource;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/** Duas instâncias da API, com pools separados, disputando os mesmos produtos no mesmo banco. */
class ProdutoRepositoryPostgresDuasInstanciasTests {
    private static final int THREADS = 16;
    private static final int OPERACOES = 100;
    private static final int ESTOQUE_INICIAL = 800;
    private static final int REPOSICOES = 4 * 50;

    private final List<HikariDataSource> pools =
            List.of(
                    BancoDeTeste.novoDataSource(THREADS + 4),
                    BancoDeTeste.novoDataSource(THREADS + 4));

    @AfterEach
    void fecharPools() {
        pools.forEach(HikariDataSource::close);
    }

    @Test
    @Timeout(20)
    void reajustesConcorrentesCompoemEFicamNaOrdemDoCodigo() throws Exception {
        BancoDeTeste.limpo();
        var instancias = pools.stream().map(ProdutoRepositoryPostgres::new).toList();
        instancias
                .getFirst()
                .inserir(new Produto(2, new BigDecimal("100.00"), 0, TipoProduto.IMPORTADO, null));
        instancias
                .getFirst()
                .inserir(new Produto(1, new BigDecimal("200.00"), 3, TipoProduto.IMPORTADO, null));

        var inicio = new CountDownLatch(1);
        List<Callable<List<ReajustePreco>>> tarefas =
                instancias.stream()
                        .<Callable<List<ReajustePreco>>>map(instancia ->
                                () -> {
                                    inicio.await();
                                    return instancia.reajustarImportados(BigDecimal.TEN);
                                })
                        .toList();

        try (var executor = Executors.newFixedThreadPool(tarefas.size())) {
            var resultados = tarefas.stream().map(executor::submit).toList();
            inicio.countDown();

            var primeiro = resultados.getFirst().get(15, TimeUnit.SECONDS);
            var segundo = resultados.getLast().get(15, TimeUnit.SECONDS);
            assertThat(primeiro).extracting(ReajustePreco::codigo).containsExactly(1, 2);
            assertThat(segundo).extracting(ReajustePreco::codigo).containsExactly(1, 2);
            assertThat(List.of(primeiro.getFirst(), segundo.getFirst()))
                    .containsExactlyInAnyOrder(
                            new ReajustePreco(
                                    1, new BigDecimal("200.00"), new BigDecimal("220.00")),
                            new ReajustePreco(
                                    1, new BigDecimal("220.00"), new BigDecimal("242.00")));
        }

        assertThat(instancias.getFirst().buscar(1).orElseThrow().getPreco())
                .isEqualByComparingTo("242.00");
        assertThat(instancias.getLast().buscar(2).orElseThrow().getPreco())
                .isEqualByComparingTo("121.00");
    }

    @Test
    @Timeout(60)
    void baixasEmInstanciasDiferentesNaoDeixamEstoqueNegativoNemPerdemAtualizacoes()
            throws Exception {
        BancoDeTeste.limpo();
        var instancias = pools.stream().map(ProdutoRepositoryPostgres::new).toList();
        instancias.getFirst().inserir(new Produto(1, BigDecimal.ONE, ESTOQUE_INICIAL));
        instancias.getFirst().inserir(new Produto(2, BigDecimal.TEN, ESTOQUE_INICIAL));

        var inicio = new CountDownLatch(1);
        List<Callable<Integer>> tarefas = new ArrayList<>();
        for (int t = 0; t < THREADS; t++) {
            var instancia = instancias.get(t % 2);
            boolean ordemInvertida = t % 4 >= 2;
            tarefas.add(() -> {
                inicio.await();
                int baixados = 0;
                for (int i = 0; i < OPERACOES; i++) {
                    Map<Integer, Integer> quantidades = new LinkedHashMap<>();
                    quantidades.put(ordemInvertida ? 2 : 1, 1);
                    quantidades.put(ordemInvertida ? 1 : 2, 1);
                    if (instancia.baixarEstoque(quantidades) instanceof ResultadoBaixa.Baixado) {
                        baixados++;
                    }
                }
                return baixados;
            });
        }
        for (int t = 0; t < 4; t++) {
            var instancia = instancias.get(t % 2);
            tarefas.add(() -> {
                inicio.await();
                for (int i = 0; i < REPOSICOES / 4; i++) {
                    instancia.somarEstoque(1, 1);
                }
                return 0;
            });
        }

        int baixados = 0;
        try (var executor = Executors.newFixedThreadPool(tarefas.size())) {
            var resultados = tarefas.stream().map(executor::submit).toList();
            inicio.countDown();
            for (var resultado : resultados) {
                baixados += resultado.get(50, TimeUnit.SECONDS);
            }
        }

        for (var instancia : instancias) {
            assertThat(instancia.buscar(1).orElseThrow().getEstoque())
                    .isEqualTo(ESTOQUE_INICIAL + REPOSICOES - baixados)
                    .isNotNegative();
            assertThat(instancia.buscar(2).orElseThrow().getEstoque())
                    .isEqualTo(ESTOQUE_INICIAL - baixados)
                    .isNotNegative();
        }
        assertThat(baixados).isGreaterThanOrEqualTo(ESTOQUE_INICIAL);
    }
}
