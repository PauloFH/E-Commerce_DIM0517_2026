package br.ufrn.imd.ecommerce.produto.adaptador;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import br.ufrn.imd.ecommerce.produto.aplicacao.porta.ProdutoRepository;
import br.ufrn.imd.ecommerce.produto.aplicacao.porta.ResultadoBaixa;
import br.ufrn.imd.ecommerce.produto.dominio.excecao.EstoqueInsuficienteException;
import br.ufrn.imd.ecommerce.produto.dominio.modelo.Produto;
import br.ufrn.imd.ecommerce.produto.dominio.modelo.ReajustePreco;
import br.ufrn.imd.ecommerce.produto.dominio.modelo.TipoProduto;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/** Contrato da porta {@link ProdutoRepository}, executado contra cada adaptador. */
public abstract class ProdutoRepositoryContrato {
    protected ProdutoRepository repository;

    /**
     * @return repositório vazio do adaptador testado
     */
    protected abstract ProdutoRepository criarRepository();

    @BeforeEach
    void prepararRepository() {
        repository = criarRepository();
        repository.inserir(new Produto(1, BigDecimal.ONE, 100));
        repository.inserir(new Produto(2, BigDecimal.TEN, 100));
    }

    @Test
    void consultaCadastroESomaPreservamValores() {
        assertThat(repository.buscar(99)).isEmpty();
        assertThat(repository.somarEstoque(99, 1)).isEmpty();
        assertThat(repository.inserir(new Produto(1, BigDecimal.TEN, 7))).isFalse();
        assertThat(repository.buscar(1).orElseThrow().getEstoque()).isEqualTo(100);
        Produto anterior = repository.buscar(1).orElseThrow();
        assertThat(repository.somarEstoque(1, 5)).contains(105);
        assertThat(anterior.getEstoque()).isEqualTo(100);
        assertThat(repository.buscar(1).orElseThrow().getPreco())
                .isEqualByComparingTo(BigDecimal.ONE);
    }

    @Test
    void insereComEstoqueInicial() {
        assertThat(repository.inserir(new Produto(3, BigDecimal.ONE, 20))).isTrue();
        assertThat(repository.inserir(new Produto(4, BigDecimal.ONE, 0))).isTrue();

        assertThat(repository.buscar(3).orElseThrow().getEstoque()).isEqualTo(20);
        assertThat(repository.buscar(4).orElseThrow().getEstoque()).isZero();
    }

    @Test
    void guardaTipoEPontuacaoEOsPreservaNasMovimentacoes() {
        repository.inserir(new Produto(4, BigDecimal.ONE, 50, TipoProduto.DESTAQUE, 10));
        assertThat(repository.buscar(1).orElseThrow().getTipo()).isEqualTo(TipoProduto.NORMAL);
        assertThat(repository.buscar(1).orElseThrow().getPontuacao()).isNull();
        assertThat(repository.buscar(4).orElseThrow().getTipo()).isEqualTo(TipoProduto.DESTAQUE);
        assertThat(repository.buscar(4).orElseThrow().getPontuacao()).isEqualTo(10);

        repository.somarEstoque(4, 5);
        repository.subtrairEstoque(4, 5);
        assertThat(repository.buscar(4).orElseThrow().getPontuacao()).isEqualTo(10);
        var baixado = (ResultadoBaixa.Baixado) repository.baixarEstoque(Map.of(4, 10));

        assertThat(baixado.produtos().get(4).getTipo()).isEqualTo(TipoProduto.DESTAQUE);
        assertThat(baixado.produtos().get(4).getPontuacao()).isEqualTo(11);
        var depois = repository.buscar(4).orElseThrow();
        assertThat(depois.getEstoque()).isEqualTo(40);
        assertThat(depois.getTipo()).isEqualTo(TipoProduto.DESTAQUE);
        assertThat(depois.getPontuacao()).isEqualTo(11);
    }

    @Test
    void baixaSomaUmPontoACadaDezUnidadesSoAoDestaque() {
        repository.inserir(new Produto(4, BigDecimal.ONE, 200, TipoProduto.DESTAQUE, 10));

        var resultado = (ResultadoBaixa.Baixado) repository.baixarEstoque(Map.of(1, 54, 4, 54));

        assertThat(resultado.produtos().get(4).getPontuacao()).isEqualTo(15);
        assertThat(resultado.produtos().get(1).getPontuacao()).isNull();
        assertThat(repository.buscar(4).orElseThrow().getPontuacao()).isEqualTo(15);
        assertThat(repository.buscar(1).orElseThrow().getPontuacao()).isNull();

        repository.baixarEstoque(Map.of(4, 9));
        assertThat(repository.buscar(4).orElseThrow().getPontuacao()).isEqualTo(15);
        repository.baixarEstoque(Map.of(4, 11));
        assertThat(repository.buscar(4).orElseThrow().getPontuacao()).isEqualTo(16);
    }

    @Test
    void baixaRecusadaNaoMudaAPontuacao() {
        repository.inserir(new Produto(4, BigDecimal.ONE, 100, TipoProduto.DESTAQUE, 10));
        Map<Integer, Integer> quantidades = new LinkedHashMap<>();
        quantidades.put(4, 50);
        quantidades.put(1, 101);

        assertThat(repository.baixarEstoque(quantidades))
                .isEqualTo(new ResultadoBaixa.EstoqueInsuficiente(1, 100));
        assertThat(repository.baixarEstoque(Map.of(4, 50, 99, 1)))
                .isEqualTo(new ResultadoBaixa.ProdutoInexistente(99));

        assertThat(repository.buscar(4).orElseThrow().getPontuacao()).isEqualTo(10);
        assertThat(repository.buscar(4).orElseThrow().getEstoque()).isEqualTo(100);
    }

    @Test
    void pontuacaoSaturaEmVezDeEstourar() {
        repository.inserir(
                new Produto(4, BigDecimal.ONE, 100, TipoProduto.DESTAQUE, Integer.MAX_VALUE - 2));

        repository.baixarEstoque(Map.of(4, 50));

        assertThat(repository.buscar(4).orElseThrow().getPontuacao()).isEqualTo(Integer.MAX_VALUE);
    }

    @Test
    void reajustaEmOrdemSomenteImportadosInclusiveSemEstoque() {
        repository.inserir(new Produto(9, new BigDecimal("0.25"), 0, TipoProduto.IMPORTADO, null));
        repository.inserir(
                new Produto(5, new BigDecimal("200.00"), 7, TipoProduto.IMPORTADO, null));
        repository.inserir(new Produto(3, BigDecimal.TEN, 10, TipoProduto.DESTAQUE, 10));

        assertThat(repository.listarImportados())
                .extracting(Produto::getCodigo)
                .containsExactly(5, 9);
        assertThat(repository.reajustarImportados(new BigDecimal("10.5")))
                .containsExactly(
                        new ReajustePreco(5, new BigDecimal("200.00"), new BigDecimal("221.00")),
                        new ReajustePreco(9, new BigDecimal("0.25"), new BigDecimal("0.28")));

        var importado = repository.buscar(5).orElseThrow();
        assertThat(importado.getPreco()).isEqualByComparingTo("221.00");
        assertThat(importado.getEstoque()).isEqualTo(7);
        assertThat(importado.getTipo()).isEqualTo(TipoProduto.IMPORTADO);
        assertThat(importado.getPontuacao()).isNull();
        assertThat(repository.buscar(1).orElseThrow().getPreco()).isEqualByComparingTo("1.00");
        var destaque = repository.buscar(3).orElseThrow();
        assertThat(destaque.getPreco()).isEqualByComparingTo("10.00");
        assertThat(destaque.getPontuacao()).isEqualTo(10);

        var baixado = (ResultadoBaixa.Baixado) repository.baixarEstoque(Map.of(5, 1));
        assertThat(baixado.produtos().get(5).getPreco()).isEqualByComparingTo("221.00");
        assertThat(baixado.produtos().get(5).getPontuacao()).isNull();
    }

    @Test
    void rejeitaOLoteCompletoQuandoUmPrecoEstoura() {
        repository.inserir(new Produto(4, BigDecimal.ONE, 1, TipoProduto.IMPORTADO, null));
        repository.inserir(
                new Produto(5, new BigDecimal("9999999999.99"), 1, TipoProduto.IMPORTADO, null));

        assertThatThrownBy(() -> repository.reajustarImportados(BigDecimal.ONE))
                .isInstanceOf(ArithmeticException.class);

        assertThat(repository.buscar(4).orElseThrow().getPreco()).isEqualByComparingTo("1.00");
        assertThat(repository.buscar(5).orElseThrow().getPreco())
                .isEqualByComparingTo("9999999999.99");
    }

    @Test
    void reajusteVazioNaoAlteraOutrosProdutos() {
        assertThat(repository.listarImportados()).isEmpty();
        assertThat(repository.reajustarImportados(BigDecimal.TEN)).isEmpty();
        assertThat(repository.buscar(1).orElseThrow().getPreco()).isEqualByComparingTo("1.00");
    }

    @Test
    void subtraiSomenteQuandoOEstoqueCobreAQuantidade() {
        assertThat(repository.subtrairEstoque(99, 10)).isEmpty();
        assertThat(repository.subtrairEstoque(2, 95)).contains(5);
        assertThatThrownBy(() -> repository.subtrairEstoque(2, 6))
                .isInstanceOf(EstoqueInsuficienteException.class)
                .satisfies(e ->
                        assertThat(((EstoqueInsuficienteException) e).getCodigo()).isEqualTo(2));
        assertEstoques(100, 5);
        assertThat(repository.subtrairEstoque(2, 5)).contains(0);
        assertThatThrownBy(() -> repository.subtrairEstoque(2, 1))
                .isInstanceOf(EstoqueInsuficienteException.class);
        assertEstoques(100, 0);
    }

    @Test
    @Timeout(15)
    void saidasConcorrentesNaoConsomemAlemDoDisponivel() throws Exception {
        try (var executor = Executors.newFixedThreadPool(8)) {
            List<Callable<Boolean>> tarefas = new ArrayList<>();
            for (int i = 0; i < 200; i++) {
                tarefas.add(() -> {
                    try {
                        repository.subtrairEstoque(1, 1);
                        return true;
                    } catch (EstoqueInsuficienteException esperada) {
                        return false;
                    }
                });
            }
            int sucessos = 0;
            for (var resultado : executor.invokeAll(tarefas)) {
                if (resultado.get()) {
                    sucessos++;
                }
            }
            assertThat(sucessos).isEqualTo(100);
        }
        assertEstoques(0, 100);
    }

    @Test
    void baixaTudoOuNada() {
        Map<Integer, Integer> quantidades = new LinkedHashMap<>();
        quantidades.put(1, 10);
        quantidades.put(2, 101);
        assertThat(repository.baixarEstoque(quantidades))
                .isEqualTo(new ResultadoBaixa.EstoqueInsuficiente(2, 100));
        assertEstoques(100, 100);
        assertThat(repository.baixarEstoque(Map.of(1, 10, 99, 1)))
                .isEqualTo(new ResultadoBaixa.ProdutoInexistente(99));
        assertEstoques(100, 100);
        assertThat(repository.baixarEstoque(Map.of(1, 10, 2, 100)))
                .isInstanceOf(ResultadoBaixa.Baixado.class);
        assertEstoques(90, 0);
        assertThat(repository.baixarEstoque(Map.of())).isEqualTo(baixado(Map.of()));
    }

    @Test
    void baixaDeDezEmEstoqueDeOitoPreservaTodosOsSaldos() {
        assertThat(repository.inserir(new Produto(123, BigDecimal.ONE, 8))).isTrue();
        var esperado = new ResultadoBaixa.EstoqueInsuficiente(123, 8);

        assertThat(repository.baixarEstoque(Map.of(123, 10))).isEqualTo(esperado);
        assertThat(repository.buscar(123).orElseThrow().getEstoque()).isEqualTo(8);

        Map<Integer, Integer> quantidades = new LinkedHashMap<>();
        quantidades.put(1, 1);
        quantidades.put(123, 10);

        assertThat(repository.baixarEstoque(quantidades)).isEqualTo(esperado);
        assertThat(repository.buscar(123).orElseThrow().getEstoque()).isEqualTo(8);
        assertEstoques(100, 100);
    }

    @Test
    void baixaInformaProdutosComEstoqueEPrecoResultantes() {
        var resultado = (ResultadoBaixa.Baixado) repository.baixarEstoque(Map.of(1, 40, 2, 100));

        assertThat(resultado.produtos()).containsOnlyKeys(1, 2);
        assertThat(resultado.produtos().get(1).getEstoque()).isEqualTo(60);
        assertThat(resultado.produtos().get(1).getPreco()).isEqualByComparingTo(BigDecimal.ONE);
        assertThat(resultado.produtos().get(2).getEstoque()).isZero();
        assertThat(resultado.produtos().get(2).getPreco()).isEqualByComparingTo(BigDecimal.TEN);
        assertThatThrownBy(() -> resultado.produtos().clear())
                .isInstanceOf(UnsupportedOperationException.class);
    }

    @Test
    void baixaQueZeraOEstoqueEhAceita() {
        assertThat(repository.baixarEstoque(Map.of(1, 100)))
                .isInstanceOf(ResultadoBaixa.Baixado.class);
        assertEstoques(0, 100);
    }

    @Test
    void produtoInexistenteTemPrecedenciaSobreEstoqueInsuficiente() {
        Map<Integer, Integer> quantidades = new LinkedHashMap<>();
        quantidades.put(1, 101);
        quantidades.put(99, 1);
        quantidades.put(98, 1);

        assertThat(repository.baixarEstoque(quantidades))
                .isEqualTo(new ResultadoBaixa.ProdutoInexistente(99));
        assertEstoques(100, 100);
    }

    @Test
    void estoqueInsuficienteInformaPrimeiroItemNaOrdemDoMapa() {
        Map<Integer, Integer> quantidades = new LinkedHashMap<>();
        quantidades.put(2, 101);
        quantidades.put(1, 101);

        assertThat(repository.baixarEstoque(quantidades))
                .isEqualTo(new ResultadoBaixa.EstoqueInsuficiente(2, 100));
        assertEstoques(100, 100);
    }

    @Test
    void estouroOuQuantidadeInvalidaNaoAlteramProdutos() {
        repository.inserir(new Produto(3, BigDecimal.ONE, Integer.MAX_VALUE));
        assertThatThrownBy(() -> repository.somarEstoque(3, 1))
                .isInstanceOf(ArithmeticException.class);
        assertThat(repository.buscar(3).orElseThrow().getEstoque()).isEqualTo(Integer.MAX_VALUE);
        assertThatThrownBy(() -> repository.baixarEstoque(Map.of(1, 1, 2, -1)))
                .isInstanceOf(IllegalArgumentException.class);
        assertEstoques(100, 100);
    }

    @Test
    @Timeout(15)
    void reposicoesEBaixasConcorrentesNaoPerdemAtualizacoes() throws Exception {
        CountDownLatch inicio = new CountDownLatch(1);
        List<Callable<Void>> tarefas = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            tarefas.add(() -> {
                inicio.await();
                for (int j = 0; j < 100; j++) {
                    repository.somarEstoque(1, 1);
                    repository.somarEstoque(2, 1);
                    assertThat(repository.baixarEstoque(Map.of(1, 1, 2, 1)))
                            .isInstanceOf(ResultadoBaixa.Baixado.class);
                }
                return null;
            });
        }

        try (var executor = Executors.newFixedThreadPool(8)) {
            var resultados = tarefas.stream().map(executor::submit).toList();
            inicio.countDown();
            for (var resultado : resultados) {
                resultado.get(10, TimeUnit.SECONDS);
            }
        }
        assertEstoques(100, 100);
    }

    @Test
    @Timeout(15)
    void baixasESaidasConcorrentesDeDestaqueSomamExatamenteAPontuacao() throws Exception {
        repository.inserir(new Produto(4, BigDecimal.ONE, 100_000, TipoProduto.DESTAQUE, 10));
        AtomicLong pontos = new AtomicLong(10);
        AtomicLong unidades = new AtomicLong(100_000);
        CountDownLatch inicio = new CountDownLatch(1);
        List<Callable<Void>> tarefas = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            int deslocamento = i;
            tarefas.add(() -> {
                inicio.await();
                for (int j = 1; j <= 100; j++) {
                    int quantidade = (j * 7 + deslocamento) % 37 + 1;
                    if (j % 4 == 0) {
                        repository.subtrairEstoque(4, quantidade);
                    } else {
                        repository.baixarEstoque(Map.of(4, quantidade));
                        pontos.addAndGet(Produto.pontosDaVenda(quantidade));
                    }
                    unidades.addAndGet(-quantidade);
                }
                return null;
            });
        }

        try (var executor = Executors.newFixedThreadPool(8)) {
            var resultados = tarefas.stream().map(executor::submit).toList();
            inicio.countDown();
            for (var resultado : resultados) {
                resultado.get(10, TimeUnit.SECONDS);
            }
        }

        var produto = repository.buscar(4).orElseThrow();
        assertThat(produto.getEstoque()).isEqualTo(unidades.intValue());
        assertThat(produto.getPontuacao()).isEqualTo(pontos.intValue());
    }

    @Test
    @Timeout(15)
    void baixasConcorrentesNaoConsomemAlemDoDisponivel() throws Exception {
        try (var executor = Executors.newFixedThreadPool(8)) {
            List<Callable<ResultadoBaixa>> tarefas = new ArrayList<>();
            for (int i = 0; i < 200; i++) {
                tarefas.add(() -> repository.baixarEstoque(Map.of(1, 1, 2, 1)));
            }
            int sucessos = 0;
            for (var resultado : executor.invokeAll(tarefas)) {
                if (resultado.get() instanceof ResultadoBaixa.Baixado) {
                    sucessos++;
                }
            }
            assertThat(sucessos).isEqualTo(100);
        }
        assertEstoques(0, 0);
    }

    private static ResultadoBaixa baixado(Map<Integer, Produto> produtos) {
        return new ResultadoBaixa.Baixado(produtos);
    }

    private void assertEstoques(int primeiro, int segundo) {
        assertThat(repository.buscar(1).orElseThrow().getEstoque()).isEqualTo(primeiro);
        assertThat(repository.buscar(2).orElseThrow().getEstoque()).isEqualTo(segundo);
    }
}
