package edu.unam.talleres;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.Clock;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Map;

import edu.unam.talleres.dto.FormularioAltaTaller;
import edu.unam.talleres.model.Inscripcion;
import edu.unam.talleres.model.Taller;
import edu.unam.talleres.repository.TallerRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class UC001DarDeAltaUnTallerTest {

    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("dd/MM/uuuu");

    @Autowired
    private MockMvc mvc;

    @Autowired
    private TallerRepository talleres;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private Clock reloj;

    @Test
    @UseCase(id = "UC-001", businessRules = { "BR-001", "BR-002", "BR-003", "BR-004" })
    void daDeAltaUnTallerYLoConfirma() throws Exception {
        LocalDate limite = limite();
        LocalDate inicio = inicio();

        mvc.perform(post("/talleres")
                        .param("nombre", "Taller de cerámica")
                        .param("fechaLimite", texto(limite))
                        .param("fechaInicio", texto(inicio))
                        .param("cupo", "20"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/talleres/nuevo"))
                .andExpect(flash().attribute("mensaje", "Taller dado de alta."));

        assertThat(talleres.count()).isEqualTo(1);
        Map<String, Object> fila = jdbc.queryForMap(
                "select nombre, fecha_alta, fecha_limite, fecha_inicio, cupo from taller");
        assertThat(fila.get("nombre")).isEqualTo("Taller de cerámica");
        // ADR-009: la fecha de alta la calcula el servicio con el reloj inyectado.
        assertThat(aFecha(fila.get("fecha_alta"))).isEqualTo(LocalDate.now(reloj));
        assertThat(aFecha(fila.get("fecha_limite"))).isEqualTo(limite);
        assertThat(aFecha(fila.get("fecha_inicio"))).isEqualTo(inicio);
        assertThat(((Number) fila.get("cupo")).intValue()).isEqualTo(20);
    }

    @Test
    @UseCase(id = "UC-001", businessRules = { "BR-003" })
    void elTallerNaceAbiertoYPuedeRecibirInscripciones() throws Exception {
        mvc.perform(post("/talleres")
                        .param("nombre", "Taller de cerámica")
                        .param("fechaLimite", texto(limite()))
                        .param("fechaInicio", texto(inicio()))
                        .param("cupo", "20"))
                .andExpect(redirectedUrl("/talleres/nuevo"));

        Taller taller = talleres.findAll().getFirst();
        assertThat(taller.estaAbierta(LocalDate.now(reloj))).isTrue();
        Inscripcion inscripcion = taller.inscribir("Ana Pérez", "30111222", 0, false, LocalDate.now(reloj));

        assertThat(inscripcion).isNotNull();
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void sinNombreMuestraElMensajeYNoCreaElTaller() throws Exception {
        LocalDate hoy = LocalDate.now(reloj);
        talleres.save(new Taller("Taller existente", hoy, hoy.plusDays(3), hoy.plusDays(5), 5));
        String limite = texto(limite());
        String inicio = texto(inicio());

        mvc.perform(post("/talleres")
                        .param("nombre", "   ")
                        .param("fechaLimite", limite)
                        .param("fechaInicio", inicio)
                        .param("cupo", "10"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        new FormularioAltaTaller("   ", limite, inicio, "10",
                                "El nombre es obligatorio.", null)));

        assertThat(talleres.count()).isEqualTo(1);
        assertThat(talleres.findAll().getFirst().getNombre()).isEqualTo("Taller existente");
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void sinFechaLimiteMuestraElMensajeYNoCreaElTaller() throws Exception {
        String inicio = texto(inicio());

        mvc.perform(post("/talleres")
                        .param("nombre", "Taller de cerámica")
                        .param("fechaLimite", "")
                        .param("fechaInicio", inicio)
                        .param("cupo", "10"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        new FormularioAltaTaller("Taller de cerámica", "", inicio, "10",
                                "La fecha límite de inscripción se carga con formato dd/mm/aaaa.", null)));

        assertThat(talleres.count()).isZero();
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void sinFechaDeInicioMuestraElMensajeYNoCreaElTaller() throws Exception {
        String limite = texto(limite());

        mvc.perform(post("/talleres")
                        .param("nombre", "Taller de cerámica")
                        .param("fechaLimite", limite)
                        .param("fechaInicio", "")
                        .param("cupo", "10"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        new FormularioAltaTaller("Taller de cerámica", limite, "", "10",
                                "La fecha de inicio se carga con formato dd/mm/aaaa.", null)));

        assertThat(talleres.count()).isZero();
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void fechaConFormatoInvalidoMuestraElMensajeYNoCreaElTaller() throws Exception {
        String limite = "31/02/2027";

        mvc.perform(post("/talleres")
                        .param("nombre", "Taller de cerámica")
                        .param("fechaLimite", limite)
                        .param("fechaInicio", texto(inicio()))
                        .param("cupo", "10"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        new FormularioAltaTaller("Taller de cerámica", limite, texto(inicio()), "10",
                                "La fecha límite de inscripción se carga con formato dd/mm/aaaa.", null)));

        assertThat(talleres.count()).isZero();
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-004" })
    void fechaLimiteNoPosteriorAFechaDeAltaMuestraElMensajeYNoCreaElTaller() throws Exception {
        String limite = texto(LocalDate.now(reloj));

        mvc.perform(post("/talleres")
                        .param("nombre", "Taller de cerámica")
                        .param("fechaLimite", limite)
                        .param("fechaInicio", texto(inicio()))
                        .param("cupo", "10"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        new FormularioAltaTaller("Taller de cerámica", limite, texto(inicio()), "10",
                                "La fecha límite de inscripción debe ser posterior a la fecha de alta.", null)));

        assertThat(talleres.count()).isZero();
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-004" })
    void fechaDeInicioAnteriorAFechaLimiteMuestraElMensajeYNoCreaElTaller() throws Exception {
        LocalDate limite = limite();
        String inicio = texto(limite.minusDays(2));

        mvc.perform(post("/talleres")
                        .param("nombre", "Taller de cerámica")
                        .param("fechaLimite", texto(limite))
                        .param("fechaInicio", inicio)
                        .param("cupo", "10"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        new FormularioAltaTaller("Taller de cerámica", texto(limite), inicio, "10",
                                "La fecha de inicio debe ser posterior o igual a la fecha límite de inscripción.",
                                null)));

        assertThat(talleres.count()).isZero();
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-002" })
    void cupoNoEnteroMuestraElMensajeYNoCreaElTaller() throws Exception {
        String limite = texto(limite());

        mvc.perform(post("/talleres")
                        .param("nombre", "Taller de cerámica")
                        .param("fechaLimite", limite)
                        .param("fechaInicio", texto(inicio()))
                        .param("cupo", "diez"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        new FormularioAltaTaller("Taller de cerámica", limite, texto(inicio()), "diez",
                                "El cupo debe ser un número entero mayor que cero y menor o igual a cien.", null)));

        assertThat(talleres.count()).isZero();
    }

    @ParameterizedTest
    @ValueSource(strings = { "0", "101" })
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-002" })
    void cupoFueraDeRangoMuestraElMensajeYNoCreaElTaller(String cupo) throws Exception {
        String limite = texto(limite());

        mvc.perform(post("/talleres")
                        .param("nombre", "Taller de cerámica")
                        .param("fechaLimite", limite)
                        .param("fechaInicio", texto(inicio()))
                        .param("cupo", cupo))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        new FormularioAltaTaller("Taller de cerámica", limite, texto(inicio()), cupo,
                                "El cupo debe ser un número entero mayor que cero y menor o igual a cien.", null)));

        assertThat(talleres.count()).isZero();
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A2: El bedel abandona el alta")
    void abandonarElAltaNoPersisteNada() throws Exception {
        mvc.perform(get("/talleres/nuevo"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario", FormularioAltaTaller.vacio()));

        assertThat(talleres.count()).isZero();
    }

    private LocalDate limite() {
        return LocalDate.now(reloj).plusDays(7);
    }

    private LocalDate inicio() {
        return LocalDate.now(reloj).plusDays(10);
    }

    private static String texto(LocalDate fecha) {
        return fecha.format(FORMATO_FECHA);
    }

    private static LocalDate aFecha(Object valor) {
        return valor instanceof LocalDate local ? local : ((java.sql.Date) valor).toLocalDate();
    }
}
