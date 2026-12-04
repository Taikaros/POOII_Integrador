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

    private static final LocalDate HOY = LocalDate.of(2026, 12, 3);

    private static final LocalDate LIMITE = HOY.plusDays(7);

    private static final LocalDate INICIO = HOY.plusDays(10);

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = { "   ", "\t" })
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void rechazaNombreNuloOVacio(String nombre) {
        assertThatThrownBy(() -> new Taller(nombre, HOY, LIMITE, INICIO, 10))
                .isInstanceOf(TallerException.class)
                .hasMessage("El nombre es obligatorio.");
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void rechazaFechaDeAltaNula() {
        assertThatThrownBy(() -> new Taller("Taller de cerámica", null, LIMITE, INICIO, 10))
                .isInstanceOf(TallerException.class)
                .hasMessage("La fecha de alta es obligatoria.");
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void rechazaFechaLimiteNula() {
        assertThatThrownBy(() -> new Taller("Taller de cerámica", HOY, null, INICIO, 10))
                .isInstanceOf(TallerException.class)
                .hasMessage("La fecha límite de inscripción es obligatoria.");
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001" })
    void rechazaFechaDeInicioNula() {
        assertThatThrownBy(() -> new Taller("Taller de cerámica", HOY, LIMITE, null, 10))
                .isInstanceOf(TallerException.class)
                .hasMessage("La fecha de inicio es obligatoria.");
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-004" })
    void rechazaFechaLimiteIgualOAnteriorAFechaDeAlta() {
        assertThatThrownBy(() -> new Taller("Taller de cerámica", HOY, HOY, INICIO, 10))
                .isInstanceOf(TallerException.class)
                .hasMessage("La fecha límite de inscripción debe ser posterior a la fecha de alta.");

        LocalDate limiteAnterior = HOY.minusDays(1);
        assertThatThrownBy(() -> new Taller("Taller de cerámica", HOY, limiteAnterior, INICIO, 10))
                .isInstanceOf(TallerException.class)
                .hasMessage("La fecha límite de inscripción debe ser posterior a la fecha de alta.");
    }

    @Test
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-004" })
    void rechazaFechaDeInicioAnteriorAFechaLimite() {
        LocalDate inicioAnterior = LIMITE.minusDays(1);
        assertThatThrownBy(() -> new Taller("Taller de cerámica", HOY, LIMITE, inicioAnterior, 10))
                .isInstanceOf(TallerException.class)
                .hasMessage("La fecha de inicio debe ser posterior o igual a la fecha límite de inscripción.");
    }

    @Test
    @UseCase(id = "UC-001", businessRules = { "BR-004" })
    void aceptaFechaLimiteIgualAFechaDeInicio() {
        Taller taller = new Taller("Taller de cerámica", HOY, LIMITE, LIMITE, 10);

        assertThat(taller.getFechaLimite()).isEqualTo(taller.getFechaInicio());
    }

    @ParameterizedTest
    @ValueSource(ints = { Integer.MIN_VALUE, -1, 0, 101, Integer.MAX_VALUE })
    @UseCase(id = "UC-001", scenario = "A1: Datos faltantes o inválidos", businessRules = { "BR-001", "BR-002" })
    void rechazaCupoFueraDeRango(int cupo) {
        assertThatThrownBy(() -> taller(cupo))
                .isInstanceOf(TallerException.class)
                .hasMessage("El cupo debe ser un número entero mayor que cero y menor o igual a cien.");
    }

    @ParameterizedTest
    @ValueSource(ints = { 1, 100 })
    @UseCase(id = "UC-001", businessRules = { "BR-002", "BR-003" })
    void aceptaCupoEnLosLimites(int cupo) {
        Taller taller = taller(cupo);

        assertThat(taller.inscribir("Ana Pérez", "30111222", cupo - 1, false, HOY)).isNotNull();
        assertThatThrownBy(() -> taller.inscribir("Beto Gómez", "30222333", cupo, false, HOY))
                .isInstanceOf(InscripcionException.class)
                .hasMessage("El taller ya no tiene lugar.");
    }

    @Test
    @UseCase(id = "UC-002", businessRules = { "BR-004" })
    void inscribirConCupoDisponibleDevuelveUnaInscripcionVigente() {
        Taller taller = taller(2);

        Inscripcion inscripcion = taller.inscribir(" Ana Pérez ", " 30111222 ", 1, false, HOY);

        assertThat(inscripcion.getTaller()).isSameAs(taller);
        assertThat(inscripcion.getNombre()).isEqualTo("Ana Pérez");
        assertThat(inscripcion.getDocumento()).isEqualTo("30111222");
        assertThat(estado(inscripcion)).isEqualTo(Inscripcion.VIGENTE);
    }

    @ParameterizedTest
    @ValueSource(ints = { 1, 2 })
    @UseCase(id = "UC-002", scenario = "A2: Cupo completo", businessRules = { "BR-002" })
    void rechazaInscripcionCuandoElCupoEstaLleno(int vigentes) {
        Taller taller = taller(1);

        assertThatThrownBy(() -> taller.inscribir("Carla Díaz", "30333444", vigentes, false, HOY))
                .isInstanceOf(InscripcionException.class)
                .hasMessage("El taller ya no tiene lugar.");
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A3: Documento ya inscripto", businessRules = { "BR-003" })
    void rechazaDocumentoDuplicadoVigente() {
        Taller taller = taller(10);

        assertThatThrownBy(() -> taller.inscribir("Ana P.", "30111222", 0, true, HOY))
                .isInstanceOf(InscripcionException.class)
                .hasMessage("La persona ya está inscripta en el taller.");
    }

    @Test
    @UseCase(id = "UC-002", businessRules = { "BR-003" })
    void permiteReinscripcionCuandoLaAnteriorFueCancelada() {
        Taller taller = taller(10);
        Inscripcion anterior = new Inscripcion(taller, "Ana Pérez", "30111222");
        anterior.cancelar();

        // UC-002 BR-003: el servicio informa duplicado solo si existe una inscripción vigente.
        boolean duplicadoVigente = Inscripcion.VIGENTE.equals(estado(anterior));
        assertThat(duplicadoVigente).isFalse();

        Inscripcion nueva = taller.inscribir("Ana Pérez", "30111222", 0, duplicadoVigente, HOY);

        assertThat(nueva.getTaller()).isSameAs(taller);
        assertThat(nueva.getDocumento()).isEqualTo("30111222");
        assertThat(estado(nueva)).isEqualTo(Inscripcion.VIGENTE);
    }

    @Test
    @UseCase(id = "UC-002", businessRules = { "BR-005" })
    void permiteInscribirElUltimoDiaDelPlazo() {
        Taller taller = taller(10);

        assertThat(taller.inscribir("Ana Pérez", "30111222", 0, false, LIMITE)).isNotNull();
    }

    @Test
    @UseCase(id = "UC-002", scenario = "A6: Plazo de inscripción vencido", businessRules = { "BR-005" })
    void rechazaInscripcionDespuesDeLaFechaLimite() {
        Taller taller = taller(10);

        LocalDate fueraDePlazo = LIMITE.plusDays(1);
        assertThatThrownBy(() -> taller.inscribir("Ana Pérez", "30111222", 0, false, fueraDePlazo))
                .isInstanceOf(InscripcionException.class)
                .hasMessage("El plazo de inscripción del taller ya venció.");
    }

    @Test
    @UseCase(id = "UC-002", businessRules = { "BR-006" })
    void estaAbiertaHastaLaFechaLimiteInclusive() {
        Taller taller = taller(10);

        assertThat(taller.estaAbierta(HOY)).isTrue();
        assertThat(taller.estaAbierta(LIMITE)).isTrue();
        assertThat(taller.estaAbierta(LIMITE.plusDays(1))).isFalse();
        assertThat(taller.estaAbierta(null)).isFalse();
    }

    private static Taller taller(int cupo) {
        return new Taller("Taller de cerámica", HOY, LIMITE, INICIO, cupo);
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
