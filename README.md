# <img src="src/main/resources/static/logo.svg" alt="Icono PACT" width="38" height="38" align="top"/> Talleres (PACT) — Página Administradora de Creación de Talleres

Aplicación web monolítica modular para la administración integral de actividades, control de cupos, gestión de inscripciones y exportación de nóminas, construida con **Java 21**, **Spring Boot**, **Spring Data JPA**, **H2**, **Flyway**, **JTE** y **Bootstrap 5.3.3** bajo la metodología **AIUP** (*AI Unified Process*) para **Programación Orientada a Objetos II**.

## Integrantes

- Morel Garda Luca
- Preste Jose
- Krauss Leandro
- Ledesma Junior
- Lang Stepha
- Sosa Hugo

![Tarjeta de vista previa PACT](assets/social-preview.png)

![Vista general de PACT](assets/01-inicio-pact.png)

> **Guía de contribución, GitFlow y validaciones de CI/CD:** antes de crear ramas, ejecutar `./ejecutar.sh` o abrir un Pull Request, consultá **[CONTRIBUTING.md](CONTRIBUTING.md)**.

---

## Demostración en vivo (recorridos animados)

### 1. Alta de actividad con auto-formato de fechas y notificaciones Pop (`UC-001`)
Permite ingresar fechas de corrido sin barras (por ejemplo `9032027` → `09/03/2027` y `22032027` → `22/03/2027`), valida `fecha de alta < fecha límite ≤ fecha de inicio` con reloj inyectado y confirma la operación con notificaciones flotantes (*toasts*) y feedback sonoro opcional.

![Demo de alta y auto-formato de fecha](assets/demo-01-alta-y-fecha.gif)

### 2. Inscripción con separación automática de documento por puntos (`UC-002`)
Formatea en tiempo real el número de documento con separadores de miles (`42716261` → `42.716.261`) conservando la posición del cursor y envía los dígitos limpios al servidor para respetar el esquema `VARCHAR(9)`, el cupo disponible, la unicidad por participante y el control de concurrencia optimista.

![Demo de inscripción con DNI formateado](assets/demo-02-inscripcion-dni.gif)

### 3. Consulta filtrada, exportación CSV (*Strategy*) y cierre definitivo (`UC-004` y `UC-005`)
Filtra actividades por rango de fecha de inicio con paginación en base de datos, descarga la nómina vigente en formato CSV y señaliza con estética preventiva coral las pantallas irreversibles de cierre y cancelación.

![Demo de consulta CSV y cierre de admisión](assets/demo-03-consulta-csv-y-cierre.gif)

---

## Galería de pantallas

| Confirmación de alta y notificación Pop (`UC-001`) | Inscripción con DNI formateado (`UC-002`) |
| :---: | :---: |
| ![Alta con notificación Pop](assets/02-alta-taller-pop.png) | ![Inscripción con DNI](assets/03-inscripcion-dni.png) |

| Consulta paginada, filtros y exportación CSV (`UC-004`) | Cierre definitivo con señalización preventiva (`UC-005`) |
| :---: | :---: |
| ![Consulta y exportación CSV](assets/04-consulta-filtros-csv.png) | ![Cierre preventivo de inscripciones](assets/05-cierre-preventivo.png) |

---

## Requisitos previos y ejecución rápida

- **JDK 21** o superior (incluye Maven Wrapper `./mvnw`, no requiere instalar Maven aparte).

### Levantar la aplicación en modo local

```bash
./mvnw spring-boot:run
```

La consola operativa queda disponible en **`http://localhost:8080`**.

### Ejecutar todas las pruebas, auditoría de arquitectura y cobertura

```bash
./mvnw clean verify
```

Este comando ejecuta de principio a fin:
1. **Pruebas unitarias de dominio rico** (`TallerTest`, `InscripcionTest` en `edu.unam.talleres.model`).
2. **Pruebas de arquitectura por capas sin ciclos** con **ArchUnit** (`ArquitecturaTest`).
3. **Pruebas de servidor e integración** con **MockMvc** (`UC001*Test`–`UC005*Test`) y **concurrencia real multi-hilo** (`UC002InscribirUnParticipanteConcurrenteTest` con `CyclicBarrier` y `ExecutorService`, sin mocks).
4. **Pruebas *end-to-end* en navegador real** con **Playwright** (`UC001*IT`–`UC005*IT` ejecutadas por `maven-failsafe-plugin` reutilizando instancia compartida de Chromium).
5. **Reporte unificado de cobertura JaCoCo** en `target/site/jacoco-merged/index.html` (~97.5% de cobertura total).

### Validar consistencia y trazabilidad de especificaciones (`docs/`)

```bash
python3 .opencode/skills/spec-review/scripts/spec_lint.py --docs docs
python3 .opencode/skills/spec-review/scripts/spec_lint.py --trace --docs docs
```

---

## Casos de uso y alcance funcional

Toda la funcionalidad deriva trazablemente desde `docs/vision.md` → `docs/requirements.md` → `docs/use_cases/UC-*.md`:

| ID | Caso de uso | Ruta principal | Reglas de negocio destacadas |
| :--- | :--- | :--- | :--- |
| **UC-001** | Dar de alta un taller | `GET/POST /talleres/nuevo` · `/talleres` | Nombre, fechas y cupo (`1..100`) obligatorios; `fechaAlta < fechaLimite ≤ fechaInicio`; nace `ABIERTO`. |
| **UC-002** | Inscribir un participante | `GET /inscripciones/nueva` · `POST /inscripciones` | Solo talleres abiertos con `hoy ≤ fechaLimite`; respeta cupo vigente, evita duplicados por documento y traduce conflictos optimistas. |
| **UC-003** | Cancelar una inscripción | `GET/POST /inscripciones/cancelar` | Pasa de `VIGENTE` a `CANCELADA` sin borrar la fila histórica y libera la vacante inmediatamente. |
| **UC-004** | Consultar inscriptos *(+ filtros, paginación y CSV)* | `GET /talleres` · `GET /talleres/{id}/inscriptos.csv` | Filtra por rango inclusivo de `fechaInicio`, pagina de a 10 por `id` ascendente, muestra solo `VIGENTE` y exporta CSV en UTF-8. |
| **UC-005** | Cerrar la inscripción de un taller | `GET/POST /talleres/cerrar` | Cierra anticipadamente talleres abiertos hasta `fechaLimite` inclusive; el cierre es irreversible y conserva inscripciones previas. |

---

## Extensiones implementadas (Parte 5)

1. **Cerrar inscripciones *(obligatoria, chica — `UC-005`)*:** permite cerrar definitivamente la recepción de participantes antes del vencimiento de la fecha límite. Incorpora el enumerado `EstadoTaller { ABIERTO, CERRADO }`, la migración `V004` y el bloqueo optimista en el cierre (`ADR-010`, `ADR-011`).
2. **Filtros, paginación y exportación CSV *(optativa, chica — `UC-004`)*:** amplía la consulta con filtrado inclusivo por fechas de inicio (`desde`/`hasta`), paginación en base de datos mediante `Pageable` y descarga de planilla CSV desacoplada con el patrón **Strategy** (`ExportadorInscriptos` / `ExportadorCsv`, `ADR-012`).

---

## Arquitectura en capas y patrones de diseño

La estructura bajo `edu.unam.talleres` cumple separación estricta por capas verificada en cada build por `ArquitecturaTest` (**ArchUnit**):

```mermaid
flowchart TD
    C["controller<br/>(Spring MVC + vistas JTE)"] --> S["service<br/>(@Transactional + Strategy + Clock)"]
    C --> D["dto<br/>(Formularios y opciones inmutables)"]
    C --> M["model<br/>(Entidades ricas, enums y excepciones de dominio)"]
    S --> R["repository<br/>(Spring Data JPA + @Lock + @EntityGraph)"]
    S --> D
    S --> M
    R --> M
```

### Patrones y decisiones técnicas justificadas
- **Dominio rico (`ADR-002`):** las invariantes viven dentro de `Taller` (`inscribir`, `cerrar`, `estaAbierta`) e `Inscripcion` (`cancelar`), marcadas con `// UC-XXX BR-YYY`. Los controladores solo adaptan HTTP y formularios.
- **Patrón Strategy para exportación (`ADR-012`):** la interfaz `ExportadorInscriptos` en `service` abstrae el formato de salida y `ExportadorCsv` encapsula el escape RFC 4180 (comas, comillas dobles y saltos CRLF), permitiendo incorporar otros formatos (PDF, XLSX) sin modificar `ConsultaService` ni violar el principio Abierto/Cerrado (OCP).
- **Control de concurrencia optimista traducido al dominio (`ADR-003`, `ADR-008`):** `Taller` lleva `@Version` y los repositorios aplican `OPTIMISTIC_FORCE_INCREMENT`. Los servicios fuerzan sincronización dentro de su transacción y traducen `OptimisticLockingFailureException` / `StaleStateException` a `ConflictoDeConcurrenciaException`, manteniendo a la capa web libre de dependencias de infraestructura ORM.
- **Reloj inyectado determinista (`ADR-009`):** ninguna entidad invoca `LocalDate.now()`; `TalleresApplication` expone un bean `java.time.Clock` en `America/Argentina/Buenos_Aires` que permite pruebas deterministas con `Clock.fixed(...)`.
- **Optimización SQL y prevención de `N+1` (`ADR-013`):** `@EntityGraph(attributePaths = "taller")` resuelve el listado de cancelaciones en un solo `SELECT` con `JOIN`, `TallerRepository.buscarAbiertos` filtra en motor SQL, `V005` añade índices compuestos y `NavegadorCompartido` reutiliza Chromium entre suites `*IT`.

---

## Registro completo de Decisiones de Arquitectura (`docs/adr/`)

| ADR | Decisión vigente |
| :--- | :--- |
| **[ADR-001](docs/adr/ADR-001.md)** | Transacciones declaradas en la capa de servicio (`spring.jpa.open-in-view=false`). |
| **[ADR-002](docs/adr/ADR-002.md)** | Dominio rico: las reglas de negocio residen en las entidades. |
| **[ADR-003](docs/adr/ADR-003.md)** | Control de concurrencia optimista mediante `@Version` en `Taller`. |
| **[ADR-004](docs/adr/ADR-004.md)** | Marco de pantalla compartido en `src/main/jte/layout/marco.jte`. |
| **[ADR-005](docs/adr/ADR-005-paquetes-por-capa.md)** | Organización en paquetes por capa (`controller`, `service`, `model`, `repository`, `dto`) validada con ArchUnit. |
| **[ADR-006](docs/adr/ADR-006-consulta-devuelve-optional.md)** | `ConsultaService.consulta` expresa la ausencia del taller mediante `Optional`. |
| **[ADR-007](docs/adr/ADR-007-estado-inscripcion-enum.md)** | El estado de la inscripción se modela con `enum EstadoInscripcion` (`@Enumerated(EnumType.STRING)`). |
| **[ADR-008](docs/adr/ADR-008-conflicto-de-concurrencia.md)** | Los conflictos optimistas se traducen en el servicio a `ConflictoDeConcurrenciaException`. |
| **[ADR-009](docs/adr/ADR-009-reloj-inyectado.md)** | Inyección de `java.time.Clock` en zona `America/Argentina/Buenos_Aires`. |
| **[ADR-010](docs/adr/ADR-010-cierre-de-inscripciones-como-estado.md)** | El cierre de admisión se modela como estado explícito `EstadoTaller { ABIERTO, CERRADO }`. |
| **[ADR-011](docs/adr/ADR-011-ruta-de-cierre-en-la-barra-lateral.md)** | Incorporación del destino `/talleres/cerrar` en la navegación lateral compartida. |
| **[ADR-012](docs/adr/ADR-012-filtros-paginacion-y-exportacion-csv.md)** | Filtro por `fechaInicio`, paginación con `Pageable` y exportación CSV mediante patrón Strategy. |
| **[ADR-013](docs/adr/ADR-013-optimizacion-consultas-indices-y-ejecucion.md)** | Eliminación de `N+1` (`@EntityGraph`), filtrado SQL de abiertos, índices `V005`, Gzip y Chromium compartido. |
| **[ADR-014](docs/adr/ADR-014-identidad-visual-asistentes-entrada-y-sonido.md)** | Identidad visual **PACT**, notificaciones *pop*, asistentes de fecha/DNI, Web Audio API y estabilidad `CHECK` en H2 2.4 (`V006`). |

---

## Esquema de base de datos y migraciones Flyway

Las migraciones en `src/main/resources/db/migration/` son estrictamente incrementales e inmutables (protegidas en CI por `audit-guard.yml`) y se validan contra las entidades JPA con `ddl-auto=validate`:

- **`V001__create_taller_table.sql`** — Secuencia `taller_seq` y tabla `taller` con cupo `1..100` y columna `version`.
- **`V002__create_inscripcion_table.sql`** — Secuencia `inscripcion_seq`, tabla `inscripcion` y clave foránea a `taller`.
- **`V003__add_fechas_taller.sql`** — Renombra `fecha` a `fecha_inicio`, añade `fecha_alta` y `fecha_limite` con backfill válido y restricción `fecha_alta < fecha_limite <= fecha_inicio`.
- **`V004__add_estado_taller.sql`** — Añade columna `estado` (`ABIERTO` / `CERRADO`) en `taller`.
- **`V005__add_indexes.sql`** — Índices secundarios compuestos para conteos de cupo, verificación de duplicados, filtros por fecha y listados ordenados.
- **`V006__replace_in_checks_with_or.sql`** — Reemplaza `IN (...)` por disyunciones `OR` equivalentes en `ck_taller_estado` y `ck_inscripcion_estado` para evitar retención de sesiones cerradas en `ConditionInConstantSet` de H2 2.4.

---

## Estructura del repositorio

```text
├── assets/                          # Capturas HD y demostraciones GIF de la interfaz PACT
├── docs/                            # Fuente de verdad AIUP (visión, glosario, requisitos, ER, UCs y ADRs)
├── registro/                        # Auditoría inmutable de ejecuciones de skills con ./ejecutar.sh
├── src/
│   ├── main/
│   │   ├── java/edu/unam/talleres/  # Capas: controller, service, model, repository, dto
│   │   ├── jte/                     # Marco compartido PACT (layout/marco.jte) y vistas por caso de uso
│   │   └── resources/               # application.properties, migraciones Flyway V001-V006 y estáticos
│   └── test/java/edu/unam/talleres/ # Unitarias de dominio, ArchUnit, MockMvc, concurrencia y Playwright *IT
├── .github/workflows/               # CI + JaCoCo, audit-guard, spec-lint, auto-cierre de Issues y Releases
├── AGENTS.md                        # Convenciones obligatorias del proyecto para asistentes de IA
├── CONTRIBUTING.md                  # Flujo GitFlow, Issues obligatorios, labels y checklist de PR
└── ejecutar.sh                      # Ejecutor trazable de skills AIUP con registro automático
```
