# ADR-014: Identidad visual PACT, notificaciones pop, asistentes de entrada, sonido y estabilidad H2 2.4

**Estado:** Aceptada
**Fecha:** 2026-12-08

## Contexto

1. La interfaz base usa Bootstrap 5.3.3 sin personalización sobre `src/main/jte/layout/marco.jte` (ADR-004) e `inicio/principal.jte`. Se requiere una identidad propia neutral sin referencias universitarias (**Página Administradora de Creación de Talleres — PACT**), notificaciones flotantes tipo *pop* (toasts), asistentes de entrada rápida para fechas (`dd/mm/aaaa`) y números de documento con puntos, micro-animaciones y confirmación sonora opcional, sin alterar ningún caso de uso ni las plantillas `UC-001`–`UC-005`.
2. Durante pruebas prolongadas en ejecución real (`spring-boot:run`), al rotar HikariCP la conexión inicial tras su `max-lifetime` por defecto (30 minutos), **H2 2.4.240** lanza `JdbcSQLNonTransientConnectionException: The database has been closed [90098-240]` al evaluar `CK_TALLER_ESTADO` (`CHECK (estado IN ('ABIERTO', 'CERRADO'))`), porque `ConditionInConstantSet` retiene internamente la `SessionLocal` que ejecutó el DDL.

## Decisión

- **`docs/pantalla.md` se conserva sin cambios** con Bootstrap 5.3.3 como hoja base (`/webjars/bootstrap/5.3.3/css/bootstrap.min.css`).
- **Marca propia neutral (PACT — Página Administradora de Creación de Talleres):** aplicada en `layout/marco.jte`, `inicio/principal.jte`, `/logo.svg` y `/estilos.css` (paleta verde `#6EBB25` / `#408019`, azul petróleo `#1C5061` y coral preventivo `#C93B2B`), sin nombres ni alusiones a universidades.
- **Notificaciones Pop flotantes (Toasts) en `/estilos.css` y `/ui-feedback.js`:** contenedor `#pact-toast-root` en la esquina superior derecha con entrada elástica, icono de estado, barra de progreso temporal, pausa al pasar el cursor y cierre manual, disparadas en operaciones confirmadas, errores de validación, auto-formato de fechas, descargas CSV y cambio de sonido, sin duplicar el texto literal de `.alert` para preservar el modo estricto de `getByText` en Playwright.
- **Asistentes progresivos de entrada en `/ui-feedback.js`:**
  - **Fechas (`#fechaLimite`, `#fechaInicio`):** convierte números corridos (`8122026`, `08122026`, `1532026`, `832026`) o separadores abreviados al formato oficial `dd/mm/aaaa`.
  - **Documento (`#documento`):** separa miles con puntos al escribir (`42716261` → `42.716.261`) y envía solo dígitos en `submit` para respetar `VARCHAR(9)`.
- **Feedback sonoro (Web Audio API):** síntesis de tonos sin archivos binarios, con botón **Sonido: ON/OFF** en `localStorage` y manejo silencioso en navegadores headless.
- **Estabilidad de `CHECK` en H2 2.4.240 (`V006__replace_in_checks_with_or.sql` + Hikari):**
  - Se agrega una nueva migración `V006` (sin editar `V001`–`V005`) que reemplaza `IN (...)` por disyunciones equivalentes `=`/`OR` en `ck_taller_estado` y `ck_inscripcion_estado`, evitando `ConditionInConstantSet`.
  - Se configura `spring.datasource.hikari.max-lifetime=0` en `application.properties` para la base H2 en memoria.

## Consecuencias

- Se elimina definitivamente el error HTTP 500 al insertar o actualizar talleres e inscripciones tras largos períodos de actividad del servidor.
- La interfaz presenta identidad neutral **PACT**, notificaciones *pop* claras, carga ágil de fechas/DNI y sonido audible sin tocar controladores, servicios, entidades ni las plantillas de `UC-001`–`UC-005`.
