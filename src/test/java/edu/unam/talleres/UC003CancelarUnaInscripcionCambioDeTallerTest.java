package edu.unam.talleres;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import edu.unam.talleres.dto.FormularioCancelacion;
import edu.unam.talleres.dto.InscripcionOpcion;
import edu.unam.talleres.model.Inscripcion;
import edu.unam.talleres.model.Taller;
import edu.unam.talleres.repository.TallerRepository;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * UC-003 A1: el taller cambia entre la elección y la confirmación, así que la
 * cancelación no puede confirmarse. La prueba conserva el servicio, el
 * controlador y la base reales y solo intercala, dentro de la transacción de la
 * cancelación, el movimiento que desactualiza el taller (ADR-003).
 */
@SpringBootTest
@AutoConfigureMockMvc
class UC003CancelarUnaInscripcionCambioDeTallerTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private EntityManager em;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PlatformTransactionManager transacciones;

    @Autowired
    private Clock reloj;

    @MockitoBean
    private TallerRepository talleres;

    private Long tallerId;

    private Long inscripcionId;

    @BeforeEach
    void preparar() {
        new TransactionTemplate(transacciones).executeWithoutResult(estado -> {
            LocalDate hoy = LocalDate.now(reloj);
            Taller taller = new Taller("Taller de cerámica", hoy, hoy.plusDays(7), hoy.plusDays(10), 20);
            em.persist(taller);
            Inscripcion inscripcion = new Inscripcion(taller, "Ana Pérez", "30111222");
            em.persist(inscripcion);
            tallerId = taller.getId();
            inscripcionId = inscripcion.getId();
        });

        // El repositorio real carga el taller con bloqueo optimista; después de
        // leerlo, otra transacción lo modifica y deja la versión desactualizada.
        when(talleres.buscarParaInscribir(eq(tallerId))).thenAnswer(invocacion -> {
            Taller taller = em.find(Taller.class, tallerId, LockModeType.OPTIMISTIC_FORCE_INCREMENT);
            new TransactionTemplate(transacciones,
                    new DefaultTransactionDefinition(TransactionDefinition.PROPAGATION_REQUIRES_NEW))
                    .executeWithoutResult(estado -> jdbc.update(
                            "update taller set version = version + 1 where id = ?", tallerId));
            return Optional.ofNullable(taller);
        });
    }

    @AfterEach
    void limpiar() {
        jdbc.update("delete from inscripcion");
        jdbc.update("delete from taller");
    }

    @Test
    @UseCase(id = "UC-003", scenario = "A1: La inscripción ya no está vigente", businessRules = { "BR-001" })
    void siElTallerCambioMuestraElMensajeYNoCancela() throws Exception {
        mvc.perform(post("/inscripciones/cancelar")
                        .param("inscripcionId", inscripcionId.toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("cancelar/formulario"))
                .andExpect(model().attribute("formulario",
                        new FormularioCancelacion(
                                List.of(new InscripcionOpcion(inscripcionId, "Taller de cerámica",
                                        "Ana Pérez", "30111222")),
                                inscripcionId.toString(), "La inscripción ya no está vigente.", null)));

        assertThat(jdbc.queryForObject("select estado from inscripcion where id = ?", String.class,
                inscripcionId)).isEqualTo(Inscripcion.VIGENTE.name());
    }
}
