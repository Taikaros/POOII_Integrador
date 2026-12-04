package edu.unam.talleres;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import edu.unam.talleres.model.ConflictoDeConcurrenciaException;
import edu.unam.talleres.model.Inscripcion;
import edu.unam.talleres.model.Taller;
import edu.unam.talleres.service.InscripcionService;
import jakarta.persistence.EntityManager;
import org.hibernate.Interceptor;
import org.hibernate.cfg.AvailableSettings;
import org.hibernate.type.Type;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.hibernate.autoconfigure.HibernatePropertiesCustomizer;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * UC-002 A4 con dos hilos reales (ADR-008): dos bedeles confirman una
 * inscripción sobre el mismo taller. Ambos leen la misma versión; el que
 * confirma primero gana y el otro recibe la excepción de dominio al confirmar
 * sobre datos desactualizados. No se reemplaza ningún repositorio: solo se
 * sincroniza la carga del taller para que las dos transacciones convivan y el
 * turno del que pierde para que el choque no dependa de los tiempos.
 */
@SpringBootTest
@Import(UC002InscribirUnParticipanteConcurrenteTest.Configuracion.class)
class UC002InscribirUnParticipanteConcurrenteTest {

    private static final String GANADOR = "ganador-UC002";

    private static final String PERDEDOR = "perdedor-UC002";

    @Autowired
    private InscripcionService servicio;

    @Autowired
    private EntityManager em;

    @Autowired
    private JdbcTemplate jdbc;

    @Autowired
    private PlatformTransactionManager transacciones;

    @Autowired
    private BarreraDeCarga barrera;

    @Autowired
    private Clock reloj;

    @BeforeEach
    @AfterEach
    void limpiar() {
        barrera.liberar();
        jdbc.update("delete from inscripcion");
        jdbc.update("delete from taller");
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A4: El taller cambió durante la confirmación")
    void dosInscripcionesSimultaneasSoloConfirmanUna() throws Exception {
        Long tallerId = crearTaller(20);
        barrera.esperarDosCargas();

        ExecutorService hilos = Executors.newFixedThreadPool(2);
        try {
            CyclicBarrier salida = new CyclicBarrier(2);
            Future<String> ganador = hilos.submit(
                    inscribir(tallerId, GANADOR, "Ana Pérez", "30111222", salida));
            Future<String> perdedor = hilos.submit(
                    inscribir(tallerId, PERDEDOR, "Beto Gómez", "30222333", salida));

            assertThat(ganador.get(15, TimeUnit.SECONDS)).isEqualTo("inscripto");
            // Con las dos lecturas hechas, el perdedor recién confirma cuando el
            // ganador ya confirmó sobre la misma versión.
            barrera.dejarPasarAlPerdedor();
            assertThat(perdedor.get(15, TimeUnit.SECONDS)).isEqualTo("conflicto");
        } finally {
            barrera.dejarPasarAlPerdedor();
            hilos.shutdownNow();
        }

        assertThat(barrera.cargasSincronizadas()).isEqualTo(2);
        assertThat(jdbc.queryForObject("select count(*) from inscripcion where estado = ?",
                Integer.class, Inscripcion.VIGENTE.name())).isEqualTo(1);
    }

    private Callable<String> inscribir(Long tallerId, String hilo, String nombre, String documento,
            CyclicBarrier salida) {
        return () -> {
            Thread.currentThread().setName(hilo);
            salida.await(10, TimeUnit.SECONDS);
            try {
                servicio.inscribir(tallerId, nombre, documento);
                return "inscripto";
            } catch (ConflictoDeConcurrenciaException ex) {
                return "conflicto";
            }
        };
    }

    private Long crearTaller(int cupo) {
        return new TransactionTemplate(transacciones).execute(estado -> {
            LocalDate hoy = LocalDate.now(reloj);
            Taller taller = new Taller("Taller de cerámica", hoy, hoy.plusDays(7), hoy.plusDays(10), cupo);
            em.persist(taller);
            return taller.getId();
        });
    }

    @TestConfiguration
    static class Configuracion {

        @Bean
        BarreraDeCarga barreraDeCarga() {
            return new BarreraDeCarga();
        }

        @Bean
        HibernatePropertiesCustomizer barreraEnHibernate(BarreraDeCarga barrera) {
            return propiedades -> propiedades.put(AvailableSettings.INTERCEPTOR, barrera);
        }
    }

    /**
     * Interceptor de Hibernate que retiene la carga del taller hasta que las dos
     * transacciones lo leyeron y después deja pasar al perdedor. Así la versión
     * desactualizada es determinista y no depende de la planificación de hilos.
     */
    static class BarreraDeCarga implements Interceptor {

        private final AtomicInteger pendientes = new AtomicInteger();

        private final AtomicInteger sincronizadas = new AtomicInteger();

        private volatile CyclicBarrier cargas;

        private volatile CountDownLatch turnoDelPerdedor = new CountDownLatch(0);

        void esperarDosCargas() {
            sincronizadas.set(0);
            pendientes.set(2);
            cargas = new CyclicBarrier(2);
            turnoDelPerdedor = new CountDownLatch(1);
        }

        void dejarPasarAlPerdedor() {
            turnoDelPerdedor.countDown();
        }

        void liberar() {
            cargas = null;
            pendientes.set(0);
            dejarPasarAlPerdedor();
        }

        int cargasSincronizadas() {
            return sincronizadas.get();
        }

        @Override
        public boolean onLoad(Object entidad, Object id, Object[] estado, String[] propiedades,
                Type[] tipos) {
            CyclicBarrier actual = cargas;
            boolean esUnaDeLasDosCargas = entidad instanceof Taller && actual != null
                    && pendientes.getAndUpdate(restantes -> restantes > 0 ? restantes - 1 : 0) > 0;
            if (esUnaDeLasDosCargas) {
                try {
                    actual.await(10, TimeUnit.SECONDS);
                    sincronizadas.incrementAndGet();
                    if (PERDEDOR.equals(Thread.currentThread().getName())) {
                        turnoDelPerdedor.await(10, TimeUnit.SECONDS);
                    }
                } catch (Exception ex) {
                    throw new IllegalStateException("Las cargas concurrentes no se sincronizaron.", ex);
                }
            }
            return false;
        }
    }
}
