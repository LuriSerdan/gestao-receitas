package br.com.gestaoreceitas.security;

import br.com.gestaoreceitas.model.Perfil;
import br.com.gestaoreceitas.model.Usuario;
import br.com.gestaoreceitas.repository.UsuarioRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.TestExecutionEvent;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.logout;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

/**
 * Testes de integração da segurança: login, logout, cadastro e autorização.
 * Usa o banco H2 em memória (perfil "test").
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SegurancaIntegracaoTest {

    private static final String EMAIL_USUARIO = "maria@teste.com";
    private static final String EMAIL_ADMIN = "admin@teste.com";
    private static final String SENHA = "SenhaForte123";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @BeforeEach
    void prepararUsuarios() {
        usuarioRepository.deleteAll();
        usuarioRepository.save(new Usuario("Maria", EMAIL_USUARIO, passwordEncoder.encode(SENHA), Perfil.USUARIO));
        usuarioRepository.save(new Usuario("Admin", EMAIL_ADMIN, passwordEncoder.encode(SENHA), Perfil.ADMIN));
    }

    @Nested
    @DisplayName("Login e logout")
    class LoginLogout {

        @Test
        @DisplayName("login válido autentica e redireciona para a página inicial")
        void loginValido() throws Exception {
            mvc.perform(formLogin("/login").userParameter("email").passwordParam("senha")
                            .user(EMAIL_USUARIO).password(SENHA))
                    .andExpect(authenticated().withUsername(EMAIL_USUARIO).withRoles("USUARIO"))
                    .andExpect(redirectedUrl("/"));
        }

        @Test
        @DisplayName("e-mail é aceito sem diferenciar maiúsculas")
        void loginComEmailEmMaiusculas() throws Exception {
            mvc.perform(formLogin("/login").userParameter("email").passwordParam("senha")
                            .user("MARIA@TESTE.COM").password(SENHA))
                    .andExpect(authenticated());
        }

        @Test
        @DisplayName("senha inválida não autentica e volta ao login com erro")
        void senhaInvalida() throws Exception {
            mvc.perform(formLogin("/login").userParameter("email").passwordParam("senha")
                            .user(EMAIL_USUARIO).password("senhaErrada"))
                    .andExpect(unauthenticated())
                    .andExpect(redirectedUrl("/login?erro"));
        }

        @Test
        @DisplayName("usuário inexistente recebe a mesma resposta de senha inválida")
        void usuarioInexistente() throws Exception {
            mvc.perform(formLogin("/login").userParameter("email").passwordParam("senha")
                            .user("ninguem@teste.com").password(SENHA))
                    .andExpect(unauthenticated())
                    .andExpect(redirectedUrl("/login?erro"));
        }

        @Test
        @DisplayName("usuário desativado não consegue entrar")
        void usuarioDesativado() throws Exception {
            Usuario maria = usuarioRepository.findByEmailIgnoreCase(EMAIL_USUARIO).orElseThrow();
            maria.setAtivo(false);
            usuarioRepository.save(maria);

            mvc.perform(formLogin("/login").userParameter("email").passwordParam("senha")
                            .user(EMAIL_USUARIO).password(SENHA))
                    .andExpect(unauthenticated())
                    .andExpect(redirectedUrl("/login?erro"));
        }

        @Test
        @DisplayName("login sem token CSRF é rejeitado")
        void loginSemCsrf() throws Exception {
            mvc.perform(post("/login").param("email", EMAIL_USUARIO).param("senha", SENHA))
                    .andExpect(status().isForbidden())
                    .andExpect(unauthenticated());
        }

        @Test
        @WithUserDetails(value = EMAIL_USUARIO, setupBefore = TestExecutionEvent.TEST_EXECUTION)
        @DisplayName("logout encerra a sessão e volta ao login")
        void logoutEncerraSessao() throws Exception {
            mvc.perform(logout("/logout"))
                    .andExpect(unauthenticated())
                    .andExpect(redirectedUrl("/login?logout"));
        }
    }

    @Nested
    @DisplayName("Acesso não autenticado")
    class AcessoNaoAutenticado {

        @Test
        @DisplayName("página privada redireciona para o login")
        void paginaPrivadaRedirecionaParaLogin() throws Exception {
            mvc.perform(get("/"))
                    .andExpect(status().is3xxRedirection())
                    .andExpect(redirectedUrlPattern("**/login"));
        }

        @Test
        @DisplayName("API privada responde 401 em JSON")
        void apiPrivadaResponde401() throws Exception {
            mvc.perform(get("/api/auth/me"))
                    .andExpect(status().isUnauthorized())
                    .andExpect(jsonPath("$.status").value(401));
        }

        @Test
        @DisplayName("telas de login e cadastro são públicas")
        void telasPublicas() throws Exception {
            mvc.perform(get("/login")).andExpect(status().isOk()).andExpect(view().name("auth/login"));
            mvc.perform(get("/cadastro")).andExpect(status().isOk()).andExpect(view().name("auth/cadastro"));
        }
    }

    @Nested
    @DisplayName("Autorização")
    class Autorizacao {

        @Test
        @WithUserDetails(value = EMAIL_USUARIO, setupBefore = TestExecutionEvent.TEST_EXECUTION)
        @DisplayName("usuário autenticado acessa a página inicial")
        void usuarioAcessaHome() throws Exception {
            mvc.perform(get("/")).andExpect(status().isOk()).andExpect(view().name("dashboard"));
        }

        @Test
        @WithUserDetails(value = EMAIL_USUARIO, setupBefore = TestExecutionEvent.TEST_EXECUTION)
        @DisplayName("API devolve o usuário logado sem expor a senha")
        void apiDevolveUsuarioSemSenha() throws Exception {
            mvc.perform(get("/api/auth/me"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.email").value(EMAIL_USUARIO))
                    .andExpect(jsonPath("$.perfil").value("USUARIO"))
                    .andExpect(jsonPath("$.senhaHash").doesNotExist())
                    .andExpect(jsonPath("$.senha").doesNotExist());
        }

        @Test
        @WithUserDetails(value = EMAIL_USUARIO, setupBefore = TestExecutionEvent.TEST_EXECUTION)
        @DisplayName("usuário comum não acessa a área administrativa")
        void usuarioComumNaoAcessaAdmin() throws Exception {
            mvc.perform(get("/admin/usuarios")).andExpect(status().isForbidden());
            mvc.perform(get("/api/admin/usuarios"))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.status").value(403));
        }

        @Test
        @WithUserDetails(value = EMAIL_ADMIN, setupBefore = TestExecutionEvent.TEST_EXECUTION)
        @DisplayName("administrador passa pela regra de autorização da área administrativa")
        void adminPassaPelaAutorizacao() throws Exception {
            // Ainda não existe página em /admin; o importante é não ser 403.
            mvc.perform(get("/api/admin/usuarios")).andExpect(status().isNotFound());
        }

        @Test
        @WithUserDetails(value = EMAIL_ADMIN, setupBefore = TestExecutionEvent.TEST_EXECUTION)
        @DisplayName("administrador vê a lista de usuários, sem senhas")
        void adminVeListaDeUsuarios() throws Exception {
            mvc.perform(get("/admin/usuarios"))
                    .andExpect(status().isOk())
                    .andExpect(view().name("admin/usuarios"))
                    .andExpect(content().string(containsString(EMAIL_USUARIO)))
                    .andExpect(content().string(containsString("Administração")))
                    .andExpect(content().string(not(containsString("$2a$"))));
        }

        @Test
        @WithUserDetails(value = EMAIL_USUARIO, setupBefore = TestExecutionEvent.TEST_EXECUTION)
        @DisplayName("usuário comum não vê o menu de administração")
        void usuarioComumNaoVeMenuAdmin() throws Exception {
            mvc.perform(get("/"))
                    .andExpect(status().isOk())
                    .andExpect(content().string(not(containsString("/admin/usuarios"))));
        }
    }

    @Nested
    @DisplayName("Cadastro público")
    class CadastroPublico {

        @Test
        @DisplayName("cria usuário comum com senha em BCrypt, mesmo se tentarem enviar perfil ADMIN")
        void cadastroCriaUsuarioComum() throws Exception {
            mvc.perform(post("/cadastro").with(csrf())
                            .param("nome", "João")
                            .param("email", "Joao@Teste.com")
                            .param("senha", "OutraSenha123")
                            .param("confirmacaoSenha", "OutraSenha123")
                            .param("perfil", "ADMIN"))
                    .andExpect(redirectedUrl("/login?cadastrado"));

            Usuario joao = usuarioRepository.findByEmailIgnoreCase("joao@teste.com").orElseThrow();
            assertThat(joao.getEmail()).isEqualTo("joao@teste.com");
            assertThat(joao.getPerfil()).isEqualTo(Perfil.USUARIO);
            assertThat(joao.getSenhaHash()).startsWith("$2").isNotEqualTo("OutraSenha123");
            assertThat(passwordEncoder.matches("OutraSenha123", joao.getSenhaHash())).isTrue();
        }

        @Test
        @DisplayName("e-mail já cadastrado mostra erro no formulário")
        void emailDuplicado() throws Exception {
            mvc.perform(post("/cadastro").with(csrf())
                            .param("nome", "Outra Maria")
                            .param("email", EMAIL_USUARIO)
                            .param("senha", "OutraSenha123")
                            .param("confirmacaoSenha", "OutraSenha123"))
                    .andExpect(status().isOk())
                    .andExpect(view().name("auth/cadastro"))
                    .andExpect(model().attributeHasFieldErrors("form", "email"));
        }

        @Test
        @DisplayName("senhas diferentes e senha curta são recusadas")
        void validacoesDeSenha() throws Exception {
            mvc.perform(post("/cadastro").with(csrf())
                            .param("nome", "Ana")
                            .param("email", "ana@teste.com")
                            .param("senha", "curta")
                            .param("confirmacaoSenha", "diferente"))
                    .andExpect(status().isOk())
                    .andExpect(model().attributeHasFieldErrors("form", "senha", "senhasConferem"));

            assertThat(usuarioRepository.existsByEmailIgnoreCase("ana@teste.com")).isFalse();
        }

        @Test
        @DisplayName("cadastro sem token CSRF é rejeitado")
        void cadastroSemCsrf() throws Exception {
            mvc.perform(post("/cadastro")
                            .param("nome", "Ana")
                            .param("email", "ana@teste.com")
                            .param("senha", "OutraSenha123")
                            .param("confirmacaoSenha", "OutraSenha123"))
                    .andExpect(status().isForbidden());

            assertThat(usuarioRepository.existsByEmailIgnoreCase("ana@teste.com")).isFalse();
        }

        @Test
        @DisplayName("API de cadastro valida os dados e responde 400 em JSON")
        void apiCadastroInvalido() throws Exception {
            mvc.perform(post("/api/auth/cadastro").with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"nome\":\"\",\"email\":\"invalido\",\"senha\":\"123\",\"confirmacaoSenha\":\"123\"}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.campos.nome").exists())
                    .andExpect(jsonPath("$.campos.email").exists())
                    .andExpect(jsonPath("$.campos.senha").exists());
        }

        @Test
        @DisplayName("API de cadastro com e-mail duplicado responde 409")
        void apiCadastroDuplicado() throws Exception {
            mvc.perform(post("/api/auth/cadastro").with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"nome\":\"Maria\",\"email\":\"" + EMAIL_USUARIO
                                    + "\",\"senha\":\"SenhaForte123\",\"confirmacaoSenha\":\"SenhaForte123\"}"))
                    .andExpect(status().isConflict());
        }
    }
}
