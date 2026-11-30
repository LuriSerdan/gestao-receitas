package br.com.gestaoreceitas.controller;

import br.com.gestaoreceitas.dto.CadastroUsuarioForm;
import br.com.gestaoreceitas.exception.RecursoDuplicadoException;
import br.com.gestaoreceitas.exception.RegraNegocioException;
import br.com.gestaoreceitas.service.UsuarioService;
import jakarta.validation.Valid;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;

/**
 * Tela de primeiro acesso: cria o primeiro administrador pela interface,
 * sem credenciais em código ou em variáveis de ambiente.
 *
 * Só funciona enquanto NÃO existir nenhum administrador. Depois disso,
 * qualquer acesso a /primeiro-acesso é redirecionado para o login, e o
 * service recusa criar outro administrador por este caminho.
 */
@Controller
@RequestMapping("/primeiro-acesso")
public class PrimeiroAcessoController {

    private static final String FORMULARIO = "auth/primeiro-acesso";
    private static final String JA_CONFIGURADO = "redirect:/login?adminConfigurado";

    private final UsuarioService usuarioService;

    public PrimeiroAcessoController(UsuarioService usuarioService) {
        this.usuarioService = usuarioService;
    }

    @GetMapping
    public String formulario(Model model) {
        if (usuarioService.existeAdministrador()) {
            return JA_CONFIGURADO;
        }
        model.addAttribute("form", new CadastroUsuarioForm());
        return FORMULARIO;
    }

    @PostMapping
    public String criarAdministrador(@Valid @ModelAttribute("form") CadastroUsuarioForm form,
                                     BindingResult resultado) {
        if (usuarioService.existeAdministrador()) {
            return JA_CONFIGURADO;
        }
        if (resultado.hasErrors()) {
            return FORMULARIO;
        }
        try {
            usuarioService.criarAdministradorInicial(form.getNome(), form.getEmail(), form.getSenha());
        } catch (RecursoDuplicadoException e) {
            resultado.rejectValue(e.getCampo(), "duplicado", e.getMessage());
            return FORMULARIO;
        } catch (RegraNegocioException e) {
            // outro administrador foi criado entre a verificação e o salvamento
            return JA_CONFIGURADO;
        }
        return "redirect:/login?adminCriado";
    }
}
