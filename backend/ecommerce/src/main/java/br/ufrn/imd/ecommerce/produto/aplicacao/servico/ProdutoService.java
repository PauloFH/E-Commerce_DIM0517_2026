package br.ufrn.imd.ecommerce.produto.aplicacao.servico;

import br.ufrn.imd.ecommerce.compartilhado.evento.PublicadorDeEventos;
import br.ufrn.imd.ecommerce.produto.EstoqueEntrou;
import br.ufrn.imd.ecommerce.produto.EstoqueSaiu;
import br.ufrn.imd.ecommerce.produto.aplicacao.dto.BuscarProdutoDto;
import br.ufrn.imd.ecommerce.produto.aplicacao.dto.CadastrarProdutoDto;
import br.ufrn.imd.ecommerce.produto.aplicacao.dto.MovimentoEstoqueDto;
import br.ufrn.imd.ecommerce.produto.aplicacao.dto.ReajustarPrecoDto;
import br.ufrn.imd.ecommerce.produto.aplicacao.porta.ProdutoRepository;
import br.ufrn.imd.ecommerce.produto.aplicacao.porta.ResultadoBaixa;
import br.ufrn.imd.ecommerce.produto.dominio.excecao.DadosInvalidosException;
import br.ufrn.imd.ecommerce.produto.dominio.excecao.EstoqueInsuficienteException;
import br.ufrn.imd.ecommerce.produto.dominio.excecao.ProdutoJaExisteException;
import br.ufrn.imd.ecommerce.produto.dominio.excecao.ProdutoNaoEncontradoException;
import br.ufrn.imd.ecommerce.produto.dominio.modelo.Produto;
import br.ufrn.imd.ecommerce.produto.dominio.modelo.ReajustePreco;
import br.ufrn.imd.ecommerce.produto.dominio.modelo.TipoProduto;
import br.ufrn.imd.ecommerce.produto.estoque.BaixaDeEstoque;
import br.ufrn.imd.ecommerce.produto.estoque.ItemBaixado;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import java.math.BigDecimal;
import java.time.Clock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** Casos de uso de produto, independentes de Spring e do armazenamento concreto. */
public final class ProdutoService implements BaixaDeEstoque {
    private final ProdutoRepository repository;
    private final Validator validator;
    private final PublicadorDeEventos publicador;
    private final Clock relogio;

    /**
     * Cria o serviço fora do Spring com o Validator padrão do Jakarta Validation, compartilhado por
     * todas as instâncias criadas assim.
     *
     * @param repository porta de armazenamento
     */
    public ProdutoService(ProdutoRepository repository) {
        this(repository, ValidatorPadrao.INSTANCIA);
    }

    /** Uma única factory por processo, criada só no primeiro uso do construtor sem Validator. */
    private static final class ValidatorPadrao {
        private static final Validator INSTANCIA =
                Validation.buildDefaultValidatorFactory().getValidator();
    }

    /**
     * Recebe as dependências usadas também em chamadas fora do Spring.
     *
     * @param repository porta de armazenamento
     * @param validator executor das restrições declaradas nos DTOs
     */
    public ProdutoService(ProdutoRepository repository, Validator validator) {
        this(repository, validator, evento -> {});
    }

    /** Cria o serviço com publicador de eventos e relógio UTC do sistema. */
    public ProdutoService(
            ProdutoRepository repository, Validator validator, PublicadorDeEventos publicador) {
        this(repository, validator, publicador, Clock.systemUTC());
    }

    /** Cria o serviço com o relógio que marca o instante das operações publicadas. */
    public ProdutoService(
            ProdutoRepository repository,
            Validator validator,
            PublicadorDeEventos publicador,
            Clock relogio) {
        this.repository = Objects.requireNonNull(repository);
        this.validator = Objects.requireNonNull(validator);
        this.publicador = Objects.requireNonNull(publicador);
        this.relogio = Objects.requireNonNull(relogio);
    }

    /**
     * Consulta um produto validando o identificador antes do acesso ao armazenamento.
     *
     * @param dados entrada da consulta
     * @return produto encontrado
     * @throws ConstraintViolationException se algum campo for inválido
     * @throws DadosInvalidosException se a entrada for nula
     * @throws ProdutoNaoEncontradoException se o produto não existir
     */
    public Produto consultar(BuscarProdutoDto dados) {
        validar(dados);
        return repository
                .buscar(dados.codigo())
                .orElseThrow(() ->
                        new ProdutoNaoEncontradoException(
                                "produto.nao.encontrado", dados.codigo()));
    }

    /**
     * Cadastra com o saldo informado ou zero e publica uma entrada para saldos iniciais positivos.
     * O tipo ausente vira NORMAL; o destaque começa com 10 pontos.
     *
     * @param dados código, preço, tipo e saldo inicial em unidades
     * @return produto cadastrado
     * @throws ConstraintViolationException se algum campo for inválido
     * @throws DadosInvalidosException se a entrada for nula
     * @throws ProdutoJaExisteException se o código já estiver cadastrado
     */
    public Produto cadastrar(CadastrarProdutoDto dados) {
        validar(dados);
        TipoProduto tipo = dados.tipo() == null ? TipoProduto.NORMAL : dados.tipo();
        int estoque = Objects.requireNonNullElse(dados.estoque(), 0);
        Produto produto =
                new Produto(
                        dados.codigo(), dados.preco(), estoque, tipo, tipo.getPontuacaoInicial());

        if (!repository.inserir(produto)) {
            throw new ProdutoJaExisteException("produto.ja.existe", dados.codigo());
        }

        if (estoque > 0) {
            publicador.publicar(
                    new EstoqueEntrou(
                            UUID.randomUUID(),
                            dados.codigo(),
                            estoque,
                            estoque,
                            relogio.instant()));
        }

        return produto;
    }

    /**
     * Consulta os preços vigentes ou calcula a prévia sem alterar os produtos.
     *
     * @param taxa taxa percentual positiva, ou nula para consultar os preços vigentes
     * @return preços em ordem crescente de código
     */
    public List<ReajustePreco> consultarReajuste(BigDecimal taxa) {
        if (taxa == null) {
            return repository.listarImportados().stream()
                    .map(produto ->
                            new ReajustePreco(
                                    produto.getCodigo(), produto.getPreco(), produto.getPreco()))
                    .toList();
        }

        validar(new ReajustarPrecoDto(taxa));
        try {
            return repository.listarImportados().stream()
                    .map(produto -> ReajustePreco.calcular(produto, taxa))
                    .toList();
        } catch (ArithmeticException exception) {
            throw new DadosInvalidosException("produto.reajuste.preco.limite.excedido");
        }
    }

    /**
     * Aplica a taxa a todos os importados. Cada chamada bem-sucedida reaplica a taxa.
     *
     * @param dados taxa percentual positiva
     * @return preços anteriores e gravados, em ordem crescente de código
     */
    public List<ReajustePreco> reajustar(ReajustarPrecoDto dados) {
        validar(dados);
        try {
            return repository.reajustarImportados(dados.taxa());
        } catch (ArithmeticException exception) {
            throw new DadosInvalidosException("produto.reajuste.preco.limite.excedido");
        }
    }

    /**
     * Repõe estoque atomicamente; chamadas repetidas somam novamente a quantidade.
     *
     * @param dados código e quantidade em unidades
     * @return estoque após a reposição
     * @throws ConstraintViolationException se algum campo for inválido
     * @throws ProdutoNaoEncontradoException se o produto não existir
     * @throws DadosInvalidosException se a entrada for nula ou o estoque exceder o limite inteiro
     */
    public Integer entrada(MovimentoEstoqueDto dados) {
        validar(dados);
        Integer estoque;

        try {
            estoque =
                    repository
                            .somarEstoque(dados.codigo(), dados.quantidade())
                            .orElseThrow(() ->
                                    new ProdutoNaoEncontradoException(
                                            "produto.nao.encontrado", dados.codigo()));
        } catch (ArithmeticException exception) {
            throw new DadosInvalidosException("produto.estoque.limite.excedido", dados.codigo());
        }

        publicador.publicar(
                new EstoqueEntrou(
                        UUID.randomUUID(),
                        dados.codigo(),
                        dados.quantidade(),
                        estoque,
                        relogio.instant()));
        return estoque;
    }

    /**
     * Registra uma saída de estoque atomicamente; a saída pode zerar o estoque, mas nunca o deixa
     * negativo.
     *
     * @param dados código e quantidade em unidades
     * @return estoque após a saída
     * @throws ConstraintViolationException se algum campo for inválido
     * @throws ProdutoNaoEncontradoException se o produto não existir
     * @throws EstoqueInsuficienteException se a quantidade for maior que o estoque; nada muda
     * @throws DadosInvalidosException se a entrada for nula
     */
    public Integer saida(MovimentoEstoqueDto dados) {
        validar(dados);
        Integer estoque =
                repository
                        .subtrairEstoque(dados.codigo(), dados.quantidade())
                        .orElseThrow(() ->
                                new ProdutoNaoEncontradoException(
                                        "produto.nao.encontrado", dados.codigo()));

        publicador.publicar(
                new EstoqueSaiu(
                        UUID.randomUUID(),
                        dados.codigo(),
                        dados.quantidade(),
                        estoque,
                        relogio.instant()));
        return estoque;
    }

    /**
     * Baixa vários produtos de uma só vez, todos ou nenhum.
     *
     * @param quantidadesPorCodigo unidades positivas por código positivo, sem nulos
     * @return preço e estoque resultante de cada código, na ordem do mapa recebido
     * @throws ProdutoNaoEncontradoException se algum produto não existir
     * @throws EstoqueInsuficienteException se faltar estoque; informa o primeiro item sem estoque
     * @throws DadosInvalidosException se o mapa for nulo, vazio ou inválido
     */
    @Override
    public Map<Integer, ItemBaixado> baixarItens(Map<Integer, Integer> quantidadesPorCodigo) {
        validarBaixa(quantidadesPorCodigo);

        return switch (repository.baixarEstoque(quantidadesPorCodigo)) {
            case ResultadoBaixa.Baixado baixado -> {
                Map<Integer, ItemBaixado> itens = new LinkedHashMap<>();
                baixado.produtos()
                        .forEach((codigo, produto) ->
                                itens.put(
                                        codigo,
                                        new ItemBaixado(
                                                produto.getPreco(),
                                                produto.getEstoque(),
                                                produto.getPontuacao())));
                yield itens;
            }
            case ResultadoBaixa.ProdutoInexistente inexistente ->
                    throw new ProdutoNaoEncontradoException(
                            "produto.nao.encontrado", inexistente.codigo());
            case ResultadoBaixa.EstoqueInsuficiente insuficiente ->
                    throw new EstoqueInsuficienteException(insuficiente.codigo());
        };
    }

    /** Garante a pré-condição da porta antes de qualquer efeito no armazenamento. */
    private void validarBaixa(Map<Integer, Integer> quantidadesPorCodigo) {
        if (quantidadesPorCodigo == null || quantidadesPorCodigo.isEmpty()) {
            throw new DadosInvalidosException("requisicao.dados.obrigatorios");
        }

        for (var item : quantidadesPorCodigo.entrySet()) {
            if (item.getKey() == null || item.getValue() == null) {
                throw new DadosInvalidosException("requisicao.dados.obrigatorios");
            }

            if (item.getKey() <= 0) {
                throw new DadosInvalidosException("produto.codigo.positivo");
            }

            if (item.getValue() <= 0) {
                throw new DadosInvalidosException("produto.quantidade.positiva");
            }
        }
    }

    /** Executa as restrições declarativas antes de qualquer efeito no armazenamento. */
    private <T> void validar(T dados) {
        if (dados == null) {
            throw new DadosInvalidosException("requisicao.dados.obrigatorios");
        }

        var violacoes = validator.validate(dados);

        if (!violacoes.isEmpty()) {
            throw new ConstraintViolationException(violacoes);
        }
    }
}
