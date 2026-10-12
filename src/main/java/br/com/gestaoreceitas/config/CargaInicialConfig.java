package br.com.gestaoreceitas.config;

import br.com.gestaoreceitas.service.CargaInicialService;
import br.com.gestaoreceitas.service.CargaInicialService.CategoriaInicial;
import br.com.gestaoreceitas.service.CargaInicialService.IngredienteInicial;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

import static br.com.gestaoreceitas.model.UnidadeMedida.G;
import static br.com.gestaoreceitas.model.UnidadeMedida.KG;
import static br.com.gestaoreceitas.model.UnidadeMedida.L;
import static br.com.gestaoreceitas.model.UnidadeMedida.ML;
import static br.com.gestaoreceitas.model.UnidadeMedida.UN;

/**
 * Executa a carga inicial ao iniciar a aplicação.
 *
 * Os preços são apenas valores de referência; o usuário deve atualizá-los
 * com os preços que realmente paga.
 *
 * Para incluir novos itens no futuro, crie uma nova chave (ex.: "ingredientes-v2")
 * com somente os itens novos: as chaves já executadas não rodam de novo.
 */
@Component
@Order(1)
public class CargaInicialConfig implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(CargaInicialConfig.class);

    static final String CHAVE_CATEGORIAS = "categorias-v1";
    static final String CHAVE_INGREDIENTES = "ingredientes-v1";

    static final List<CategoriaInicial> CATEGORIAS = List.of(
            new CategoriaInicial("Massas", "Massas frescas e secas, lasanhas e nhoques"),
            new CategoriaInicial("Pratos principais", "Pratos servidos como refeição principal"),
            new CategoriaInicial("Entradas", "Petiscos, saladas e aperitivos"),
            new CategoriaInicial("Sobremesas", "Doces servidos após a refeição"),
            new CategoriaInicial("Bolos e doces", "Bolos, tortas, docinhos e confeitaria"),
            new CategoriaInicial("Bebidas", "Sucos, drinks e bebidas quentes"),
            new CategoriaInicial("Saudáveis", "Receitas leves e equilibradas"));

    // nome, unidade de compra, quantidade da embalagem, preço da embalagem (R$)
    static final List<IngredienteInicial> INGREDIENTES = List.of(
            new IngredienteInicial("Farinha de trigo", KG, "1", "5.50"),
            new IngredienteInicial("Açúcar refinado", KG, "1", "4.80"),
            new IngredienteInicial("Leite integral", L, "1", "5.20"),
            new IngredienteInicial("Ovos", UN, "12", "13.90"),
            new IngredienteInicial("Manteiga", G, "200", "11.90"),
            new IngredienteInicial("Óleo de soja", ML, "900", "7.50"),
            new IngredienteInicial("Arroz branco", KG, "5", "27.90"),
            new IngredienteInicial("Feijão carioca", KG, "1", "8.50"),
            new IngredienteInicial("Macarrão espaguete", G, "500", "4.90"),
            new IngredienteInicial("Sal refinado", KG, "1", "3.20"),
            new IngredienteInicial("Fermento químico em pó", G, "100", "4.50"),
            new IngredienteInicial("Chocolate em pó", G, "200", "8.90"),
            new IngredienteInicial("Leite condensado", G, "395", "6.90"),
            new IngredienteInicial("Creme de leite", G, "200", "4.20"),
            new IngredienteInicial("Queijo muçarela", KG, "1", "42.90"),
            new IngredienteInicial("Cebola", KG, "1", "5.90"),
            new IngredienteInicial("Alho", G, "200", "6.50"),
            new IngredienteInicial("Molho de tomate", G, "340", "3.90"));

    private final CargaInicialService cargaInicialService;
    private final boolean habilitada;

    public CargaInicialConfig(CargaInicialService cargaInicialService,
                              @Value("${app.carga-inicial.habilitada:true}") boolean habilitada) {
        this.cargaInicialService = cargaInicialService;
        this.habilitada = habilitada;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!habilitada) {
            log.info("Carga inicial desabilitada (app.carga-inicial.habilitada=false).");
            return;
        }
        registrar("categorias", cargaInicialService.carregarCategorias(CHAVE_CATEGORIAS, CATEGORIAS));
        registrar("ingredientes", cargaInicialService.carregarIngredientes(CHAVE_INGREDIENTES, INGREDIENTES));
    }

    private static void registrar(String tipo, int resultado) {
        if (resultado < 0) {
            log.info("Carga inicial de {} já executada anteriormente; nada a fazer.", tipo);
        } else {
            log.info("Carga inicial de {} executada: {} registro(s) inserido(s).", tipo, resultado);
        }
    }
}
