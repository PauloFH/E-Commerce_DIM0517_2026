package br.ufrn.imd.ecommerce.produto.aplicacao.porta;

import br.ufrn.imd.ecommerce.produto.dominio.excecao.EstoqueInsuficienteException;
import br.ufrn.imd.ecommerce.produto.dominio.modelo.Produto;
import br.ufrn.imd.ecommerce.produto.dominio.modelo.ReajustePreco;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Porta de armazenamento. Cada operação deve ser atômica para todos os seus itens. Recebe códigos
 * positivos, produtos válidos e quantidades positivas, sem valores nulos. Adaptadores de banco
 * devem preservar estas garantias entre instâncias da aplicação.
 */
public interface ProdutoRepository {
    /**
     * Consulta um retrato imutável do produto.
     *
     * @param codigo identificador
     * @return produto ou vazio se ausente
     */
    Optional<Produto> buscar(Integer codigo);

    /**
     * Insere sem sobrescrever um produto existente.
     *
     * @param produto produto a armazenar
     * @return verdadeiro se inserido; falso se o código já existe
     */
    boolean inserir(Produto produto);

    /**
     * Consulta os importados em ordem crescente de código.
     *
     * @return retrato dos produtos importados
     */
    List<Produto> listarImportados();

    /**
     * Reajusta todos os importados atomicamente, inclusive os que estão sem estoque.
     *
     * @param taxa taxa percentual positiva
     * @return preços anteriores e novos, em ordem de código
     * @throws ArithmeticException se algum preço ultrapassar o limite, sem aplicar o lote
     */
    List<ReajustePreco> reajustarImportados(BigDecimal taxa);

    /**
     * Acrescenta unidades atomicamente, sem alteração em caso de estouro.
     *
     * @param codigo identificador
     * @param quantidade unidades positivas a acrescentar
     * @return novo estoque ou vazio se o produto não existe
     * @throws ArithmeticException se o estoque ultrapassar Integer.MAX_VALUE
     */
    Optional<Integer> somarEstoque(Integer codigo, int quantidade);

    /**
     * Subtrai unidades atomicamente, somente se o estoque cobrir a quantidade; zerar é permitido.
     *
     * @param codigo identificador
     * @param quantidade unidades positivas a subtrair
     * @return novo estoque ou vazio se o produto não existe
     * @throws EstoqueInsuficienteException se o estoque for menor que a quantidade; nada muda
     */
    Optional<Integer> subtrairEstoque(Integer codigo, int quantidade);

    /**
     * Baixa todos os itens ou nenhum; mapa vazio é uma operação bem-sucedida. Se algum código não
     * existe, o resultado é {@code ProdutoInexistente} do primeiro código inexistente na ordem de
     * iteração do mapa, mesmo que outro item esteja sem estoque; senão, {@code EstoqueInsuficiente}
     * do primeiro item sem estoque. Nesses casos nada é alterado. Na baixa, na mesma operação
     * atômica, cada produto DESTAQUE ganha {@link Produto#pontosDaVenda} pontos pela quantidade.
     *
     * @param quantidadesPorCodigo unidades positivas por código, sem valores nulos
     * @return {@code Baixado} com os produtos já atualizados, ou o motivo da recusa
     */
    ResultadoBaixa baixarEstoque(Map<Integer, Integer> quantidadesPorCodigo);
}
