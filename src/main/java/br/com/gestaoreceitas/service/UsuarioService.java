package br.com.gestaoreceitas.service;

import br.com.gestaoreceitas.dto.CadastroUsuarioForm;
import br.com.gestaoreceitas.exception.RecursoDuplicadoException;
import br.com.gestaoreceitas.exception.RegraNegocioException;
import br.com.gestaoreceitas.model.Perfil;
import br.com.gestaoreceitas.model.Usuario;
import br.com.gestaoreceitas.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

/** Regras de cadastro de usuários. */
@Service
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Cadastro público: sempre cria um usuário com perfil USUARIO.
     * Não há como escolher ADMIN por este caminho.
     */
    @Transactional
    public Usuario cadastrarUsuario(CadastroUsuarioForm form) {
        if (!form.isSenhasConferem()) {
            throw new RegraNegocioException("As senhas não conferem.");
        }
        return criar(form.getNome(), form.getEmail(), form.getSenha(), Perfil.USUARIO);
    }

    /**
     * Cria o primeiro administrador. Usado pela tela de primeiro acesso
     * (PrimeiroAcessoController) e, opcionalmente, pela inicialização com
     * variáveis de ambiente (AdminInicialConfig). Recusa se já houver um ADMIN.
     * {@code synchronized} evita que dois envios simultâneos criem dois administradores.
     */
    @Transactional
    public synchronized Usuario criarAdministradorInicial(String nome, String email, String senha) {
        if (usuarioRepository.existsByPerfil(Perfil.ADMIN)) {
            throw new RegraNegocioException("Já existe um administrador cadastrado.");
        }
        return criar(nome, email, senha, Perfil.ADMIN);
    }

    @Transactional(readOnly = true)
    public boolean existeAdministrador() {
        return usuarioRepository.existsByPerfil(Perfil.ADMIN);
    }

    /** Todos os usuários, em ordem alfabética (usado na área administrativa). */
    @Transactional(readOnly = true)
    public List<Usuario> listar() {
        return usuarioRepository.findAllByOrderByNomeAsc();
    }

    @Transactional(readOnly = true)
    public Usuario buscarPorEmail(String email) {
        return usuarioRepository.findByEmailIgnoreCase(normalizarEmail(email))
                .orElseThrow(() -> new RegraNegocioException("Usuário não encontrado."));
    }

    private Usuario criar(String nome, String email, String senha, Perfil perfil) {
        String emailNormalizado = normalizarEmail(email);
        if (usuarioRepository.existsByEmailIgnoreCase(emailNormalizado)) {
            throw new RecursoDuplicadoException("email", "Já existe um usuário com este e-mail.");
        }
        String senhaHash = passwordEncoder.encode(senha);
        Usuario usuario = new Usuario(nome.trim(), emailNormalizado, senhaHash, perfil);
        return usuarioRepository.save(usuario);
    }

    private static String normalizarEmail(String email) {
        return email == null ? null : email.trim().toLowerCase(Locale.ROOT);
    }
}
