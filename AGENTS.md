# Proyecto Talleres — notas para el agente

## Idioma

- Las especificaciones (`docs/`) y los pasos de los casos de uso se escriben en español.
- La estructura canónica del AIUP se conserva en inglés (encabezados, etiquetas
  `**Trigger:**`/`**Flow:**`, marcadores `(step N)` y `Use case ends.`, prefijos `BR-XXX`).

## Consideraciones del proyecto

La carpeta `docs/` es la fuente de verdad, no el código. Cuando se te pida implementar algo, lee primero la especificación correspondiente:

- `docs/entity_model.md` — Diagrama entidad-relación (ER) y tablas de atributos con reglas de validación. El esquema de las migraciones de Flyway debe coincidir con esto.
- `docs/use_cases.puml` — Diagrama de actores y casos de uso en PlantUML.
- `docs/use_cases/UC-NNN-*.md` — Un archivo por caso de uso que incluye: precondiciones, escenario principal de éxito, flujos alternativos, poscondiciones y reglas de negocio. De aquí se derivan los flujos de interfaz de usuario (UI), las etiquetas de los campos y la navegación.
- `docs/test_cases/TC-NNN-*.md` — Recorridos de extremo a extremo (*end-to-end*) que abarcan varios casos de uso; cada uno se verifica mediante una prueba Playwright denominada `TC<NNN><Nombre>IT`.
- `docs/adr/**` - Definen las ADR (Architecture Decision Records) registran las decisiones vigentes del proyecto y las razones que llevaron a ellas. Son vinculantes: el agente debe cumplirlas y no puede apartarse de ellas por iniciativa propia. Antes de resolver una cuestión no trivial, consulta las ADR; si ya existe una decisión sobre el tema, la aplica en lugar de decidir desde cero. Si el agente considera que una ADR debería cambiar, no actúa en contra de ella: lo plantea explícitamente y espera la confirmación del equipo. Una decisión solo se modifica mediante una nueva ADR que reemplace a la anterior. Cualquier decisión que hubiera podido tomarse de otra manera cuenta con su propia ADR, redactada en el momento mismo de su adopción. Si no existe una ADR sobre un tema y la decisión admite alternativas razonables, el agente propone una nueva ADR antes de implementar. Las ADR complementan a `docs/vision.md`: el documento de visión describe qué debe hacer el sistema; las ADR explican cómo y por qué se decidió construirlo de determinada manera.

No hay seguridad: no hay usuarios, contraseñas, roles, sesión ni Spring Security.

## Skills AIUP

- Al lanzar un skill, ejecutar su flujo completo aunque parezca que "ya está hecho".
  Un relanzamiento nunca es un chequeo abreviado (listar archivos + compilar no es reconciliar).
- `implement`: en cada corrida releer `**Status:**`, requisitos enlazados, glosario,
  `docs/entity_model.md`, código existente **y el glob `docs/**/adr/*.md`**.
  Los ADR mandan sobre lo implementado: si un ADR nuevo contradice el código, reconciliar (mover rutas, ajustar config y plantillas) sin duplicar clases.
- `use-case-spec`: pasos en español; estructura en inglés canónico; términos exactos del glosario (nunca sinónimos de Avoid).
- `spec-review`: es solo lectura bajo `docs/`; el reporte es el entregable, no corrige.

## Historias de usuario

En `docs/requirements.md`, cada historia funcional se escribe en español:

Como [rol], quiero [objetivo] para que [beneficio].

Ejemplo: Como bedel, quiero dar de alta un taller para que los participantes puedan inscribirse.

Esta convención reemplaza, en este proyecto, el hard gate en inglés del skill `requirements` (`As a`, `I want`, `so that`). No insertes esas tres cadenas. No reescribas una fila que ya esté en español para agregarlas. El rol, el objetivo y el beneficio siguen siendo obligatorios.


## Convenciones del código

- Paquetes por capa bajo `edu.unam.talleres` (ADR-005): `controller`, `service`,
  `model`, `repository` y `dto`. Las entidades y las excepciones de dominio van en
  `model`; los repositorios en `repository`; los servicios en `service`; los
  formularios y opciones en `dto`; los controladores en `controller`.
  `TalleresApplication` queda en el paquete raíz.
- Entidades JPA alineadas con Flyway (`snake_case`, secuencias, `allocationSize=1`); `ddl-auto=validate`; sin Lombok; reglas marcadas `// UC-XXX BR-YYY` en entidad o servicio, nunca en controlador ni plantilla.
- Migraciones en `src/main/resources/db/migration` (`VNNN__descripcion_snake.sql`), una tabla por archivo; nunca editar una migración aplicada.
- Esquema verificado contra H2 2.x: defaults de secuencia con `NEXT VALUE FOR`.

## Flujo Git, ramas y Pull Requests (obligatorio para el agente)

El equipo trabaja con el GitFlow y las GitHub Actions documentados en `CONTRIBUTING.md`. Antes de commitear, pushear o abrir un Pull Request, el agente **debe verificar y avisar al usuario**:

- **Issue obligatorio antes de pushear o abrir PR (y cierre al mergear):** **NUNCA** hacer `git push` ni abrir un PR sin un Issue asociado en GitHub. Si no existe, crearlo primero (`gh issue create`) con sus labels (Tipo + Semana/Parte según `CONTRIBUTING.md`) y referenciarlo en el PR con `Closes #N` (o `Fixes #N`) y los mismos labels. Al mergear el PR (incluso en `develop`), asegurar que el Issue quede cerrado (lo hace `.github/workflows/close-linked-issue.yml`; verificar con `gh issue view N` o cerrar con `gh issue close N`).
- **No commitear ni trabajar directo en `main`:** partir siempre desde `develop` actualizado creando una rama corta según la tarea (`feat/*`, `docs/*`, `test/*`, `ui/*`, `fix/*`, `release/*`).
- **Destinos de PR:** las ramas de tarea abren PR hacia `develop`; solo `release/*` (o el cierre de un hito completo) promueve cambios hacia `main`.
- **Auditoría de `registro/` y Flyway:** nunca modificar, renombrar ni borrar archivos existentes en `registro/` ni migraciones Flyway ya aplicadas (el workflow `.github/workflows/audit-guard.yml` bloqueará el PR).
- **Skills AIUP con `ejecutar.sh`:** si el cambio involucra `/implement`, `/spring-boot-test`, `/playwright-test`, `/use-case-spec`, `/entity-model` o `/requirements`, primero commitear `docs/` por separado, sincronizar con `develop` (`git rebase origin/develop`) para evitar choques de numeración en `registro/`, y ejecutar `./ejecutar.sh <skill> <args>`.
- **Checks automáticos en PR:** recordar que al abrir el PR correrán `ci.yml` (`./mvnw clean verify` + reporte JaCoCo), `audit-guard.yml` y `spec-lint.yml` (si se modificó `docs/**`).
