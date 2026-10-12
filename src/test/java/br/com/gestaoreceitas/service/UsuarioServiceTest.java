package br.com.gestaoreceitas.service;

import br.com.gestaoreceitas.dto.CadastroUsuarioForm;
import br.com.gestaoreceitas.exception.RecursoDuplicadoException;
import br.com.gestaoreceitas.exception.RegraNegocioException;
import br.com.gestaoreceitas.model.Perfil;
import br.com.gestaoreceitas.model.Usuario;
import br.com.gestaoreceitas.repository.UsuarioRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Testes unitários (Mockito) das regras de cadastro de usuários. */
@ExtendWith(MockitoExtension.class)
class UsuarioServiceTest {

    @Mock
    private UsuarioRepository usuarioRepository;

    @Mock
    private PasswordEncoder passwordEncoder;

    @InjectMocks
    private UsuarioService usuarioService;

    @Test
    void cadastroPublicoCriaUsuarioComumComSenhaCodificada() {
        when(usuarioRepository.existsByEmailIgnoreCase("maria@teste.com")).thenReturn(false);
        when(passwordEncoder.encode("SenhaForte123")).thenReturn("$2a$10$hashSimulado");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocacao -> invocacao.getArgument(0));

        Usuario criado = usuarioService.cadastrarUsuario(form(" Maria ", " Maria@Teste.com ", "SenhaForte123"));

        assertThat(criado.getNome()).isEqualTo("Maria");
        assertThat(criado.getEmail()).isEqualTo("maria@teste.com");
        assertThat(criado.getPerfil()).isEqualTo(Perfil.USUARIO);
        assertThat(criado.getSenhaHash()).isEqualTo("$2a$10$hashSimulado");
    }

    @Test
    void cadastroComEmailExistenteLancaConflito() {
        when(usuarioRepository.existsByEmailIgnoreCase("maria@teste.com")).thenReturn(true);

        assertThatThrownBy(() -> usuarioService.cadastrarUsuario(form("Maria", "maria@teste.com", "SenhaForte123")))
                .isInstanceOf(RecursoDuplicadoException.class);
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void cadastroComSenhasDiferentesERecusado() {
        CadastroUsuarioForm form = form("Maria", "maria@teste.com", "SenhaForte123");
        form.setConfirmacaoSenha("OutraSenha123");

        assertThatThrownBy(() -> usuarioService.cadastrarUsuario(form))
                .isInstanceOf(RegraNegocioException.class);
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void naoCriaSegundoAdministrador() {
        when(usuarioRepository.existsByPerfil(Perfil.ADMIN)).thenReturn(true);

        assertThatThrownBy(() -> usuarioService.criarAdministradorInicial("Admin", "admin@teste.com", "SenhaForte123"))
                .isInstanceOf(RegraNegocioException.class);
        verify(usuarioRepository, never()).save(any());
    }

    @Test
    void criaAdministradorInicialQuandoNaoExiste() {
        when(usuarioRepository.existsByPerfil(Perfil.ADMIN)).thenReturn(false);
        when(usuarioRepository.existsByEmailIgnoreCase("admin@teste.com")).thenReturn(false);
        when(passwordEncoder.encode("SenhaForte123")).thenReturn("$2a$10$hashSimulado");
        when(usuarioRepository.save(any(Usuario.class))).thenAnswer(invocacao -> invocacao.getArgument(0));

        Usuario admin = usuarioService.criarAdministradorInicial("Admin", "admin@teste.com", "SenhaForte123");

        assertThat(admin.getPerfil()).isEqualTo(Perfil.ADMIN);
    }

    private static CadastroUsuarioForm form(String nome, String email, String senha) {
        CadastroUsuarioForm form = new CadastroUsuarioForm();
        form.setNome(nome);
        form.setEmail(email);
        form.setSenha(senha);
        form.setConfirmacaoSenha(senha);
        return form;
    }
}
