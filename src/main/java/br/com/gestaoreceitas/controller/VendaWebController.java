package br.com.gestaoreceitas.controller;

import br.com.gestaoreceitas.dto.ReceitaResumoResponse;
import br.com.gestaoreceitas.dto.VendaRequest;
import br.com.gestaoreceitas.exception.RegraNegocioException;
import br.com.gestaoreceitas.service.Datas;
import br.com.gestaoreceitas.service.ReceitaService;
import br.com.gestaoreceitas.service.VendaService;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Vendas e faturamento real. Sem filtro, a página mostra o mês atual. */
@Controller
@RequestMapping("/vendas")
public class VendaWebController {

    private static final String FORMULARIO = "vendas/formulario";

    private final VendaService vendaService;
    private final ReceitaService receitaService;

    public VendaWebController(VendaService vendaService, ReceitaService receitaService) {
        this.vendaService = vendaService;
        this.receitaService = receitaService;
    }

    @GetMapping
    public String listar(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate inicio,
                         @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fim,
                         @RequestParam(defaultValue = "false") boolean todos, Model model) {
        if (!todos && inicio == null && fim == null) {
            inicio = Datas.hoje().withDayOfMonth(1);
            fim = Datas.hoje();
        }
        model.addAttribute("inicio", inicio);
        model.addAttribute("fim", fim);
        model.addAttribute("inicioMes", Datas.hoje().withDayOfMonth(1));
        model.addAttribute("hoje", Datas.hoje());
        try {
            model.addAttribute("resumo", vendaService.resumo(inicio, fim));
        } catch (RegraNegocioException e) {
            model.addAttribute("erroFiltro", e.getMessage());
            model.addAttribute("resumo", vendaService.resumo(null, null));
        }
        return "vendas/lista";
    }

    @GetMapping("/nova")
    public String nova(@RequestParam(required = false) Long receitaId, Model model) {
        prepararFormulario(model, new VendaRequest(receitaId, Datas.hoje(), 1, null, null));
        return FORMULARIO;
    }

    @PostMapping
    public String registrar(@Valid @ModelAttribute("venda") VendaRequest venda, BindingResult resultado,
                            Model model, RedirectAttributes redirect) {
        if (resultado.hasErrors()) {
            model.addAttribute("erro", resultado.getAllErrors().get(0).getDefaultMessage());
            prepararFormulario(model, venda);
            return FORMULARIO;
        }
        try {
            vendaService.registrar(venda);
        } catch (RegraNegocioException e) {
            model.addAttribute("erro", e.getMessage());
            prepararFormulario(model, venda);
            return FORMULARIO;
        }
        redirect.addFlashAttribute("sucesso", "Venda registrada.");
        return "redirect:/vendas";
    }

    @PostMapping("/{id}/excluir")
    public String excluir(@PathVariable Long id, RedirectAttributes redirect) {
        vendaService.excluir(id);
        redirect.addFlashAttribute("sucesso", "Venda excluída.");
        return "redirect:/vendas";
    }

    private void prepararFormulario(Model model, VendaRequest venda) {
        List<ReceitaResumoResponse> receitas = receitaService.listar(null, null).stream()
                .map(ReceitaResumoResponse::de).toList();
        Map<Long, BigDecimal> precos = new HashMap<>();
        receitas.forEach(r -> precos.put(r.id(),
                r.precoVendaSugerido().divide(BigDecimal.valueOf(r.porcoes()), 2, RoundingMode.HALF_UP)));
        model.addAttribute("venda", venda);
        model.addAttribute("receitas", receitas);
        model.addAttribute("precosSugeridos", precos);
        model.addAttribute("hoje", Datas.hoje());
    }
}
