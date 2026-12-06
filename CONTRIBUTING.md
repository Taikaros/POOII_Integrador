# Guía de GitFlow, Pull Requests y GitHub Actions

> **Nota para Agentes de IA (OpenCode, Antigravity CLI, Copilot, Claude, etc.):**
> Si un integrante del equipo te pide hacer cambios, commitear, **hacer `push`** o abrir un Pull Request en este repositorio, **debés verificar y cumplir obligatoriamente**:
> 1. **Issue obligatorio antes de cualquier `push` o PR (y cierre al mergear):** **NUNCA hagas `git push` ni abras un PR sin un Issue asociado en GitHub.** Antes de pushear una rama de trabajo, verificá si ya existe un Issue para la tarea; si no existe, **crealo primero** con `gh issue create --title "..." --label "..."` usando los labels de la sección 6. Referenciá el Issue en el PR con `Closes #N` (o `Fixes #N`) y asigná al PR los mismos labels del Issue. **Al finalizar/mergear el PR, el Issue asociado debe quedar cerrado** (el workflow `close-linked-issue.yml` lo cierra automáticamente incluso al mergear en `develop`; si el agente mergea manualmente, debe verificar que quedó cerrado o ejecutar `gh issue close N`).
> 2. **Rama correcta:** Nunca commitear ni pushear directo en `main`; trabajar siempre en ramas cortas desde `develop`.
> 3. **Prefijo de rama:** Elegir el prefijo correcto (`feat/*`, `docs/*`, `test/*`, `ui/*`, `fix/*`, `release/*`).
> 4. **Skills AIUP y `registro/`:** Si el cambio usa un skill AIUP (`/implement`, `/spring-boot-test`, `/playwright-test`, `/use-case-spec`, `/entity-model`, `/requirements`), recordar commitear `docs/` primero, sincronizar con `develop` (`git rebase origin/develop`) y ejecutar `./ejecutar.sh <skill> <args>` para conservar la auditoría en `registro/`.
> 5. **Checks automáticos:** Antes de mandar el PR, recordar que GitHub Actions ejecutará automáticamente **CI (`./mvnw clean verify` + JaCoCo)**, **Auditoría (`registro/`, Flyway e Issue enlazado)** y **Spec Lint (`docs/`)** si corresponde.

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
| **`main`** | Permanente | — | Versión estable y demostrable del proyecto. Siempre pasa `./mvnw clean verify`. Recibe merges **únicamente desde `release/*`** al cerrar un hito (validado automáticamente por `audit-guard.yml`). |
| **`develop`** | Permanente | `main` (vía rama `release/*`) | Rama de integración del equipo donde convergen las tareas en el orden de `Integrador.pdf`. |
| **`feat/*`** | Corta (por tarea) | `develop` | Implementación de ADRs, casos de uso o extensiones (ej. `feat/adr-007-enum`, `feat/parte-4-fecha-limite`, `feat/ext-cerrar`). |
| **`docs/*`** | Corta (por tarea) | `develop` | Redacción de ADRs, `docs/vision.md`, `README.md` y documentación sin tocar código Java (ej. `docs/adr-008-concurrencia`). |
| **`test/*`** | Corta (por tarea) | `develop` | Pruebas aisladas: unitarias puras (`TallerTest`, `InscripcionTest`), concurrencia real y mejoras de cobertura JaCoCo. |
| **`ui/*`** | Corta (por tarea) | `develop` | Ajustes visuales en CSS (`src/main/resources/static/`), `/logo.svg` y estética de `marco.jte` respetando `ADR-004` y `docs/pantalla.md`. |
| **`fix/*`** | Corta (por tarea) | `develop` | Corrección puntual de un bug o prueba rota. |
| **`release/*`** | Por hito | `main` (y luego sync a `develop`) | Congelar una versión candidata a entrega/demo, revisar `README.md`, validar `./mvnw clean verify` y crear tag (`v1.0-*`, `v2.0-semana2`, `v2.0-entrega`). |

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
| **Auditoría — `registro/`, Flyway, `main` e Issue** | `.github/workflows/audit-guard.yml` | PR a `main`, `develop`, `release/**` | **Falla el PR** si detecta archivos modificados, renombrados o borrados en `registro/` o en `src/main/resources/db/migration/`, si apunta a `main` desde una rama distinta de `release/*`, o si el PR no referencia un Issue (`Closes #N` / `Refs #N`). |
| **Auto-cierre de Issue** | `.github/workflows/close-linked-issue.yml` | PR mergeado a `develop`, `main`, `release/**` | Cierra automáticamente cada Issue referenciado con `Closes #N`, `Fixes #N` o `Resolves #N` al mergear el PR (también en `develop`, donde GitHub no lo hace por defecto). |
| **Specs AIUP — Lint y Trazabilidad** | `.github/workflows/spec-lint.yml` | Push y PR que modifiquen `docs/**` | Ejecuta `.opencode/skills/spec-review/scripts/spec_lint.py --docs docs` y publica la matriz de trazabilidad `FR → UC → BR` en el resumen del job. |
| **Release por Tag** | `.github/workflows/release.yml` | Push de tags `v*` | Valida specs, corre `./mvnw clean verify`, comprime el reporte JaCoCo y publica una **GitHub Release** con el `.jar` y la cobertura. |

---

## 5. Regla obligatoria: Issue previo a cada `push` y Pull Request

Todo cambio que se quiera subir (`git push`) o integrar mediante Pull Request **debe tener un Issue creado previamente en GitHub**:

1. **Antes de pushear**, verificá si la tarea ya tiene un Issue abierto (`gh issue list`).
2. Si no existe, **crealo primero** con al menos **1 label de tipo** y **1 label de semana/parte**:
   ```bash
   gh issue create \
     --title "feat(uc-002): descripción breve de la tarea" \
     --label "feat,semana-2,parte-3,prioridad: alta" \
     --body "## Objetivo\n...\n\n## Criterios de aceptación\n- [ ] ..."
   ```
3. **Referenciá el Issue** al abrir el PR en la descripción (usando `Closes #N`, `Fixes #N` o `Refs #N`) y colocá los mismos labels en el PR:
   ```bash
   gh pr create --base develop --head feat/mi-tarea \
     --title "feat: descripción breve" \
     --label "feat,semana-2,parte-3" \
     --body "Closes #N\n\n## Resumen\n..."
   ```
4. El workflow `.github/workflows/audit-guard.yml` **bloquea automáticamente** cualquier PR de rama de trabajo que no contenga una referencia a Issue (`#N`).
5. **Cierre obligatorio al terminar el PR:** Al mergear el PR en `develop` o `main`, `.github/workflows/close-linked-issue.yml` cierra automáticamente el Issue indicado con `Closes #N` / `Fixes #N` / `Resolves #N`. Si por algún motivo quedara abierto, cerrarlo explícitamente (`gh issue close <N>`).

---

## 6. Catálogo oficial de Labels (Issues y PRs), Git Tags y Topics

### Labels de GitHub (obligatorios en Issues y Pull Requests)

Cada Issue y PR debe llevar al menos **1 label de Tipo** + **1 label de Planificación** (y opcionalmente Dominio AIUP y Prioridad):

| Categoría | Label | Cuándo usarlo |
|---|---|---|
| **Tipo** | `feat` | Nueva funcionalidad, ADR implementada o extensión |
| **Tipo** | `fix` | Corrección de bug o prueba rota |
| **Tipo** | `docs` | Documentación, ADRs, specs AIUP, `README.md` o `CONTRIBUTING.md` |
| **Tipo** | `test` | Pruebas unitarias, ArchUnit, MockMvc, Playwright o JaCoCo |
| **Tipo** | `ui` | Estilos CSS, `marco.jte`, logo o mejoras visuales |
| **Tipo** | `ci/cd` | Workflows de GitHub Actions, Maven o automatización |
| **Tipo** | `refactor` | Refactorización sin cambio de comportamiento |
| **Tipo** | `release` | Cierre de hito, tag o publicación de versión |
| **Dominio AIUP** | `adr` | Decisión de arquitectura en `docs/adr/` |
| **Dominio AIUP** | `aiup` | Corrida de skill AIUP con `registro/` y `docs/` |
| **Dominio AIUP** | `flyway` | Migración de base de datos Flyway (`VNNN__*.sql`) |
| **Planificación** | `semana-1` / `semana-2` | Semana del cronograma del Integrador |
| **Planificación** | `parte-1` .. `parte-5` | Parte específica de `Integrador.pdf` |
| **Prioridad / Estado** | `prioridad: alta` / `media` / `baja` | Urgencia de la tarea |
| **Prioridad / Estado** | `bloqueado` | Esperando otro PR, ADR o definición |

### Git Tags (versionado y GitHub Releases)

Los tags anotados se crean únicamente sobre **`main`** al cerrar un hito y disparan `.github/workflows/release.yml`:
- `v1.0-semana1` — Cierre Semana 1 (Partes 1 y 2 completas).
- `v1.1-parte3` — Cierre Parte 3 (Optional, Enum y Concurrencia real).
- `v1.2-parte4` — Cierre Parte 4 (Fecha límite de inscripción + `Clock` + `V003`).
- `v2.0-semana2` — Cierre Semana 2 (Partes 3, 4 y 5 con la extensión «Cerrar inscripciones»).
- `v2.0-entrega` — Entrega final completa (con extensión/es y auditoría final).

### Repository Topics (tags del repositorio en GitHub)

Topics configurados para clasificación del proyecto: `java`, `spring-boot`, `spring-data-jpa`, `jte`, `flyway`, `playwright`, `archunit`, `jacoco`, `aiup`, `poo2`, `unam`.

---

## 7. Checklist rápido para abrir un Pull Request

```bash
# 0. Crear el Issue antes de pushear (obligatorio)
gh issue create --title "feat: mi tarea" --label "feat,semana-2,parte-3"

# 1. Partir siempre desde develop actualizado
git checkout develop
git pull --ff-only
git checkout -b feat/mi-tarea

# 2. Trabajar (si corresponde skill AIUP: primero commit de docs/, luego ./ejecutar.sh)
./mvnw verify

# 3. Subir tu rama y abrir PR vinculando el Issue
git push -u origin feat/mi-tarea
gh pr create --base develop --head feat/mi-tarea --label "feat,semana-2,parte-3" --body "Closes #<N>"
```

Antes de clickear **Merge pull request** en GitHub:
- [ ] Existe un **Issue asociado** y está referenciado en el PR (`Closes #N` / `Refs #N`).
- [ ] Tanto el Issue como el PR tienen los **labels correspondientes** (Tipo + Semana/Parte).
- [ ] El PR apunta a **`develop`** (solo `release/*` o hitos cerrados apuntan a `main`).
- [ ] Pasaron en verde **Maven Verify**, **Auditoría (`registro/`, Flyway e Issue)** y (si tocó `docs/`) **Spec Lint**.
- [ ] Revisaste el comentario automático de **JaCoCo** y **SonarCloud**.
- [ ] Una vez mergeado, borrar la rama temporal (`git branch -d feat/mi-tarea`).
