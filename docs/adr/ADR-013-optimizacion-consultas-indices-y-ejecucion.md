# ADR-013: Optimización de consultas, índices, compresión y ejecución de pruebas Playwright

**Estado:** Aceptada
**Fecha:** 2026-12-08

## Contexto

El sistema no cambia los casos de uso ni lo que ve el bedel (se preservan reglas, mensajes, rutas y pantallas). El código actual presenta oportunidades de rendimiento y costo de ejecución que no requieren tocar el dominio desde la perspectiva funcional:

- `CancelacionService.vigentes()` carga inscripciones vigentes y luego accede a `inscripcion.getTaller().getNombre()` en el mapeo a `InscripcionOpcion`, lo que puede disparar consultas adicionales si la relación no se precarga (riesgo de N+1 según el acceso).
- Los listados de talleres abiertos para inscribir (`InscripcionService.talleres()`) y para cerrar (`CierreService.talleres()`) obtienen todos los talleres ordenados y filtran en memoria con `Taller.estaAbierta(hoy)`, en lugar de filtrar en la consulta.
- Las columnas usadas en filtros, orden y claves foráneas de uso frecuente no cuentan con índices secundarios explícitos más allá de las restricciones que defina el esquema actual.
- Las respuestas HTML/CSS/JS/SVG/CSV del servidor no se comprimen en la configuración actual.
- La suite `*IT` con Playwright crea un `Playwright` y un navegador Chromium por clase de prueba, alargando el tiempo de `./mvnw verify`.

ADR-001 fija el límite transaccional en la capa de servicio; ADR-002 fija que las reglas de negocio viven en las entidades y que los servicios solo orquestan; ADR-005 organiza el código en capas.

## Decisión

### a) Eliminación del N+1 en UC-003 (cancelación)

En `edu.unam.talleres.repository.InscripcionRepository`, el método `findByEstadoOrderByIdAsc(EstadoInscripcion estado)` se anota con `@EntityGraph(attributePaths = "taller")` para cargar cada inscripción junto con su `Taller` en una única consulta con `JOIN`, manteniendo `FetchType.LAZY` en la entidad y la misma firma del repositorio. `CancelacionService.vigentes()` sigue construyendo `InscripcionOpcion` desde los datos ya cargados; no se cambia el mensaje ni el flujo de UC-003.

### b) Filtrado de talleres abiertos en SQL para UC-002 y UC-005

En `edu.unam.talleres.repository.TallerRepository` se agrega una consulta JPQL ordenada por `id` ascendente que devuelve talleres en estado `EstadoTaller.ABIERTO` con `fechaLimite >= :hoy`, para alimentar los combos de `InscripcionService.talleres()` y `CierreService.talleres()` sin cargar en memoria talleres cerrados o con fecha límite vencida respecto de ese criterio de lista. Al confirmar la operación, `Taller.inscribir(...)` y `Taller.cerrar(...)` conservan intacta la validación de dominio (ADR-002). El servicio sigue obteniendo «hoy» mediante el `Clock` inyectado donde corresponda.

### c) Índices secundarios mediante migración Flyway nueva (V005)

Se crea la migración **`V005__add_indexes.sql`** en `src/main/resources/db/migration`, **sin editar** `V001__create_taller_table.sql`, `V002__create_inscripcion_table.sql`, `V003__add_fechas_taller.sql` ni `V004__add_estado_taller.sql`, y **sin cambiar columnas** declaradas en `docs/entity_model.md`. Los índices son:

- `idx_inscripcion_taller_estado` sobre `inscripcion (taller_id, estado)`
- `idx_inscripcion_taller_doc_estado` sobre `inscripcion (taller_id, documento, estado)`
- `idx_inscripcion_estado_id` sobre `inscripcion (estado, id)`
- `idx_taller_fecha_inicio_id` sobre `taller (fecha_inicio, id)`
- `idx_taller_estado_limite_id` sobre `taller (estado, fecha_limite, id)`

### d) Compresión HTTP (Gzip)

En `src/main/resources/application.properties` se habilita la compresión del servidor:

- `server.compression.enabled=true`
- `server.compression.mime-types=text/html,text/css,application/javascript,image/svg+xml,text/csv`

No se amplían las reglas de negocio ni la visibilidad del sistema; se reduce el tamaño de respuesta para los tipos indicados cuando el cliente lo acepta.

### e) Ejecución de pruebas Playwright (`*IT`)

Las pruebas de integración de navegador (`UC001DarDeAltaUnTallerIT` … `UC005CerrarLaInscripcionDeUnTallerIT`, clases `*IT`) comparten una **única instancia perezosa (singleton thread-safe) de `Playwright` y del navegador Chromium en modo headless**, con un **hook de apagado de la JVM** para liberar recursos al finalizar la suite. En cada `@Test` se mantiene un `BrowserContext` y una `Page` **nuevos y aislados**, y se conserva la limpieza de base de datos en `@BeforeEach` borrando **inscripciones antes que talleres**. La implementación de la clase auxiliar de soporte de test reside en `src/test/java/edu/unam/talleres/` y no altera las aserciones ni el comportamiento observable de las pruebas.

## Consecuencias

- Las consultas de cancelación evitan cargas lazily adicionales para el taller asociado cuando se listan vigentes; el repositorio sigue expuesto con la misma firma pública.
- La lista de talleres disponibles para inscribir y para cerrar se filtra en la base según estado y fecha límite (`:hoy`), alineado con `Taller.estaAbierta(hoy)` al confirmar (defensa en dominio). Los tests que asumen el filtrado anterior deben seguir pasando si la lógica se mantiene equivalente.
- La migración `V005` agrega índices sin romper la historia de Flyway; bases existentes se migran al aplicar el esquema. No se duplican decisiones de columnas ya documentadas en el modelo de entidad.
- La compresión está limitada a tipos explícitos; el comportamiento funcional no cambia.
- El tiempo de `./mvnw verify` puede reducirse al reutilizar el proceso de Chromium; el aislamiento por test preserva el orden y la independencia de los datos mediante la limpieza existente y contextos nuevos por prueba.
- Estas medidas son técnicas: **no modifican** especificaciones de `docs/use_cases/` ni de `docs/requirements.md`.