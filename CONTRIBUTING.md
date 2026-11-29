# Guía de GitFlow, Pull Requests y GitHub Actions

> **Nota para Agentes de IA (OpenCode, Antigravity CLI, Copilot, Claude, etc.):**
> Si un integrante del equipo te pide hacer cambios, commitear o abrir un Pull Request en este repositorio, **debés verificar y avisarle**:
> 1. En qué rama está parado (nunca commitear directo en `main`; trabajar en ramas cortas desde `develop`).
> 2. Qué prefijo de rama corresponde (`feat/*`, `docs/*`, `test/*`, `ui/*`, `fix/*`, `release/*`).
> 3. Si el cambio usa un skill AIUP (`/implement`, `/spring-boot-test`, `/playwright-test`, `/use-case-spec`, `/entity-model`, `/requirements`), recordar commitear `docs/` primero, sincronizar con `develop` (`git rebase develop`) y ejecutar `./ejecutar.sh <skill> <args>` para conservar la auditoría en `registro/`.
> 4. Antes de mandar el PR, recordar que GitHub Actions ejecutará automáticamente **CI (`./mvnw clean verify` + JaCoCo)**, **Auditoría (`registro/` y Flyway)** y **Spec Lint (`docs/`)** si corresponde.

---

## 1. Historial visual de GitFlow por rama (estilo GitKraken)

GitHub renderiza este grafo de ramas de forma visual, mostrando el historial real del proyecto hasta hoy y cómo fluyen las ramas del equipo hacia `develop` y `main`:

```mermaid
gitGraph
    commit id: "028aa1f" tag: "inicio"
    commit id: "ADR-005 + Tests UC"
    commit id: "fb2b960 ADR-007 doc"
    commit id: "d43c8d2 JaCoCo"

    branch develop
    checkout develop
    commit id: "314b901 CI base"
    commit id: "06f25c2 Actions auditoria"

    branch test/entidades-unitarias
    checkout test/entidades-unitarias
    commit id: "5a0b29b TallerTest + InscripcionTest"

    checkout main
    merge test/entidades-unitarias id: "0d7a16d PR #1" tag: "v0.2-parte2"

    checkout develop
    merge main id: "sync develop"

    branch docs/guia-gitflow
    checkout docs/guia-gitflow
    commit id: "CONTRIBUTING + README + AGENTS"
    checkout develop
    merge docs/guia-gitflow id: "PR docs"

    branch feat/adr-007-enum
    checkout feat/adr-007-enum
    commit id: "/implement UC-002..004"
    checkout develop
    merge feat/adr-007-enum id: "PR ADR-007"

    branch feat/adr-008-concurrencia
    checkout feat/adr-008-concurrencia
    commit id: "ADR-008 + /implement + test real"
    checkout develop
    merge feat/adr-008-concurrencia id: "PR ADR-008"

    branch ui/estilos-marco
    checkout ui/estilos-marco
    commit id: "CSS + marco.jte"
    checkout develop
    merge ui/estilos-marco id: "PR UI"

    branch release/parte-3
    checkout release/parte-3
    commit id: "verificacion final"
    checkout main
    merge release/parte-3 id: "Release Parte 3" tag: "v1.0-parte3"
    checkout develop
    merge main id: "sync post-release"
```

---

## 2. Mapa de ramas: qué va en cada una

| Rama | Tipo | Destino de PR | Propósito |
|---|---|---|---|
| **`main`** | Permanente | — | Versión estable y demostrable del proyecto. Siempre pasa `./mvnw clean verify`. Recibe merges desde `release/*` o `develop` al cerrar un hito. |
| **`develop`** | Permanente | `main` (vía `release/*` o PR de hito) | Rama de integración del equipo donde convergen las tareas en el orden de `Integrador.pdf`. |
| **`feat/*`** | Corta (por tarea) | `develop` | Implementación de ADRs, casos de uso o extensiones (ej. `feat/adr-007-enum`, `feat/parte-4-fecha-limite`, `feat/ext-cerrar`). |
| **`docs/*`** | Corta (por tarea) | `develop` | Redacción de ADRs, `docs/vision.md`, `README.md` y documentación sin tocar código Java (ej. `docs/adr-008-concurrencia`). |
| **`test/*`** | Corta (por tarea) | `develop` | Pruebas aisladas: unitarias puras (`TallerTest`, `InscripcionTest`), concurrencia real y mejoras de cobertura JaCoCo. |
| **`ui/*`** | Corta (por tarea) | `develop` | Ajustes visuales en CSS (`src/main/resources/static/`), `/logo.svg` y estética de `marco.jte` respetando `ADR-004` y `docs/pantalla.md`. |
| **`fix/*`** | Corta (por tarea) | `develop` (o `main` si es hotfix) | Corrección puntual de un bug o prueba rota. |
| **`release/*`** | Por hito | `main` (y luego sync a `develop`) | Congelar una versión candidata a entrega/demo, revisar `README.md`, validar `./mvnw clean verify` y crear tag (`v1.0-*`, `v2.0-entrega`). |

---

## 3. Reglas críticas de auditoría AIUP

1. **Un cambio de `/implement` por vez:** Nunca mezclar dos cambios de `docs/` en `develop` antes de ejecutar `/implement` del primero.
2. **Commits separados:**
   - Primero: commit solo con los cambios en `docs/` (ADR o especificaciones).
   - Después: corrida de `./ejecutar.sh <skill> <args>` (que crea automáticamente el commit con código + `registro/NNN-*.txt` + `registro/NNN-*.export.json`).
3. **Evitar colisiones en `registro/`:** Antes de correr `./ejecutar.sh` en tu rama `feat/*`, hacé `git fetch origin && git rebase origin/develop` para que la numeración secuencial (`019-`, `020-`, ...) no choque con el trabajo de otro integrante.
4. **Inmutabilidad estricta:**
   - **Nunca editar, renombrar ni borrar** archivos existentes dentro de `registro/`.
   - **Nunca editar, renombrar ni borrar** migraciones Flyway ya aplicadas en `src/main/resources/db/migration/` (cada cambio de esquema lleva una nueva `VNNN__descripcion.sql`).

---

## 4. GitHub Actions configuradas en el repositorio

Cada `push` o **Pull Request** hacia `develop` o `main` dispara automáticamente estas validaciones en `.github/workflows/`:

| Workflow | Archivo | Cuándo corre | Qué valida |
|---|---|---|---|
| **CI — Build, Tests y Cobertura** | `.github/workflows/ci.yml` | Push y PR a `main`, `develop`, `release/**` | Ejecuta `./mvnw -B clean verify` (Java 21, Surefire, ArchUnit, Playwright), comenta el **% de cobertura JaCoCo** en el PR y guarda el reporte unificado como artifact. |
| **Auditoría — `registro/` y Flyway** | `.github/workflows/audit-guard.yml` | PR a `main`, `develop`, `release/**` | **Falla el PR** si detecta archivos modificados, renombrados o borrados en `registro/` o en `src/main/resources/db/migration/`. |
| **Specs AIUP — Lint y Trazabilidad** | `.github/workflows/spec-lint.yml` | Push y PR que modifiquen `docs/**` | Ejecuta `.opencode/skills/spec-review/scripts/spec_lint.py --docs docs` y publica la matriz de trazabilidad `FR → UC → BR` en el resumen del job. |
| **Release por Tag** | `.github/workflows/release.yml` | Push de tags `v*` | Valida specs, corre `./mvnw clean verify`, comprime el reporte JaCoCo y publica una **GitHub Release** con el `.jar` y la cobertura. |

---

## 5. Checklist rápido para abrir un Pull Request

```bash
# 1. Partir siempre desde develop actualizado
git checkout develop
git pull --ff-only
git checkout -b feat/mi-tarea

# 2. Trabajar (si corresponde skill AIUP: primero commit de docs/, luego ./ejecutar.sh)
./mvnw verify

# 3. Subir tu rama
git push -u origin feat/mi-tarea
```

Antes de clickear **Merge pull request** en GitHub:
- [ ] El PR apunta a **`develop`** (solo `release/*` o hitos cerrados apuntan a `main`).
- [ ] Pasaron en verde **Maven Verify**, **Auditoría (`registro/` y Flyway)** y (si tocó `docs/`) **Spec Lint**.
- [ ] Revisaste el comentario automático de **JaCoCo** y **SonarCloud**.
- [ ] Una vez mergeado, borrar la rama temporal (`git branch -d feat/mi-tarea`).
