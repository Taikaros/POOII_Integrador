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
import java.util.List;
import java.util.Map;

import edu.unam.talleres.dto.FormularioCancelacion;
import edu.unam.talleres.dto.InscripcionOpcion;
import edu.unam.talleres.model.Inscripcion;
import edu.unam.talleres.model.Taller;
import edu.unam.talleres.repository.InscripcionRepository;
import edu.unam.talleres.repository.TallerRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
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
class UC003CancelarUnaInscripcionTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private TallerRepository talleres;

    @Autowired
    private InscripcionRepository inscripciones;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    @UseCase(id = "UC-003")
    void muestraLasInscripcionesVigentesConSuTallerNombreYDocumento() throws Exception {
        Taller ceramica = taller("Taller de cerámica", 20);
        Taller teatro = taller("Taller de teatro", 20);
        Inscripcion ana = inscripciones.save(new Inscripcion(ceramica, "Ana Pérez", "30111222"));
        Inscripcion beto = inscripciones.save(new Inscripcion(ceramica, "Beto Gómez", "30222333"));
        Inscripcion carla = inscripciones.save(new Inscripcion(teatro, "Carla Díaz", "30333444"));
        Inscripcion cancelada = new Inscripcion(teatro, "Damián Ruiz", "30444555");
        cancelada.cancelar();
        inscripciones.save(cancelada);

        MvcResult resultado = mvc.perform(get("/inscripciones/cancelar"))
                .andExpect(status().isOk())
                .andExpect(view().name("cancelar/formulario"))
                .andReturn();

        FormularioCancelacion formulario = formulario(resultado);
        assertThat(formulario.inscripciones()).containsExactly(
                new InscripcionOpcion(ana.getId(), "Taller de cerámica", "Ana Pérez", "30111222"),
                new InscripcionOpcion(beto.getId(), "Taller de cerámica", "Beto Gómez", "30222333"),
                new InscripcionOpcion(carla.getId(), "Taller de teatro", "Carla Díaz", "30333444"));
        assertThat(formulario.inscripcionId()).isEmpty();
        assertThat(formulario.error()).isNull();
        assertThat(formulario.mensaje()).isNull();
    }

    @Test
    @UseCase(id = "UC-003", businessRules = { "BR-001" })
    void cancelaLaInscripcionYLoConfirma() throws Exception {
        Taller taller = taller("Taller de cerámica", 20);
        Inscripcion inscripcion = inscripciones.save(new Inscripcion(taller, "Ana Pérez", "30111222"));

        mvc.perform(post("/inscripciones/cancelar")
                        .param("inscripcionId", inscripcion.getId().toString()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/inscripciones/cancelar"))
                .andExpect(flash().attribute("mensaje", "Inscripción cancelada."));

        assertThat(estado(inscripcion)).isEqualTo(Inscripcion.CANCELADA.name());
        assertThat(vigentes(taller)).isZero();

        MvcResult resultado = mvc.perform(get("/inscripciones/cancelar")
                        .flashAttr("mensaje", "Inscripción cancelada."))
                .andExpect(status().isOk())
                .andExpect(view().name("cancelar/formulario"))
                .andReturn();

        FormularioCancelacion formulario = formulario(resultado);
        assertThat(formulario.mensaje()).isEqualTo("Inscripción cancelada.");
        assertThat(formulario.inscripciones()).isEmpty();
    }

    @Test
    @UseCase(id = "UC-003", businessRules = { "BR-002" })
    void laInscripcionCanceladaSeConservaComoConstancia() throws Exception {
        Taller taller = taller("Taller de cerámica", 20);
        Inscripcion inscripcion = inscripciones.save(new Inscripcion(taller, "Ana Pérez", "30111222"));

        mvc.perform(post("/inscripciones/cancelar")
                        .param("inscripcionId", inscripcion.getId().toString()))
                .andExpect(redirectedUrl("/inscripciones/cancelar"));

        inscripciones.flush();
        assertThat(inscripciones.count()).isEqualTo(1);
        Map<String, Object> fila = jdbc.queryForMap(
                "select nombre, documento, estado from inscripcion where id = ?", inscripcion.getId());
        assertThat(fila.get("nombre")).isEqualTo("Ana Pérez");
        assertThat(fila.get("documento")).isEqualTo("30111222");
        assertThat(fila.get("estado")).isEqualTo(Inscripcion.CANCELADA.name());
    }

    @Test
    @UseCase(id = "UC-003", businessRules = { "BR-003" })
    void elLugarVuelveAlCupoAlCancelar() throws Exception {
        Taller taller = taller("Taller de cerámica", 1);
        Inscripcion inscripcion = inscripciones.save(new Inscripcion(taller, "Ana Pérez", "30111222"));

        mvc.perform(post("/inscripciones/cancelar")
                        .param("inscripcionId", inscripcion.getId().toString()))
                .andExpect(redirectedUrl("/inscripciones/cancelar"));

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
    @UseCase(id = "UC-003", scenario = "A1: La inscripción ya no está vigente", businessRules = { "BR-001" })
    void cancelarUnaInscripcionYaCanceladaMuestraElMensajeYNoCambiaNada() throws Exception {
        Taller taller = taller("Taller de cerámica", 20);
        Inscripcion cancelada = new Inscripcion(taller, "Ana Pérez", "30111222");
        cancelada.cancelar();
        inscripciones.save(cancelada);

        mvc.perform(post("/inscripciones/cancelar")
                        .param("inscripcionId", cancelada.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("cancelar/formulario"))
                .andExpect(model().attribute("formulario",
                        new FormularioCancelacion(List.of(), cancelada.getId().toString(),
                                "La inscripción ya no está vigente.", null)));

        assertThat(estado(cancelada)).isEqualTo(Inscripcion.CANCELADA.name());
        assertThat(vigentes(taller)).isZero();
    }

    @ParameterizedTest
    @ValueSource(strings = { "999", "no-es-un-numero", "" })
    @UseCase(id = "UC-003", scenario = "A1: La inscripción ya no está vigente", businessRules = { "BR-001" })
    void conUnaInscripcionQueNoExisteMuestraElMensajeYNoCambiaNada(String inscripcionId) throws Exception {
        Taller taller = taller("Taller de cerámica", 20);
        Inscripcion vigente = inscripciones.save(new Inscripcion(taller, "Ana Pérez", "30111222"));

        mvc.perform(post("/inscripciones/cancelar")
                        .param("inscripcionId", inscripcionId))
                .andExpect(status().isOk())
                .andExpect(view().name("cancelar/formulario"))
                .andExpect(model().attribute("formulario",
                        new FormularioCancelacion(
                                List.of(new InscripcionOpcion(vigente.getId(), "Taller de cerámica",
                                        "Ana Pérez", "30111222")),
                                inscripcionId, "La inscripción ya no está vigente.", null)));

        assertThat(estado(vigente)).isEqualTo(Inscripcion.VIGENTE.name());
        assertThat(vigentes(taller)).isEqualTo(1);
    }

    @Test
    @UseCase(id = "UC-003", scenario = "A2: El bedel abandona la cancelación")
    void abandonarLaCancelacionDescartaLaOperacion() throws Exception {
        Taller taller = taller("Taller de cerámica", 20);
        Inscripcion inscripcion = inscripciones.save(new Inscripcion(taller, "Ana Pérez", "30111222"));

        MvcResult resultado = mvc.perform(get("/inscripciones/cancelar"))
                .andExpect(status().isOk())
                .andExpect(view().name("cancelar/formulario"))
                .andReturn();

        FormularioCancelacion formulario = formulario(resultado);
        assertThat(formulario.inscripcionId()).isEmpty();
        assertThat(formulario.error()).isNull();
        assertThat(formulario.mensaje()).isNull();
        assertThat(estado(inscripcion)).isEqualTo(Inscripcion.VIGENTE.name());
        assertThat(vigentes(taller)).isEqualTo(1);
    }

    private Taller taller(String nombre, int cupo) {
        LocalDate hoy = LocalDate.now();
        return talleres.save(new Taller(nombre, hoy, hoy.plusDays(7), hoy.plusDays(10), cupo));
    }

    private long vigentes(Taller taller) {
        return inscripciones.countByTallerAndEstado(taller, Inscripcion.VIGENTE);
    }

    private String estado(Inscripcion inscripcion) {
        inscripciones.flush();
        return jdbc.queryForObject("select estado from inscripcion where id = ?", String.class,
                inscripcion.getId());
    }

    private static FormularioCancelacion formulario(MvcResult resultado) {
        return (FormularioCancelacion) resultado.getModelAndView().getModel().get("formulario");
    }
}
