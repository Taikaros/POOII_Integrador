# ADR-009: El reloj se inyecta y las fechas se calculan en America/Argentina/Buenos_Aires

**Estado:** Aceptada
**Fecha:** 2026-12-03

## Contexto

`Taller` llamaba a `LocalDate.now()` dentro del constructor para validar que la
fecha del taller fuera futura. Eso acoplaba el dominio al reloj del sistema y a
la zona horaria de la máquina que ejecutaba la aplicación: la misma prueba podía
pasar o fallar según el día y la zona, y no había forma de fijar «hoy» en una
prueba sin tocar el reloj global.

La Parte 4 del Integrador agrega tres fechas al taller: la fecha de alta (la
registra el sistema), la fecha límite de inscripción y la fecha de inicio. La
regla `fechaAlta < fechaLimite <= fechaInicio` y la regla «se inscribe hasta la
fecha límite inclusive» necesitan una noción de «hoy» explícita y verificable.

## Decisión

- Se define un bean `java.time.Clock` en `TalleresApplication` con la zona
  `America/Argentina/Buenos_Aires`.
- `TallerService` e `InscripcionService` reciben el `Clock` por constructor y
  obtienen «hoy» con `LocalDate.now(clock)`. Las entidades nunca llaman a
  `LocalDate.now()` ni a `Clock`.
- `Taller` recibe las tres fechas en su constructor y valida
  `fechaAlta < fechaLimite <= fechaInicio`. La fecha de alta la calcula el
  servicio, no el formulario.
- `Taller.estaAbierta(hoy)` devuelve verdadero hasta la fecha límite inclusive.
  `Taller.inscribir(..., hoy)` rechaza la inscripción cuando «hoy» supera la
  fecha límite, y UC-002 ofrece únicamente los talleres con inscripción abierta.
- Las pruebas fijan el reloj con `Clock.fixed(...)` o inyectan el bean y
  calculan los valores esperados con `LocalDate.now(clock)`.
- La migración `V003__add_fechas_taller.sql` renombra `fecha` a `fecha_inicio`,
  agrega `fecha_limite` y `fecha_alta`, completa los talleres existentes y crea
  el `CHECK` de orden. No se edita `V001` ni `V002`.

## Consecuencias

- El cálculo de fechas es determinista: no depende de la zona horaria del
  servidor ni del momento en que corre la prueba.
- La fecha de alta queda registrada automáticamente y el bedel no puede
  falsearla desde el formulario.
- Todo servicio que necesite «hoy» debe recibir el `Clock`; si se olvida, el
  compilador lo detecta.
- El taller existente migra con `fecha_limite = fecha_inicio` y
  `fecha_alta = fecha_inicio - 1 día`, un valor que cumple la regla y conserva
  la fecha de inicio original.
- Un taller recién dado de alta necesita una fecha límite posterior a hoy; el
  formulario lo informa con un mensaje en español.

## Alternativas consideradas

- **Mantener `LocalDate.now()` dentro de `Taller`**: es la situación anterior,
  no permite fijar «hoy» en las pruebas y depende de la zona del servidor.
- **Usar la zona por defecto de la JVM**: funciona en la máquina del equipo pero
  cambia según el entorno (CI en UTC, servidor en otra zona) y rompe los bordes
  de la fecha límite.
- **Tomar la fecha de la base de datos con `CURRENT_DATE`**: agrega una consulta
  y una dependencia del motor para una regla de dominio que debe poder probarse
  sin base.
- **Pasar el `Clock` a cada entidad**: obliga a que el modelo conozca
  infraestructura; el servicio ya es el borde transaccional (ADR-001) y es el
  lugar natural para resolver «hoy».
