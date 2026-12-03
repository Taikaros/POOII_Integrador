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
