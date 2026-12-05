package edu.unam.talleres.controller;

import java.net.URI;
import java.time.LocalDate;
import java.util.Optional;

import edu.unam.talleres.dto.ConsultaFormulario;
import edu.unam.talleres.dto.ConsultaResultado;
import edu.unam.talleres.service.ConsultaService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/talleres")
public class ConsultaController {

    private final ConsultaService consultas;

    public ConsultaController(ConsultaService consultas) {
        this.consultas = consultas;
    }

    @GetMapping("")
    public String consultar(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate desde,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate hasta,
            @RequestParam(required = false) Long tallerId,
            @RequestParam(defaultValue = "0") int page,
            Model model) {
        ConsultaFormulario formulario = consultas.listado(desde, hasta, tallerId, page);
        if (tallerId != null && formulario.error() == null) {
            Optional<ConsultaResultado> resultado = consultas.consulta(tallerId);
            if (resultado.isEmpty()) {
                // UC-004 A3: el taller elegido ya no existe; se vuelve al listado sin tocar datos.
                return "redirect:/talleres";
            }
            formulario = formulario.conResultado(resultado.get());
        }
        model.addAttribute("formulario", formulario);
        return "consultar/inscriptos";
    }

    @GetMapping("/{id}/inscriptos.csv")
    public ResponseEntity<byte[]> exportar(@PathVariable Long id) {
        Optional<byte[]> csv = consultas.exportar(id);
        if (csv.isEmpty()) {
            // UC-004 A3 / ADR-012: si el taller no existe se vuelve al listado.
            return ResponseEntity.status(HttpStatus.FOUND)
                    .location(URI.create("/talleres"))
                    .<byte[]>build();
        }
        // UC-004 BR-007: nombre y tipo del archivo descargable.
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, "text/csv; charset=UTF-8")
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"inscriptos-" + id + ".csv\"")
                .body(csv.get());
    }
}
