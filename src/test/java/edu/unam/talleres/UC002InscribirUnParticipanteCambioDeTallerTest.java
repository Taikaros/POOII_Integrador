package edu.unam.talleres;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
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

import edu.unam.talleres.dto.FormularioInscripcion;
import edu.unam.talleres.dto.TallerOpcion;
import edu.unam.talleres.model.EstadoTaller;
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
 * UC-002 A4: el taller cambia entre la elección y la confirmación. La prueba
 * conserva el servicio, el controlador y la base reales y solo intercala, dentro
 * de la transacción de la inscripción, el movimiento que desactualiza el taller.
 */
@SpringBootTest
@AutoConfigureMockMvc
class UC002InscribirUnParticipanteCambioDeTallerTest {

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
        when(talleres.buscarParaInscribir(eq(tallerId))).thenAnswer(invocacion -> {
            Taller taller = em.find(Taller.class, tallerId, LockModeType.OPTIMISTIC_FORCE_INCREMENT);
            new TransactionTemplate(transacciones,
                    new DefaultTransactionDefinition(TransactionDefinition.PROPAGATION_REQUIRES_NEW))
                    .executeWithoutResult(estado -> jdbc.update(
                            "update taller set version = version + 1 where id = ?", tallerId));
            return Optional.ofNullable(taller);
        });
        // ADR-013 b): el formulario de error vuelve a ofrecer los talleres abiertos.
        when(talleres.buscarAbiertos(eq(EstadoTaller.ABIERTO), any(LocalDate.class)))
                .thenAnswer(invocacion -> em
                        .createQuery("""
                                select t from Taller t
                                where t.estado = :estado
                                  and t.fechaLimite >= :hoy
                                order by t.id asc
                                """, Taller.class)
                        .setParameter("estado", EstadoTaller.ABIERTO)
                        .setParameter("hoy", invocacion.getArgument(1))
                        .getResultList());
    }

    @AfterEach
    void limpiar() {
        jdbc.update("delete from inscripcion");
        jdbc.update("delete from taller");
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A4: El taller cambió durante la confirmación")
    void siElTallerCambioMuestraElMensajeYNoInscribe() throws Exception {
        mvc.perform(post("/inscripciones")
                        .param("tallerId", tallerId.toString())
                        .param("nombre", "Ana Pérez")
                        .param("documento", "30111222"))
                .andExpect(status().isOk())
                .andExpect(view().name("inscribir/formulario"))
                .andExpect(model().attribute("formulario",
                        new FormularioInscripcion(
                                List.of(new TallerOpcion(tallerId, "Taller de cerámica")),
                                tallerId.toString(), "Ana Pérez", "30111222",
                                "El taller cambió y la inscripción no quedó hecha.", null)));

        assertThat(jdbc.queryForObject("select count(*) from inscripcion", Integer.class)).isZero();
    }
}
