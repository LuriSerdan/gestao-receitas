package br.com.gestaoreceitas.service;

import br.com.gestaoreceitas.model.CargaInicial;
import br.com.gestaoreceitas.model.Categoria;
import br.com.gestaoreceitas.model.Ingrediente;
import br.com.gestaoreceitas.model.MedidaCaseira;
import br.com.gestaoreceitas.model.UnidadeMedida;
import br.com.gestaoreceitas.repository.CargaInicialRepository;
import br.com.gestaoreceitas.repository.CategoriaRepository;
import br.com.gestaoreceitas.repository.IngredienteRepository;
import br.com.gestaoreceitas.repository.MedidaCaseiraRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

/**
 * Carga inicial idempotente de categorias, ingredientes e medidas caseiras.
 *
 * Cada carga é identificada por uma chave e executada uma única vez
 * (registrada na tabela cargas_iniciais). Dentro da carga, itens cujo nome
 * já existe são ignorados, para não conflitar com cadastros feitos antes.
 */
@Service
public class CargaInicialService {

    public record CategoriaInicial(String nome, String descricao) {
    }

    public record IngredienteInicial(String nome, UnidadeMedida unidade, String quantidadeCompra, String precoCompra) {
    }

    /** 1 [nome] de [ingrediente] = [quantidade] [unidade]. */
    public record MedidaInicial(String ingrediente, String nome, String quantidade, UnidadeMedida unidade) {
    }

    private final CargaInicialRepository cargaInicialRepository;
    private final CategoriaRepository categoriaRepository;
    private final IngredienteRepository ingredienteRepository;
    private final MedidaCaseiraRepository medidaCaseiraRepository;

    public CargaInicialService(CargaInicialRepository cargaInicialRepository,
                               CategoriaRepository categoriaRepository,
                               IngredienteRepository ingredienteRepository,
                               MedidaCaseiraRepository medidaCaseiraRepository) {
        this.cargaInicialRepository = cargaInicialRepository;
        this.categoriaRepository = categoriaRepository;
        this.ingredienteRepository = ingredienteRepository;
        this.medidaCaseiraRepository = medidaCaseiraRepository;
    }

    /**
     * @return quantidade de categorias inseridas, ou -1 se a carga já havia sido executada
     */
    @Transactional
    public int carregarCategorias(String chave, List<CategoriaInicial> categorias) {
        if (cargaInicialRepository.existsByChave(chave)) {
            return -1;
        }
        int inseridas = 0;
        for (CategoriaInicial item : categorias) {
            if (!categoriaRepository.existsByNomeIgnoreCase(item.nome())) {
                categoriaRepository.save(new Categoria(item.nome(), item.descricao()));
                inseridas++;
            }
        }
        cargaInicialRepository.save(new CargaInicial(chave));
        return inseridas;
    }

    /**
     * @return quantidade de ingredientes inseridos, ou -1 se a carga já havia sido executada
     */
    @Transactional
    public int carregarIngredientes(String chave, List<IngredienteInicial> ingredientes) {
        if (cargaInicialRepository.existsByChave(chave)) {
            return -1;
        }
        int inseridos = 0;
        for (IngredienteInicial item : ingredientes) {
            if (!ingredienteRepository.existsByNomeIgnoreCase(item.nome())) {
                ingredienteRepository.save(new Ingrediente(item.nome(), item.unidade(),
                        new BigDecimal(item.precoCompra()), new BigDecimal(item.quantidadeCompra()), true));
                inseridos++;
            }
        }
        cargaInicialRepository.save(new CargaInicial(chave));
        return inseridos;
    }

    /**
     * Medidas de ingredientes que não existem (ex.: excluídos), com unidade incompatível
     * (ex.: unidade de compra alterada) ou com nome já cadastrado são ignoradas.
     *
     * @return quantidade de medidas inseridas, ou -1 se a carga já havia sido executada
     */
    @Transactional
    public int carregarMedidas(String chave, List<MedidaInicial> medidas) {
        if (cargaInicialRepository.existsByChave(chave)) {
            return -1;
        }
        int inseridas = 0;
        for (MedidaInicial item : medidas) {
            Ingrediente ingrediente = ingredienteRepository.findFirstByNomeIgnoreCase(item.ingrediente()).orElse(null);
            if (ingrediente != null
                    && item.unidade().isCompativelCom(ingrediente.getUnidadeMedida())
                    && !medidaCaseiraRepository.existsByIngredienteIdAndNomeIgnoreCase(ingrediente.getId(),
                    item.nome())) {
                medidaCaseiraRepository.save(new MedidaCaseira(ingrediente, item.nome(),
                        new BigDecimal(item.quantidade()), item.unidade()));
                inseridas++;
            }
        }
        cargaInicialRepository.save(new CargaInicial(chave));
        return inseridas;
    }
}
