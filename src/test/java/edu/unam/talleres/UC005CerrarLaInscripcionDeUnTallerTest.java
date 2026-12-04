package edu.unam.talleres;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import edu.unam.talleres.dto.FormularioCierre;
import edu.unam.talleres.dto.FormularioInscripcion;
import edu.unam.talleres.dto.TallerOpcion;
import edu.unam.talleres.model.EstadoTaller;
import edu.unam.talleres.model.Inscripcion;
import edu.unam.talleres.model.Taller;
import edu.unam.talleres.repository.InscripcionRepository;
import edu.unam.talleres.repository.TallerRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class UC005CerrarLaInscripcionDeUnTallerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private TallerRepository talleres;

    @Autowired
    private InscripcionRepository inscripciones;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private Clock reloj;

    @Test
    @UseCase(id = "UC-005", businessRules = { "BR-001" })
    void muestraSoloLosTalleresConLasInscripcionesAbiertas() throws Exception {
        Taller abierto = taller("Taller de cerámica", 20);
        tallerCerrado("Taller de teatro", 10);
        tallerVencido("Taller de música", 15);

        MvcResult resultado = mvc.perform(get("/talleres/cerrar"))
                .andExpect(status().isOk())
                .andExpect(view().name("cerrar/formulario"))
                .andReturn();

        FormularioCierre formulario = formulario(resultado);
        assertThat(formulario.talleres()).containsExactly(
                new TallerOpcion(abierto.getId(), "Taller de cerámica"));
        assertThat(formulario.tallerId()).isEmpty();
        assertThat(formulario.error()).isNull();
        assertThat(formulario.mensaje()).isNull();

        String html = html(resultado);
        assertThat(html).contains("Cerrar inscripciones", "Taller de cerámica");
        assertThat(html).doesNotContain("Taller de teatro", "Taller de música");
    }

    @Test
    @UseCase(id = "UC-005", businessRules = { "BR-001", "BR-002" })
    void cierraLasInscripcionesDelTallerYLoConfirma() throws Exception {
        Taller taller = taller("Taller de cerámica", 20);

        mvc.perform(post("/talleres/cerrar")
                        .param("tallerId", taller.getId().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/talleres/cerrar"))
                .andExpect(flash().attribute("mensaje", "Inscripciones cerradas."));

        assertThat(estado(taller)).isEqualTo(EstadoTaller.CERRADO.name());

        MvcResult resultado = mvc.perform(get("/talleres/cerrar")
                        .flashAttr("mensaje", "Inscripciones cerradas."))
                .andExpect(status().isOk())
                .andExpect(view().name("cerrar/formulario"))
                .andReturn();

        FormularioCierre formulario = formulario(resultado);
        assertThat(formulario.mensaje()).isEqualTo("Inscripciones cerradas.");
        assertThat(formulario.talleres()).isEmpty();
    }

    @Test
    @UseCase(id = "UC-005", businessRules = { "BR-001" })
    void elCierreSeAdmiteHastaLaFechaLimiteInclusive() throws Exception {
        LocalDate hoy = LocalDate.now(reloj);
        Taller taller = talleres.save(
                new Taller("Taller de cerámica", hoy.minusDays(5), hoy, hoy.plusDays(5), 20));

        mvc.perform(post("/talleres/cerrar")
                        .param("tallerId", taller.getId().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/talleres/cerrar"))
                .andExpect(flash().attribute("mensaje", "Inscripciones cerradas."));

        assertThat(estado(taller)).isEqualTo(EstadoTaller.CERRADO.name());
    }

    @Test
    @UseCase(id = "UC-005", scenario = "A2: El taller ya está cerrado", businessRules = { "BR-002" })
    void cerrarUnTallerYaCerradoMuestraElMensajeYNoCambiaNada() throws Exception {
        Taller cerrado = tallerCerrado("Taller de cerámica", 20);
        Taller abierto = taller("Taller de teatro", 10);

        mvc.perform(post("/talleres/cerrar")
                        .param("tallerId", cerrado.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("cerrar/formulario"))
                .andExpect(model().attribute("formulario",
                        new FormularioCierre(
                                List.of(new TallerOpcion(abierto.getId(), "Taller de teatro")),
                                cerrado.getId().toString(),
                                "Las inscripciones del taller ya están cerradas.", null)));

        assertThat(estado(cerrado)).isEqualTo(EstadoTaller.CERRADO.name());
        assertThat(estado(abierto)).isEqualTo(EstadoTaller.ABIERTO.name());
    }

    @Test
    @UseCase(id = "UC-005", scenario = "A1: No hay talleres con las inscripciones abiertas",
            businessRules = { "BR-001" })
    void sinTalleresAbiertosLoInforma() throws Exception {
        tallerCerrado("Taller de cerámica", 20);
        tallerVencido("Taller de teatro", 10);

        MvcResult resultado = mvc.perform(get("/talleres/cerrar"))
                .andExpect(status().isOk())
                .andExpect(view().name("cerrar/formulario"))
                .andReturn();

        FormularioCierre formulario = formulario(resultado);
        assertThat(formulario.talleres()).isEmpty();
        assertThat(formulario.error()).isNull();
        assertThat(html(resultado))
                .contains("No hay talleres con las inscripciones abiertas.");
    }

    @Test
    @UseCase(id = "UC-005", scenario = "A4: El plazo de inscripción venció", businessRules = { "BR-001" })
    void conElPlazoVencidoMuestraElMensajeYNoCierra() throws Exception {
        Taller vencido = tallerVencido("Taller de cerámica", 20);
        Taller abierto = taller("Taller de teatro", 10);

        mvc.perform(post("/talleres/cerrar")
                        .param("tallerId", vencido.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("cerrar/formulario"))
                .andExpect(model().attribute("formulario",
                        new FormularioCierre(
                                List.of(new TallerOpcion(abierto.getId(), "Taller de teatro")),
                                vencido.getId().toString(),
                                "El plazo de inscripción del taller ya venció.", null)));

        assertThat(estado(vencido)).isEqualTo(EstadoTaller.ABIERTO.name());
        assertThat(estado(abierto)).isEqualTo(EstadoTaller.ABIERTO.name());
    }

    @Test
    @UseCase(id = "UC-005", scenario = "A5: El bedel abandona el cierre")
    void abandonarElCierreNoCambiaNingunTaller() throws Exception {
        Taller ceramica = taller("Taller de cerámica", 20);
        Taller teatro = taller("Taller de teatro", 10);

        MvcResult resultado = mvc.perform(get("/talleres/cerrar"))
                .andExpect(status().isOk())
                .andExpect(view().name("cerrar/formulario"))
                .andReturn();

        FormularioCierre formulario = formulario(resultado);
        assertThat(formulario.tallerId()).isEmpty();
        assertThat(formulario.error()).isNull();
        assertThat(formulario.mensaje()).isNull();
        assertThat(formulario.talleres()).containsExactly(
                new TallerOpcion(ceramica.getId(), "Taller de cerámica"),
                new TallerOpcion(teatro.getId(), "Taller de teatro"));

        // UC-005 postcondición de fallo: ningún taller cambia de estado.
        assertThat(talleres.count()).isEqualTo(2);
        assertThat(estado(ceramica)).isEqualTo(EstadoTaller.ABIERTO.name());
        assertThat(estado(teatro)).isEqualTo(EstadoTaller.ABIERTO.name());
    }

    @Test
    @UseCase(id = "UC-005", businessRules = { "BR-003" })
    void unTallerCerradoNoRecibeInscripcionesNuevas() throws Exception {
        Taller cerrado = tallerCerrado("Taller de cerámica", 20);

        mvc.perform(post("/inscripciones")
                        .param("tallerId", cerrado.getId().toString())
                        .param("nombre", "Ana Pérez")
                        .param("documento", "30111222"))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(model().attribute("formulario",
                        new FormularioInscripcion(List.of(), cerrado.getId().toString(),
                                "Ana Pérez", "30111222",
                                "Las inscripciones del taller están cerradas.", null)));

        assertThat(inscripciones.count()).isZero();
    }

    @Test
    @UseCase(id = "UC-005", businessRules = { "BR-004" })
    void elCierreConservaLosInscriptosVigentesYLaFechaLimite() throws Exception {
        Taller taller = taller("Taller de cerámica", 20);
        Inscripcion ana = inscripciones.save(new Inscripcion(taller, "Ana Pérez", "30111222"));
        Inscripcion beto = inscripciones.save(new Inscripcion(taller, "Beto Gómez", "30222333"));
        Inscripcion cancelada = new Inscripcion(taller, "Carla Díaz", "30333444");
        cancelada.cancelar();
        inscripciones.save(cancelada);
        LocalDate fechaLimite = taller.getFechaLimite();

        mvc.perform(post("/talleres/cerrar")
                        .param("tallerId", taller.getId().toString()))
                .andExpect(redirectedUrl("/talleres/cerrar"));

        assertThat(estado(taller)).isEqualTo(EstadoTaller.CERRADO.name());
        assertThat(estadoDeInscripcion(ana)).isEqualTo(Inscripcion.VIGENTE.name());
        assertThat(estadoDeInscripcion(beto)).isEqualTo(Inscripcion.VIGENTE.name());
        assertThat(estadoDeInscripcion(cancelada)).isEqualTo(Inscripcion.CANCELADA.name());
        assertThat(inscripciones.countByTallerAndEstado(taller, Inscripcion.VIGENTE)).isEqualTo(2);

        Map<String, Object> fila = jdbc.queryForMap(
                "select fecha_limite from taller where id = ?", taller.getId());
        assertThat(((java.sql.Date) fila.get("fecha_limite")).toLocalDate()).isEqualTo(fechaLimite);
    }

    private Taller taller(String nombre, int cupo) {
        LocalDate hoy = LocalDate.now(reloj);
        return talleres.save(new Taller(nombre, hoy, hoy.plusDays(7), hoy.plusDays(10), cupo));
    }

    private Taller tallerCerrado(String nombre, int cupo) {
        Taller taller = taller(nombre, cupo);
        taller.cerrar(LocalDate.now(reloj));
        return talleres.save(taller);
    }

    private Taller tallerVencido(String nombre, int cupo) {
        LocalDate hoy = LocalDate.now(reloj);
        return talleres.save(
                new Taller(nombre, hoy.minusDays(10), hoy.minusDays(1), hoy.plusDays(5), cupo));
    }

    private String estado(Taller taller) {
        talleres.flush();
        return jdbc.queryForObject("select estado from taller where id = ?", String.class,
                taller.getId());
    }

    private String estadoDeInscripcion(Inscripcion inscripcion) {
        inscripciones.flush();
        return jdbc.queryForObject("select estado from inscripcion where id = ?", String.class,
                inscripcion.getId());
    }

    private static FormularioCierre formulario(MvcResult resultado) {
        return (FormularioCierre) resultado.getModelAndView().getModel().get("formulario");
    }

    private static String html(MvcResult resultado) throws Exception {
        return resultado.getResponse().getContentAsString(StandardCharsets.UTF_8);
    }
}
