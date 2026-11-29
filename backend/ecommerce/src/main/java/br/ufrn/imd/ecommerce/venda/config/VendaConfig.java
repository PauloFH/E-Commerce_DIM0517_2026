package br.ufrn.imd.ecommerce.venda.config;

import br.ufrn.imd.ecommerce.compartilhado.evento.PublicadorDeEventos;
import br.ufrn.imd.ecommerce.produto.estoque.BaixaDeEstoque;
import br.ufrn.imd.ecommerce.venda.aplicacao.servico.VendaService;
import jakarta.validation.Validator;
import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Composição Spring das dependências do módulo venda. */
@Configuration(proxyBeanMethods = false)
public class VendaConfig {
    /**
     * Constrói o serviço sem anotações Spring na aplicação.
     *
     * @param baixaDeEstoque API pública do módulo produto
     * @param validator validador Jakarta fornecido pelo Boot
     * @param publicador porta de publicação de eventos
     * @param relogio relógio que marca o instante das vendas
     * @return serviço funcional
     */
    @Bean
    public VendaService vendaService(
            BaixaDeEstoque baixaDeEstoque,
            Validator validator,
            PublicadorDeEventos publicador,
            Clock relogio) {
        return new VendaService(baixaDeEstoque, validator, publicador, relogio);
    }
}
