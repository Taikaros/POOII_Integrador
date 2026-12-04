package edu.unam.talleres.controller;

import edu.unam.talleres.dto.FormularioCierre;
import edu.unam.talleres.model.ConflictoDeConcurrenciaException;
import edu.unam.talleres.model.TallerException;
import edu.unam.talleres.service.CierreService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/talleres")
public class CierreController {

    private final CierreService cierres;

    public CierreController(CierreService cierres) {
        this.cierres = cierres;
    }

    @GetMapping("/cerrar")
    public String formulario(Model model) {
        Object mensaje = model.getAttribute("mensaje");
        model.addAttribute("formulario", new FormularioCierre(cierres.talleres(), "",
                null, mensaje == null ? null : mensaje.toString()));
        return "cerrar/formulario";
    }

    @PostMapping("/cerrar")
    public String confirmar(@RequestParam(required = false) String tallerId, Model model,
            RedirectAttributes redirect) {
        try {
            cierres.cerrar(taller(tallerId));
            redirect.addFlashAttribute("mensaje", "Inscripciones cerradas.");
            return "redirect:/talleres/cerrar";
        } catch (TallerException | ConflictoDeConcurrenciaException ex) {
            // UC-005 A2-A4: el mensaje de negocio vuelve a la misma pantalla.
            model.addAttribute("formulario", new FormularioCierre(cierres.talleres(),
                    tallerId == null ? "" : tallerId, ex.getMessage(), null));
            return "cerrar/formulario";
        }
    }

    private Long taller(String texto) {
        try {
            return Long.valueOf(texto.strip());
        } catch (NumberFormatException | NullPointerException ex) {
            throw new TallerException("El taller es obligatorio.");
        }
    }
}
