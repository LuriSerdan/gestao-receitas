package br.com.gestaoreceitas.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Configuração de segurança.
 *
 * Estratégia: sessão HTTP (cookie JSESSIONID), adequada a Thymeleaf e formulários.
 * - Login por formulário em /login (campos "email" e "senha").
 * - Logout por POST em /logout (com token CSRF).
 * - CSRF ATIVO em toda a aplicação, inclusive na API: o Thymeleaf insere o token
 *   nos formulários automaticamente; clientes da API obtêm o token em GET /api/auth/csrf.
 * - Tudo exige login, exceto login, cadastro, arquivos estáticos e a página de erro.
 */
@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http,
                                                   AutenticacaoEntryPoint autenticacaoEntryPoint,
                                                   AcessoNegadoHandler acessoNegadoHandler) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        // Páginas e recursos públicos
                        .requestMatchers("/login", "/cadastro", "/error", "/error/**").permitAll()
                        // Primeiro acesso: o controller só cria o ADMIN se ainda não existir nenhum
                        .requestMatchers("/primeiro-acesso").permitAll()
                        .requestMatchers("/css/**", "/js/**", "/images/**", "/favicon.ico").permitAll()
                        // API pública: somente cadastro de usuário comum e obtenção do token CSRF
                        .requestMatchers(HttpMethod.POST, "/api/auth/cadastro").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/auth/csrf").permitAll()
                        // Área administrativa
                        .requestMatchers("/admin/**", "/api/admin/**").hasRole("ADMIN")
                        // Todo o resto exige login
                        .anyRequest().authenticated())

                .formLogin(form -> form
                        .loginPage("/login")
                        .usernameParameter("email")
                        .passwordParameter("senha")
                        .defaultSuccessUrl("/")
                        .failureUrl("/login?erro")
                        .permitAll())

                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .invalidateHttpSession(true)
                        .clearAuthentication(true)
                        .deleteCookies("JSESSIONID")
                        .permitAll())

                .sessionManagement(session -> session
                        .sessionCreationPolicy(SessionCreationPolicy.IF_REQUIRED)
                        // troca o ID da sessão no login (proteção contra fixação de sessão)
                        .sessionFixation(fixation -> fixation.changeSessionId()))

                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint(autenticacaoEntryPoint)
                        .accessDeniedHandler(acessoNegadoHandler))

                // CSRF permanece habilitado (configuração padrão do Spring Security)
                .csrf(Customizer.withDefaults());

        return http.build();
    }
}
