package br.com.gestaoreceitas.security;

import br.com.gestaoreceitas.model.Perfil;
import br.com.gestaoreceitas.model.Usuario;
import br.com.gestaoreceitas.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Tela de primeiro acesso: cria o primeiro administrador pela interface
 * e deixa de funcionar assim que existe um administrador.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class PrimeiroAcessoIntegracaoTest {

    private static final String SENHA = "SenhaForte123";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void bancoSemUsuarios() {
        // desfeito ao final de cada teste (@Transactional)
        usuarioRepository.deleteAll();
    }

    @Test
    @DisplayName("sem administrador, o login mostra o link de primeiro acesso")
    void loginMostraLinkSemAdministrador() throws Exception {
        mvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("/primeiro-acesso")));
    }

    @Test
    @DisplayName("com administrador, o login não mostra o link")
    void loginEscondeLinkComAdministrador() throws Exception {
        criarAdministrador();

        mvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(not(containsString("/primeiro-acesso"))));
    }

    @Test
    @DisplayName("cria o administrador com senha em BCrypt e permite o login")
    void criaAdministradorEPermiteLogin() throws Exception {
        mvc.perform(get("/primeiro-acesso"))
                .andExpect(status().isOk())
                .andExpect(view().name("auth/primeiro-acesso"));

        mvc.perform(formulario("Admin@Receitas.com").with(csrf()))
                .andExpect(redirectedUrl("/login?adminCriado"));

        Usuario admin = usuarioRepository.findByEmailIgnoreCase("admin@receitas.com").orElseThrow();
        assertThat(admin.getPerfil()).isEqualTo(Perfil.ADMIN);
        assertThat(admin.getSenhaHash()).startsWith("$2").isNotEqualTo(SENHA);

        mvc.perform(formLogin("/login").userParameter("email").passwordParam("senha")
                        .user("admin@receitas.com").password(SENHA))
                .andExpect(authenticated().withRoles("ADMIN"));
    }

    @Test
    @DisplayName("depois que existe um administrador, a tela redireciona e não cria outro")
    void naoCriaSegundoAdministrador() throws Exception {
        criarAdministrador();

        mvc.perform(get("/primeiro-acesso"))
                .andExpect(redirectedUrl("/login?adminConfigurado"));

        mvc.perform(formulario("invasor@teste.com").with(csrf()))
                .andExpect(redirectedUrl("/login?adminConfigurado"));

        assertThat(usuarioRepository.existsByEmailIgnoreCase("invasor@teste.com")).isFalse();
    }

    @Test
    @DisplayName("dados inválidos voltam ao formulário com as mensagens")
    void validaOsDados() throws Exception {
        mvc.perform(post("/primeiro-acesso").with(csrf())
                        .param("nome", "")
                        .param("email", "invalido")
                        .param("senha", "curta")
                        .param("confirmacaoSenha", "outra"))
                .andExpect(status().isOk())
                .andExpect(view().name("auth/primeiro-acesso"))
                .andExpect(model().attributeHasFieldErrors("form", "nome", "email", "senha", "senhasConferem"));

        assertThat(usuarioRepository.existsByPerfil(Perfil.ADMIN)).isFalse();
    }

    @Test
    @DisplayName("e-mail que já pertence a um usuário comum é recusado")
    void emailDeUsuarioComum() throws Exception {
        usuarioRepository.save(new Usuario("Maria", "maria@teste.com", passwordEncoder.encode(SENHA), Perfil.USUARIO));

        mvc.perform(formulario("maria@teste.com").with(csrf()))
                .andExpect(status().isOk())
                .andExpect(model().attributeHasFieldErrors("form", "email"));

        assertThat(usuarioRepository.existsByPerfil(Perfil.ADMIN)).isFalse();
    }

    @Test
    @DisplayName("envio sem token CSRF é rejeitado")
    void semCsrf() throws Exception {
        mvc.perform(formulario("admin@receitas.com"))
                .andExpect(status().isForbidden());

        assertThat(usuarioRepository.existsByPerfil(Perfil.ADMIN)).isFalse();
    }

    private MockHttpServletRequestBuilder formulario(String email) {
        return post("/primeiro-acesso")
                .param("nome", "Administrador")
                .param("email", email)
                .param("senha", SENHA)
                .param("confirmacaoSenha", SENHA);
    }

    private void criarAdministrador() {
        usuarioRepository.save(new Usuario("Admin", "admin@existente.com", passwordEncoder.encode(SENHA), Perfil.ADMIN));
    }
}
