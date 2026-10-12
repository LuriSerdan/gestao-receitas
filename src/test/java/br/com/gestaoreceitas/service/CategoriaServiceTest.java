package br.com.gestaoreceitas.service;

import br.com.gestaoreceitas.dto.CategoriaRequest;
import br.com.gestaoreceitas.exception.ConflitoException;
import br.com.gestaoreceitas.exception.RecursoDuplicadoException;
import br.com.gestaoreceitas.exception.RecursoNaoEncontradoException;
import br.com.gestaoreceitas.model.Categoria;
import br.com.gestaoreceitas.repository.CategoriaRepository;
import br.com.gestaoreceitas.repository.ReceitaRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Testes unitários (Mockito) das regras de categorias. */
@ExtendWith(MockitoExtension.class)
class CategoriaServiceTest {

    @Mock
    private CategoriaRepository categoriaRepository;

    @Mock
    private ReceitaRepository receitaRepository;

    @InjectMocks
    private CategoriaService categoriaService;

    @Test
    void criaCategoriaComNomeNormalizado() {
        when(categoriaRepository.existsByNomeIgnoreCase("Comida de boteco")).thenReturn(false);
        when(categoriaRepository.save(any(Categoria.class))).thenAnswer(invocacao -> invocacao.getArgument(0));

        Categoria criada = categoriaService.criar(new CategoriaRequest("  Comida   de boteco ", "  "));

        assertThat(criada.getNome()).isEqualTo("Comida de boteco");
        assertThat(criada.getDescricao()).isNull();
    }

    @Test
    void naoCriaCategoriaComNomeDuplicado() {
        when(categoriaRepository.existsByNomeIgnoreCase("Massas")).thenReturn(true);

        assertThatThrownBy(() -> categoriaService.criar(new CategoriaRequest("Massas", null)))
                .isInstanceOf(RecursoDuplicadoException.class);
        verify(categoriaRepository, never()).save(any());
    }

    @Test
    void atualizarMantendoOProprioNomeEPermitido() {
        Categoria massas = new Categoria("Massas", null);
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(massas));
        when(categoriaRepository.existsByNomeIgnoreCaseAndIdNot("Massas", 1L)).thenReturn(false);

        Categoria atualizada = categoriaService.atualizar(1L, new CategoriaRequest("Massas", "Nova descrição"));

        assertThat(atualizada.getDescricao()).isEqualTo("Nova descrição");
    }

    @Test
    void naoExcluiCategoriaComReceitas() {
        when(categoriaRepository.findById(1L)).thenReturn(Optional.of(new Categoria("Massas", null)));
        when(receitaRepository.countByCategoriaId(1L)).thenReturn(3L);

        assertThatThrownBy(() -> categoriaService.excluir(1L))
                .isInstanceOf(ConflitoException.class)
                .hasMessageContaining("3 receita(s)");
        verify(categoriaRepository, never()).delete(any());
    }

    @Test
    void excluiCategoriaSemReceitas() {
        Categoria bebidas = new Categoria("Bebidas", null);
        when(categoriaRepository.findById(2L)).thenReturn(Optional.of(bebidas));
        when(receitaRepository.countByCategoriaId(2L)).thenReturn(0L);

        categoriaService.excluir(2L);

        verify(categoriaRepository).delete(bebidas);
    }

    @Test
    void categoriaInexistenteGeraNaoEncontrado() {
        when(categoriaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoriaService.buscarPorId(99L))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }
}
