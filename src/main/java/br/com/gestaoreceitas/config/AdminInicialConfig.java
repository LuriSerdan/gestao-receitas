package br.com.gestaoreceitas.config;

import br.com.gestaoreceitas.exception.RecursoDuplicadoException;
import br.com.gestaoreceitas.service.UsuarioService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Cria o primeiro administrador na inicialização, de forma controlada.
 *
 * - Os dados vêm das variáveis de ambiente ADMIN_EMAIL, ADMIN_SENHA e ADMIN_NOME
 *   (opcional). Não há senha fixa no código.
 * - Só age se ainda NÃO existir nenhum administrador; depois disso as variáveis
 *   são ignoradas e podem (devem) ser removidas.
 * - A senha nunca é escrita no log.
 */
@Component
public class AdminInicialConfig implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminInicialConfig.class);
    private static final int TAMANHO_MINIMO_SENHA = 8;
    private static final int TAMANHO_MAXIMO_SENHA = 72;

    private final UsuarioService usuarioService;
    private final String email;
    private final String senha;
    private final String nome;

    public AdminInicialConfig(UsuarioService usuarioService,
                              @Value("${app.admin.email:}") String email,
                              @Value("${app.admin.senha:}") String senha,
                              @Value("${app.admin.nome:Administrador}") String nome) {
        this.usuarioService = usuarioService;
        this.email = email;
        this.senha = senha;
        this.nome = nome;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (usuarioService.existeAdministrador()) {
            if (!senha.isBlank()) {
                log.info("Já existe um administrador. A variável ADMIN_SENHA foi ignorada e pode ser removida.");
            }
            return;
        }

        if (email.isBlank() || senha.isBlank()) {
            log.warn("Nenhum administrador cadastrado. Para criar o primeiro, defina as variáveis de ambiente "
                    + "ADMIN_EMAIL e ADMIN_SENHA (e opcionalmente ADMIN_NOME) e reinicie a aplicação.");
            return;
        }

        if (senha.length() < TAMANHO_MINIMO_SENHA || senha.length() > TAMANHO_MAXIMO_SENHA) {
            log.warn("ADMIN_SENHA deve ter entre {} e {} caracteres. Administrador não criado.",
                    TAMANHO_MINIMO_SENHA, TAMANHO_MAXIMO_SENHA);
            return;
        }

        try {
            usuarioService.criarAdministradorInicial(nome, email, senha);
            log.info("Administrador inicial criado com o e-mail {}. Remova a variável ADMIN_SENHA.", email);
        } catch (RecursoDuplicadoException e) {
            log.warn("Não foi possível criar o administrador: o e-mail {} já pertence a um usuário comum.", email);
        }
    }
}
