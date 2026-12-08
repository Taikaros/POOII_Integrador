# Talleres — Proyecto Integrador (POO II)

Aplicación web para la gestión de inscripciones a talleres de extensión universitaria en bedelía, desarrollada con **Java 21**, **Spring Boot**, **Spring Data JPA**, **H2**, **Flyway**, **JTE** y **Bootstrap 5.3.3** siguiendo el flujo **AIUP** (*AI Unified Process*).

> **Flujo de trabajo del equipo, GitFlow visual (estilo GitKraken) y GitHub Actions:**
> Ver **[CONTRIBUTING.md](CONTRIBUTING.md)** antes de crear ramas, correr `./ejecutar.sh` o abrir un Pull Request.

---

## Cómo ejecutar la aplicación

```bash
./mvnw spring-boot:run
```

La aplicación queda disponible en `http://localhost:8080`.

## Cómo ejecutar las pruebas y ver la cobertura (JaCoCo)

```bash
./mvnw clean verify
```

Este comando ejecuta en conjunto:
- Pruebas unitarias de entidades (`*Test` en `edu.unam.talleres.model`).
- Pruebas de arquitectura de capas con **ArchUnit** (`ArquitecturaTest`).
- Pruebas de servidor con **MockMvc** (`UC*Test`).
- Pruebas end-to-end de navegador con **Playwright** (`UC*IT`).
- Reporte de cobertura unificado con **JaCoCo** en `target/site/jacoco-merged/index.html`.

## Extensiones elegidas (Parte 5)

- **Cerrar inscripciones (obligatoria, chica).** El bedel cierra las inscripciones de un taller antes de la fecha límite; un taller cerrado no recibe inscripciones nuevas y el cierre es definitivo. Se implementó como **UC-005**, con el estado `EstadoTaller`, la migración `V004` y el ajuste derivado de UC-002 (el taller cerrado deja de ofrecerse y rechaza la inscripción).
- **Filtros y exportación (optativa).** Sobre UC-004, el bedel filtra los talleres por rango de fechas de inicio (`desde` y `hasta`, ambas opcionales), recorre el listado paginado de a diez talleres ordenado por `id` y descarga los inscriptos vigentes del taller elegido en un CSV (`GET /talleres/{id}/inscriptos.csv`). La decisión queda en **ADR-012**.

## Decisiones de arquitectura (ADRs)

Las decisiones vigentes están documentadas en `docs/adr/`:
- **ADR-001:** Transacciones declaradas en la capa de servicio (`open-in-view=false`).
- **ADR-002:** Dominio rico; las reglas de negocio viven en las entidades.
- **ADR-003:** Control de concurrencia optimista (`@Version`).
- **ADR-004:** Marco de pantalla compartido (`layout/marco.jte`).
- **ADR-005:** Paquetes organizados por capa (`controller`, `service`, `model`, `repository`, `dto`) verificados con ArchUnit.
- **ADR-006:** La consulta de inscriptos devuelve `Optional`.
- **ADR-007:** El estado de la inscripción es un `enum` (`EstadoInscripcion`).
- **ADR-008:** El conflicto de concurrencia se traduce a una excepción de dominio (`ConflictoDeConcurrenciaException`).
- **ADR-009:** El reloj se inyecta y las fechas se calculan en `America/Argentina/Buenos_Aires`.
- **ADR-010:** El cierre de inscripciones es un estado explícito del taller (`EstadoTaller`).
- **ADR-011:** El cierre de inscripciones ocupa `/talleres/cerrar` en la barra lateral.
- **ADR-012:** Filtro por rango de fechas de inicio, paginación con `Pageable` y exportación CSV con patrón Strategy en la consulta.
- **ADR-013:** Optimización de consultas (N+1, filtros en SQL), índices en `V005`, compresión Gzip y reutilización del navegador Chromium en `*IT`.

## Patrones y decisiones de diseño

- **Dominio rico (ADR-002):** `Taller.cerrar(hoy)` y `Taller.estaAbierta(hoy)` concentran las reglas del cierre y de la inscripción; los controladores solo traducen formularios y mensajes.
- **Estado como enum (ADR-007, ADR-010):** `EstadoTaller { ABIERTO, CERRADO }` se persiste como texto y se valida con un `CHECK` en la base; el cierre es irreversible.
- **Bloqueo optimista (ADR-003, ADR-008):** el cierre fuerza el incremento de versión del taller (`buscarParaCerrar`) y un cambio concurrente se informa como conflicto, igual que en UC-002 y UC-003.
- **Reloj inyectado (ADR-009):** «hoy» se obtiene de un `Clock` con zona de Buenos Aires, de modo que la fecha límite y el cierre se prueban de forma determinista.
- **Strategy para exportar (ADR-012):** `ExportadorInscriptos` define el contrato en la capa `service` y `ExportadorCsv` encapsula el formato CSV; `ConsultaService` depende de la interfaz y el controlador solo arma la respuesta HTTP. Así se puede sumar otro formato sin tocar la consulta.
- **Paginación en la base (ADR-012):** el listado de talleres usa `Pageable` con tamaño fijo de 10 y orden por `id` ascendente, y el filtro por `Taller.fechaInicio` se resuelve en la consulta, no en memoria.
