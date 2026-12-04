package edu.unam.talleres;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doAnswer;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import edu.unam.talleres.dto.FormularioCierre;
import edu.unam.talleres.dto.TallerOpcion;
import edu.unam.talleres.model.EstadoTaller;
import edu.unam.talleres.model.Taller;
import edu.unam.talleres.repository.TallerRepository;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.DefaultTransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * UC-005 A3: el taller cambia entre la elección y la confirmación. La prueba
 * conserva el servicio, el controlador, el repositorio y la base reales y solo
 * intercala, dentro de la transacción del cierre, el movimiento que desactualiza
 * la versión del taller. El repositorio real traduce el conflicto optimista con
 * la misma semántica que en producción (ADR-008, ADR-010).
 */
@SpringBootTest
@AutoConfigureMockMvc
class UC005CerrarLaInscripcionDeUnTallerCambioDeTallerTest {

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

    @MockitoSpyBean
    private TallerRepository talleres;

    private Long tallerId;

    @BeforeEach
    void preparar() {
        tallerId = new TransactionTemplate(transacciones).execute(estado -> {
            LocalDate hoy = LocalDate.now(reloj);
            Taller taller = new Taller("Taller de cerámica", hoy, hoy.plusDays(7), hoy.plusDays(10), 20);
            em.persist(taller);
            return taller.getId();
        });

        // El repositorio real carga el taller con bloqueo optimista; después de
        // leerlo, otra transacción lo modifica y deja la versión desactualizada.
        doAnswer(invocacion -> {
            Taller taller = em.find(Taller.class, tallerId);
            new TransactionTemplate(transacciones,
                    new DefaultTransactionDefinition(TransactionDefinition.PROPAGATION_REQUIRES_NEW))
                    .executeWithoutResult(estado -> jdbc.update(
                            "update taller set version = version + 1 where id = ?", tallerId));
            return Optional.ofNullable(taller);
        }).when(talleres).buscarParaCerrar(eq(tallerId));
    }

    @AfterEach
    void limpiar() {
        jdbc.update("delete from inscripcion");
        jdbc.update("delete from taller");
    }

    @Test
    @UseCase(id = "UC-005", scenario = "A3: El taller cambió durante la confirmación")
    void siElTallerCambioMuestraElMensajeYNoCierra() throws Exception {
        mvc.perform(post("/talleres/cerrar")
                        .param("tallerId", tallerId.toString()))
                .andExpect(status().isOk())
                .andExpect(view().name("cerrar/formulario"))
                .andExpect(model().attribute("formulario",
                        new FormularioCierre(
                                List.of(new TallerOpcion(tallerId, "Taller de cerámica")),
                                tallerId.toString(),
                                "El taller cambió y las inscripciones no se cerraron.", null)));

        assertThat(jdbc.queryForObject("select estado from taller where id = ?",
                String.class, tallerId)).isEqualTo(EstadoTaller.ABIERTO.name());
    }
}
