package br.com.gestaoreceitas.config;

import br.com.gestaoreceitas.model.Categoria;
import br.com.gestaoreceitas.repository.CargaInicialRepository;
import br.com.gestaoreceitas.repository.CategoriaRepository;
import br.com.gestaoreceitas.repository.IngredienteRepository;
import br.com.gestaoreceitas.service.CargaInicialService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * A carga inicial roda ao subir a aplicação. Estes testes verificam que ela
 * inseriu os dados e que rodar de novo (como num reinício) não duplica nada.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class CargaInicialIntegracaoTest {

    @Autowired
    private CargaInicialService cargaInicialService;

    @Autowired
    private CargaInicialRepository cargaInicialRepository;

    @Autowired
    private CategoriaRepository categoriaRepository;

    @Autowired
    private IngredienteRepository ingredienteRepository;

    @Test
    void cargaInicialInseriuCategoriasEIngredientes() {
        assertThat(cargaInicialRepository.existsByChave(CargaInicialConfig.CHAVE_CATEGORIAS)).isTrue();
        assertThat(cargaInicialRepository.existsByChave(CargaInicialConfig.CHAVE_INGREDIENTES)).isTrue();

        CargaInicialConfig.CATEGORIAS.forEach(categoria ->
                assertThat(categoriaRepository.existsByNomeIgnoreCase(categoria.nome())).isTrue());
        CargaInicialConfig.INGREDIENTES.forEach(ingrediente ->
                assertThat(ingredienteRepository.existsByNomeIgnoreCase(ingrediente.nome())).isTrue());

        assertThat(ingredienteRepository.countByPreCadastradoTrue())
                .isEqualTo(CargaInicialConfig.INGREDIENTES.size());
    }

    @Test
    void executarDeNovoNaoDuplica() {
        long categoriasAntes = categoriaRepository.count();
        long ingredientesAntes = ingredienteRepository.count();

        int categorias = cargaInicialService.carregarCategorias(
                CargaInicialConfig.CHAVE_CATEGORIAS, CargaInicialConfig.CATEGORIAS);
        int ingredientes = cargaInicialService.carregarIngredientes(
                CargaInicialConfig.CHAVE_INGREDIENTES, CargaInicialConfig.INGREDIENTES);

        assertThat(categorias).isEqualTo(-1);
        assertThat(ingredientes).isEqualTo(-1);
        assertThat(categoriaRepository.count()).isEqualTo(categoriasAntes);
        assertThat(ingredienteRepository.count()).isEqualTo(ingredientesAntes);
    }

    @Test
    void categoriaInicialExcluidaNaoVoltaNoReinicio() {
        Categoria bebidas = categoriaRepository.findAllByOrderByNomeAsc().stream()
                .filter(c -> c.getNome().equals("Bebidas")).findFirst().orElseThrow();
        categoriaRepository.delete(bebidas);

        cargaInicialService.carregarCategorias(CargaInicialConfig.CHAVE_CATEGORIAS, CargaInicialConfig.CATEGORIAS);

        assertThat(categoriaRepository.existsByNomeIgnoreCase("Bebidas")).isFalse();
    }

    @Test
    void novaCargaIgnoraNomesQueJaExistem() {
        long antes = categoriaRepository.count();

        int inseridas = cargaInicialService.carregarCategorias("teste-v2", java.util.List.of(
                new CargaInicialService.CategoriaInicial("Massas", "já existe"),
                new CargaInicialService.CategoriaInicial("Lanches", "nova")));

        assertThat(inseridas).isEqualTo(1);
        assertThat(categoriaRepository.count()).isEqualTo(antes + 1);
    }
}
