package br.com.gestaoreceitas.config;

import br.com.gestaoreceitas.service.HistoricoPrecoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.ApplicationArguments;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * Na inicialização, cria o primeiro registro de preço dos ingredientes que ainda
 * não têm histórico (ex.: os da carga inicial ou cadastrados antes desta versão).
 * Roda depois da carga inicial (@Order(1)) e não duplica registros.
 */
@Component
@Order(2)
public class HistoricoPrecoConfig implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(HistoricoPrecoConfig.class);

    private final HistoricoPrecoService historicoPrecoService;

    public HistoricoPrecoConfig(HistoricoPrecoService historicoPrecoService) {
        this.historicoPrecoService = historicoPrecoService;
    }

    @Override
    public void run(ApplicationArguments args) {
        int criados = historicoPrecoService.registrarFaltantes();
        if (criados > 0) {
            log.info("Histórico de preços: {} registro(s) inicial(is) criado(s).", criados);
        }
    }
}
