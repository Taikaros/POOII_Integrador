package edu.unam.talleres.model;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.lang.reflect.Field;
import java.time.LocalDate;

import edu.unam.talleres.UseCase;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

class TallerTest {

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = { "   ", "\t" })
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void rechazaNombreNuloOVacio(String nombre) {
        assertThatThrownBy(() -> new Taller(nombre, fechaFutura(), 10))
                .isInstanceOf(TallerException.class)
                .hasMessage("El nombre es obligatorio.");
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void rechazaFechaNula() {
        assertThatThrownBy(() -> new Taller("Taller de cerámica", null, 10))
                .isInstanceOf(TallerException.class)
                .hasMessage("La fecha es obligatoria.");
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void rechazaFechaIgualAOAnteriorAHoy() {
        assertThatThrownBy(() -> new Taller("Taller de cerámica", LocalDate.now(), 10))
                .isInstanceOf(TallerException.class)
                .hasMessage("La fecha debe ser posterior a la fecha actual.");

        assertThatThrownBy(() -> new Taller("Taller de cerámica", LocalDate.now().minusDays(1), 10))
                .isInstanceOf(TallerException.class)
                .hasMessage("La fecha debe ser posterior a la fecha actual.");
    }

    @ParameterizedTest
    @ValueSource(ints = { Integer.MIN_VALUE, -1, 0, 101, Integer.MAX_VALUE })
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001", "BR-002" })
    void rechazaCupoFueraDeRango(int cupo) {
        assertThatThrownBy(() -> new Taller("Taller de cerámica", fechaFutura(), cupo))
                .isInstanceOf(TallerException.class)
                .hasMessage("El cupo debe ser un número entero mayor que cero y menor o igual a cien.");
    }

    @ParameterizedTest
    @ValueSource(ints = { 1, 100 })
    @UseCase(id = "UC-001", businessRules = { "BR-002", "BR-003" })
    void aceptaCupoEnLosLimites(int cupo) {
        Taller taller = new Taller("Taller de cerámica", fechaFutura(), cupo);

        assertThat(taller.inscribir("Ana Pérez", "30111222", cupo - 1, false)).isNotNull();
        assertThatThrownBy(() -> taller.inscribir("Beto Gómez", "30222333", cupo, false))
                .isInstanceOf(InscripcionException.class)
                .hasMessage("El taller ya no tiene lugar.");
    }

    @Test
    @UseCase(id = "UC-002", businessRules = { "BR-004" })
    void inscribirConCupoDisponibleDevuelveUnaInscripcionVigente() {
        Taller taller = new Taller("Taller de cerámica", fechaFutura(), 2);

        Inscripcion inscripcion = taller.inscribir(" Ana Pérez ", " 30111222 ", 1, false);

        assertThat(inscripcion.getTaller()).isSameAs(taller);
        assertThat(inscripcion.getNombre()).isEqualTo("Ana Pérez");
        assertThat(inscripcion.getDocumento()).isEqualTo("30111222");
        assertThat(estado(inscripcion)).isEqualTo(Inscripcion.VIGENTE);
    }

    @ParameterizedTest
    @ValueSource(ints = { 1, 2 })
    @UseCase(id = "UC-002", scenario = "A2: Cupo completo", businessRules = { "BR-002" })
    void rechazaInscripcionCuandoElCupoEstaLleno(int vigentes) {
        Taller taller = new Taller("Taller de cerámica", fechaFutura(), 1);

        assertThatThrownBy(() -> taller.inscribir("Carla Díaz", "30333444", vigentes, false))
                .isInstanceOf(InscripcionException.class)
                .hasMessage("El taller ya no tiene lugar.");
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A3: Documento ya inscripto", businessRules = { "BR-003" })
    void rechazaDocumentoDuplicadoVigente() {
        Taller taller = new Taller("Taller de cerámica", fechaFutura(), 10);

        assertThatThrownBy(() -> taller.inscribir("Ana P.", "30111222", 0, true))
                .isInstanceOf(InscripcionException.class)
                .hasMessage("La persona ya está inscripta en el taller.");
    }

    @Test
    @UseCase(id = "UC-002", businessRules = { "BR-003" })
    void permiteReinscripcionCuandoLaAnteriorFueCancelada() {
        Taller taller = new Taller("Taller de cerámica", fechaFutura(), 10);
        Inscripcion anterior = new Inscripcion(taller, "Ana Pérez", "30111222");
        anterior.cancelar();

        // UC-002 BR-003: el servicio informa duplicado solo si existe una inscripción vigente.
        boolean duplicadoVigente = Inscripcion.VIGENTE.equals(estado(anterior));
        assertThat(duplicadoVigente).isFalse();

        Inscripcion nueva = taller.inscribir("Ana Pérez", "30111222", 0, duplicadoVigente);

        assertThat(nueva.getTaller()).isSameAs(taller);
        assertThat(nueva.getDocumento()).isEqualTo("30111222");
        assertThat(estado(nueva)).isEqualTo(Inscripcion.VIGENTE);
    }

    private static LocalDate fechaFutura() {
        return LocalDate.now().plusDays(7);
    }

    private static Object estado(Inscripcion inscripcion) {
        try {
            Field campo = Inscripcion.class.getDeclaredField("estado");
            campo.setAccessible(true);
            return campo.get(inscripcion);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError("No se pudo leer el estado de la inscripción.", e);
        }
    }
}
