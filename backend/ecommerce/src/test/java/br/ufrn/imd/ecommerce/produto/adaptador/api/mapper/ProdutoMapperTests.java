package br.ufrn.imd.ecommerce.produto.adaptador.api.mapper;

import static org.assertj.core.api.Assertions.assertThat;

import br.ufrn.imd.ecommerce.produto.adaptador.api.dto.requisicao.CadastrarProdutoRequest;
import br.ufrn.imd.ecommerce.produto.adaptador.api.dto.requisicao.MovimentoEstoqueRequest;
import br.ufrn.imd.ecommerce.produto.adaptador.api.dto.resposta.EstoqueDto;
import br.ufrn.imd.ecommerce.produto.adaptador.api.dto.resposta.EstoqueMovimentadoDto;
import br.ufrn.imd.ecommerce.produto.adaptador.api.dto.resposta.ProdutoDto;
import br.ufrn.imd.ecommerce.produto.dominio.modelo.Produto;
import br.ufrn.imd.ecommerce.produto.dominio.modelo.TipoProduto;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

class ProdutoMapperTests {
    private final ProdutoMapper mapper = Mappers.getMapper(ProdutoMapper.class);

    @Test
    void converteCadastroMovimentoERespostaSemAlterarValores() {
        var entrada =
                mapper.paraCadastro(
                        new CadastrarProdutoRequest(
                                1, new BigDecimal("10.50"), TipoProduto.DESTAQUE));
        assertThat(entrada.codigo()).isEqualTo(1);
        assertThat(entrada.preco()).isEqualByComparingTo("10.50");
        assertThat(entrada.tipo()).isEqualTo(TipoProduto.DESTAQUE);
        var movimento = mapper.paraMovimento(1, new MovimentoEstoqueRequest(3));
        assertThat(movimento.codigo()).isEqualTo(1);
        assertThat(movimento.quantidade()).isEqualTo(3);
        var resposta =
                mapper.paraResposta(new Produto(1, entrada.preco(), 8, TipoProduto.DESTAQUE, 10));
        assertThat(resposta)
                .isEqualTo(new ProdutoDto(1, entrada.preco(), 8, TipoProduto.DESTAQUE, 10));
        assertThat(mapper.paraEstoque(new Produto(1, entrada.preco(), 8)))
                .isEqualTo(new EstoqueDto(1, 8, TipoProduto.NORMAL, null));
        assertThat(mapper.paraEstoque(new Produto(1, entrada.preco(), 8, TipoProduto.DESTAQUE, 10)))
                .isEqualTo(new EstoqueDto(1, 8, TipoProduto.DESTAQUE, 10));
        assertThat(mapper.paraEstoque(1, 8)).isEqualTo(new EstoqueMovimentadoDto(1, 8));
    }
}
