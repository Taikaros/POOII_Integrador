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
import java.util.List;
import java.util.Map;

import edu.unam.talleres.dto.FormularioInscripcion;
import edu.unam.talleres.dto.TallerOpcion;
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
class UC002InscribirUnParticipanteTest {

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
    @UseCase(id = "UC-002", businessRules = { "BR-001", "BR-004" })
    void inscribeUnParticipanteYLoConfirma() throws Exception {
        Taller taller = taller("Taller de cerámica", 20);

        mvc.perform(post("/inscripciones")
                        .param("tallerId", taller.getId().toString())
                        .param("nombre", "Ana Pérez")
                        .param("documento", "30111222"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inscripciones/nueva"))
                .andExpect(flash().attribute("mensaje", "Participante inscripto."));

        assertThat(inscripciones.count()).isEqualTo(1);
        Map<String, Object> fila = jdbc.queryForMap(
                "select taller_id, nombre, documento, estado from inscripcion");
        assertThat(((Number) fila.get("taller_id")).longValue()).isEqualTo(taller.getId());
        assertThat(fila.get("nombre")).isEqualTo("Ana Pérez");
        assertThat(fila.get("documento")).isEqualTo("30111222");
        // UC-002 BR-004: la inscripción nace vigente.
        assertThat(fila.get("estado")).isEqualTo(Inscripcion.VIGENTE.name());
    }

    @Test
    @UseCase(id = "UC-002", businessRules = { "BR-006" })
    void elFormularioMuestraLosTalleresAbiertos() throws Exception {
        Taller primero = taller("Taller de cerámica", 20);
        Taller segundo = taller("Taller de teatro", 10);
        tallerCerrado("Taller de música", 20);

        MvcResult resultado = mvc.perform(get("/inscripciones/nueva"))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andReturn();

        FormularioInscripcion formulario = formulario(resultado);
        assertThat(formulario.talleres()).containsExactly(
                new TallerOpcion(primero.getId(), "Taller de cerámica"),
                new TallerOpcion(segundo.getId(), "Taller de teatro"));
        assertThat(formulario.nombre()).isEmpty();
        assertThat(formulario.documento()).isEmpty();
        assertThat(formulario.tallerId()).isEmpty();
        assertThat(formulario.error()).isNull();
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A6: Plazo de inscripción vencido", businessRules = { "BR-005", "BR-006" })
    void conPlazoVencidoMuestraElMensajeYNoInscribe() throws Exception {
        Taller cerrado = tallerCerrado("Taller de música", 20);

        mvc.perform(post("/inscripciones")
                        .param("tallerId", cerrado.getId().toString())
                        .param("nombre", "Ana Pérez")
                        .param("documento", "30111222"))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(model().attribute("formulario",
                        new FormularioInscripcion(List.of(), cerrado.getId().toString(), "Ana Pérez",
                                "30111222", "El plazo de inscripción del taller ya venció.", null)));

        assertThat(inscripciones.count()).isZero();
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A7: El taller tiene las inscripciones cerradas")
    void conInscripcionesCerradasMuestraElMensajeYNoInscribe() throws Exception {
        Taller cerrado = taller("Taller de cerámica", 20);
        cerrado.cerrar(LocalDate.now(reloj));
        talleres.save(cerrado);

        mvc.perform(post("/inscripciones")
                        .param("tallerId", cerrado.getId().toString())
                        .param("nombre", "Ana Pérez")
                        .param("documento", "30111222"))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(model().attribute("formulario",
                        new FormularioInscripcion(List.of(), cerrado.getId().toString(), "Ana Pérez",
                                "30111222", "Las inscripciones del taller están cerradas.", null)));

        assertThat(inscripciones.count()).isZero();
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void sinTallerMuestraElMensajeYNoInscribe() throws Exception {
        Taller taller = taller("Taller de cerámica", 20);

        mvc.perform(post("/inscripciones")
                        .param("nombre", "Ana Pérez")
                        .param("documento", "30111222"))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(model().attribute("formulario",
                        new FormularioInscripcion(opciones(taller), "", "Ana Pérez", "30111222",
                                "El taller es obligatorio.", null)));

        assertThat(inscripciones.count()).isZero();
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void conTallerInexistenteMuestraElMensajeYNoInscribe() throws Exception {
        Taller taller = taller("Taller de cerámica", 20);

        mvc.perform(post("/inscripciones")
                        .param("tallerId", "999")
                        .param("nombre", "Ana Pérez")
                        .param("documento", "30111222"))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(model().attribute("formulario",
                        new FormularioInscripcion(opciones(taller), "999", "Ana Pérez", "30111222",
                                "El taller elegido no es válido.", null)));

        assertThat(inscripciones.count()).isZero();
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void sinNombreMuestraElMensajeYNoInscribe() throws Exception {
        Taller taller = taller("Taller de cerámica", 20);

        mvc.perform(post("/inscripciones")
                        .param("tallerId", taller.getId().toString())
                        .param("nombre", "   ")
                        .param("documento", "30111222"))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(model().attribute("formulario",
                        new FormularioInscripcion(opciones(taller), taller.getId().toString(),
                                "   ", "30111222", "El nombre es obligatorio.", null)));

        assertThat(inscripciones.count()).isZero();
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void sinDocumentoMuestraElMensajeYNoInscribe() throws Exception {
        Taller taller = taller("Taller de cerámica", 20);

        mvc.perform(post("/inscripciones")
                        .param("tallerId", taller.getId().toString())
                        .param("nombre", "Ana Pérez")
                        .param("documento", ""))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(model().attribute("formulario",
                        new FormularioInscripcion(opciones(taller), taller.getId().toString(),
                                "Ana Pérez", "", "El documento es obligatorio.", null)));

        assertThat(inscripciones.count()).isZero();
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A2: Cupo completo", businessRules = { "BR-002" })
    void conCupoCompletoMuestraElMensajeYNoInscribe() throws Exception {
        Taller taller = taller("Taller de cerámica", 2);
        inscripciones.save(new Inscripcion(taller, "Ana Pérez", "30111222"));
        inscripciones.save(new Inscripcion(taller, "Beto Gómez", "30222333"));

        mvc.perform(post("/inscripciones")
                        .param("tallerId", taller.getId().toString())
                        .param("nombre", "Carla Díaz")
                        .param("documento", "30333444"))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(model().attribute("formulario",
                        new FormularioInscripcion(opciones(taller), taller.getId().toString(),
                                "Carla Díaz", "30333444", "El taller ya no tiene lugar.", null)));

        assertThat(inscripciones.count()).isEqualTo(2);
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A3: Documento ya inscripto", businessRules = { "BR-003" })
    void conDocumentoYaInscriptoMuestraElMensajeYNoInscribe() throws Exception {
        Taller taller = taller("Taller de cerámica", 20);
        inscripciones.save(new Inscripcion(taller, "Ana Pérez", "30111222"));

        mvc.perform(post("/inscripciones")
                        .param("tallerId", taller.getId().toString())
                        .param("nombre", "Ana P.")
                        .param("documento", "30111222"))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(model().attribute("formulario",
                        new FormularioInscripcion(opciones(taller), taller.getId().toString(),
                                "Ana P.", "30111222",
                                "La persona ya está inscripta en el taller.", null)));

        assertThat(inscripciones.count()).isEqualTo(1);
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A5: El bedel abandona la inscripción")
    void abandonarLaInscripcionDescartaLosDatos() throws Exception {
        taller("Taller de cerámica", 20);

        MvcResult resultado = mvc.perform(get("/inscripciones/nueva"))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andReturn();

        FormularioInscripcion formulario = formulario(resultado);
        assertThat(formulario.nombre()).isEmpty();
        assertThat(formulario.documento()).isEmpty();
        assertThat(formulario.tallerId()).isEmpty();
        assertThat(formulario.error()).isNull();
        assertThat(inscripciones.count()).isZero();
    }

    @Test
    @UseCase(id = "UC-002", businessRules = { "BR-002" })
    void unaInscripcionCanceladaLiberaUnLugar() throws Exception {
        Taller taller = taller("Taller de cerámica", 1);
        Inscripcion cancelada = new Inscripcion(taller, "Ana Pérez", "30111222");
        cancelada.cancelar();
        inscripciones.save(cancelada);

        mvc.perform(post("/inscripciones")
                        .param("tallerId", taller.getId().toString())
                        .param("nombre", "Beto Gómez")
                        .param("documento", "30222333"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inscripciones/nueva"))
                .andExpect(flash().attribute("mensaje", "Participante inscripto."));

        assertThat(inscripciones.count()).isEqualTo(2);
        assertThat(vigentes(taller)).isEqualTo(1);
    }

    @Test
    @UseCase(id = "UC-002", businessRules = { "BR-003" })
    void unDocumentoConInscripcionCanceladaPuedeVolverAInscribirse() throws Exception {
        Taller taller = taller("Taller de cerámica", 20);
        Inscripcion cancelada = new Inscripcion(taller, "Ana Pérez", "30111222");
        cancelada.cancelar();
        inscripciones.save(cancelada);

        mvc.perform(post("/inscripciones")
                        .param("tallerId", taller.getId().toString())
                        .param("nombre", "Ana Pérez")
                        .param("documento", "30111222"))
                .andExpect(status().is3xxRedirection())
                .andExpect(flash().attribute("mensaje", "Participante inscripto."));

        assertThat(vigentes(taller)).isEqualTo(1);
    }

    private Taller taller(String nombre, int cupo) {
        LocalDate hoy = LocalDate.now(reloj);
        return talleres.save(new Taller(nombre, hoy, hoy.plusDays(7), hoy.plusDays(10), cupo));
    }

    private Taller tallerCerrado(String nombre, int cupo) {
        LocalDate hoy = LocalDate.now(reloj);
        return talleres.save(new Taller(nombre, hoy.minusDays(5), hoy.minusDays(1), hoy.plusDays(1), cupo));
    }

    private static List<TallerOpcion> opciones(Taller taller) {
        return List.of(new TallerOpcion(taller.getId(), taller.getNombre()));
    }

    private long vigentes(Taller taller) {
        return inscripciones.countByTallerAndEstado(taller, Inscripcion.VIGENTE);
    }

    private static FormularioInscripcion formulario(MvcResult resultado) {
        return (FormularioInscripcion) resultado.getModelAndView().getModel().get("formulario");
    }
}
