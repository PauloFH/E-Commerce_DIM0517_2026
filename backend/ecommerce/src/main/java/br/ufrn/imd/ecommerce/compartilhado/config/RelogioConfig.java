package br.ufrn.imd.ecommerce.compartilhado.config;

import java.time.Clock;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Relógio único da aplicação, substituível nos testes. */
@Configuration(proxyBeanMethods = false)
public class RelogioConfig {
    /**
     * @return relógio em UTC usado para marcar o instante das operações
     */
    @Bean
    public Clock relogio() {
        return Clock.systemUTC();
    }
}
