package edu.unam.talleres;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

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

    @Test
    @UseCase(id = "UC-001", businessRules = { "BR-001", "BR-002", "BR-003" })
    void daDeAltaUnTallerYLoConfirma() throws Exception {
        LocalDate fecha = LocalDate.now().plusDays(7);

        mvc.perform(post("/talleres")
                        .param("nombre", "Taller de cerámica")
                        .param("fecha", texto(fecha))
                        .param("cupo", "20"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/talleres/nuevo"))
                .andExpect(flash().attribute("mensaje", "Taller dado de alta."));

        assertThat(talleres.count()).isEqualTo(1);
        Map<String, Object> fila = jdbc.queryForMap("select nombre, fecha, cupo from taller");
        assertThat(fila.get("nombre")).isEqualTo("Taller de cerámica");
        assertThat(aFecha(fila.get("fecha"))).isEqualTo(fecha);
        assertThat(((Number) fila.get("cupo")).intValue()).isEqualTo(20);
    }

    @Test
    @UseCase(id = "UC-001", businessRules = { "BR-003" })
    void elTallerNaceAbiertoYPuedeRecibirInscripciones() throws Exception {
        mvc.perform(post("/talleres")
                        .param("nombre", "Taller de cerámica")
                        .param("fecha", texto(LocalDate.now().plusDays(7)))
                        .param("cupo", "20"))
                .andExpect(redirectedUrl("/talleres/nuevo"));

        Taller taller = talleres.findAll().getFirst();
        Inscripcion inscripcion = taller.inscribir("Ana Pérez", "30111222", 0, false);

        assertThat(inscripcion).isNotNull();
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void sinNombreMuestraElMensajeYNoCreaElTaller() throws Exception {
        talleres.save(new Taller("Taller existente", LocalDate.now().plusDays(3), 5));
        String fecha = texto(LocalDate.now().plusDays(7));

        mvc.perform(post("/talleres")
                        .param("nombre", "   ")
                        .param("fecha", fecha)
                        .param("cupo", "10"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        new FormularioAltaTaller("   ", fecha, "10", "El nombre es obligatorio.", null)));

        assertThat(talleres.count()).isEqualTo(1);
        assertThat(talleres.findAll().getFirst().getNombre()).isEqualTo("Taller existente");
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void sinFechaMuestraElMensajeYNoCreaElTaller() throws Exception {
        mvc.perform(post("/talleres")
                        .param("nombre", "Taller de cerámica")
                        .param("fecha", "")
                        .param("cupo", "10"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        new FormularioAltaTaller("Taller de cerámica", "", "10",
                                "La fecha se carga con formato dd/mm/aaaa.", null)));

        assertThat(talleres.count()).isZero();
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void fechaConFormatoInvalidoMuestraElMensajeYNoCreaElTaller() throws Exception {
        String fecha = "31/02/2027";

        mvc.perform(post("/talleres")
                        .param("nombre", "Taller de cerámica")
                        .param("fecha", fecha)
                        .param("cupo", "10"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        new FormularioAltaTaller("Taller de cerámica", fecha, "10",
                                "La fecha se carga con formato dd/mm/aaaa.", null)));

        assertThat(talleres.count()).isZero();
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void fechaNoPosteriorAHoyMuestraElMensajeYNoCreaElTaller() throws Exception {
        String fecha = texto(LocalDate.now());

        mvc.perform(post("/talleres")
                        .param("nombre", "Taller de cerámica")
                        .param("fecha", fecha)
                        .param("cupo", "10"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        new FormularioAltaTaller("Taller de cerámica", fecha, "10",
                                "La fecha debe ser posterior a la fecha actual.", null)));

        assertThat(talleres.count()).isZero();
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-002" })
    void cupoNoEnteroMuestraElMensajeYNoCreaElTaller() throws Exception {
        String fecha = texto(LocalDate.now().plusDays(7));

        mvc.perform(post("/talleres")
                        .param("nombre", "Taller de cerámica")
                        .param("fecha", fecha)
                        .param("cupo", "diez"))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        new FormularioAltaTaller("Taller de cerámica", fecha, "diez",
                                "El cupo debe ser un número entero mayor que cero y menor o igual a cien.", null)));

        assertThat(talleres.count()).isZero();
    }

    @ParameterizedTest
    @ValueSource(strings = { "0", "101" })
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-002" })
    void cupoFueraDeRangoMuestraElMensajeYNoCreaElTaller(String cupo) throws Exception {
        String fecha = texto(LocalDate.now().plusDays(7));

        mvc.perform(post("/talleres")
                        .param("nombre", "Taller de cerámica")
                        .param("fecha", fecha)
                        .param("cupo", cupo))
                .andExpect(status().isOk())
                .andExpect(view().name("alta/formulario"))
                .andExpect(model().attribute("formulario",
                        new FormularioAltaTaller("Taller de cerámica", fecha, cupo,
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

    private static String texto(LocalDate fecha) {
        return fecha.format(FORMATO_FECHA);
    }

    private static LocalDate aFecha(Object valor) {
        return valor instanceof LocalDate local ? local : ((java.sql.Date) valor).toLocalDate();
    }
}
