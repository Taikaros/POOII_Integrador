# ADR-010: El cierre de inscripciones es un estado explícito del taller

**Estado:** Aceptada
**Fecha:** 2026-12-03

## Contexto

La Parte 5 del Integrador agrega la extensión «Cerrar inscripciones»: el bedel
cierra la inscripción de un taller antes de la fecha límite y un taller cerrado
no recibe inscripciones nuevas. Hasta ahora la única condición que decidía si un
taller admitía inscripciones era la fecha límite (`Taller.estaAbierta(hoy)`), y
el taller nacía abierto sin otro estado posible (UC-001 BR-003).

El cierre convive con la fecha límite ya existente: no la reemplaza ni la
adelanta. Un taller puede estar cerrado mucho antes de su fecha límite, y la
fecha límite original sigue siendo un dato del taller que la consulta y el alta
necesitan conservar.

## Decisión

- Se define el enum `EstadoTaller` en `model` con los valores `ABIERTO` y
  `CERRADO`, y `Taller` lo persiste como `@Enumerated(EnumType.STRING)` en la
  columna `estado VARCHAR(20) NOT NULL` con `CHECK` de valores.
- `Taller` nace en `ABIERTO`. `Taller.estaAbierta(hoy)` devuelve verdadero solo
  si el estado es `ABIERTO` y «hoy» no supera la fecha límite.
- `Taller.cerrar(hoy)` solo acepta un taller que sigue abierto; si ya está
  cerrado o la fecha límite venció, lanza `TallerException` con un mensaje en
  español. El cierre es definitivo: no existe `reabrir`.
- `Taller.inscribir(...)` distingue el rechazo por estado cerrado («Las
  inscripciones del taller están cerradas.») del rechazo por plazo vencido («El
  plazo de inscripción del taller ya venció.»), para que UC-002 A7 y A6
  informen la causa correcta.
- El cierre se confirma con bloqueo optimista sobre el taller
  (`OPTIMISTIC_FORCE_INCREMENT`, ADR-003 y ADR-008). Si otro movimiento cambió
  el taller entre la elección y la confirmación, se traduce a
  `ConflictoDeConcurrenciaException` (UC-005 A3).
- La migración `V004__add_estado_taller.sql` agrega la columna con
  `DEFAULT 'ABIERTO'` para los talleres existentes y crea el `CHECK`. No se
  editan `V001`–`V003`.

## Consecuencias

- El estado del taller queda en la base y `ddl-auto=validate` lo verifica; la
  regla «un taller cerrado no recibe inscripciones» se prueba sin base con
  `TallerTest`.
- La fecha límite original se conserva y se muestra tal como se cargó; el cierre
  no la reescribe.
- UC-002 deja de ofrecer talleres cerrados y rechaza la inscripción si el taller
  se cierra entre la elección y la confirmación; UC-004 sigue consultando los
  inscriptos de talleres cerrados sin cambios.
- El repositorio necesita una consulta con bloqueo para el cierre
  (`buscarParaCerrar`). Es una consulta nueva, análoga a `buscarParaInscribir`,
  porque cada caso de uso declara explícitamente el bloqueo que necesita.
- Un taller cerrado por error no puede rehabilitarse desde la aplicación: la
  decisión es intencionalmente irreversible y una reapertura exigiría otra ADR.

## Alternativas consideradas

- **Adelantar `fecha_limite` al día anterior**: no requiere migración, pero
  pierde la fecha límite original, no distingue «venció» de «se cerró» y deja un
  taller con una fecha límite falsa en la consulta y en el alta.
- **Un `boolean cerrado`**: ocupa menos que el enum, pero no se valida contra un
  conjunto de valores en la base y no sigue el precedente de ADR-007 para
  `EstadoInscripcion`, que ya modela estados de negocio como enum.
- **Una tabla `cierre_taller` con fecha de cierre**: agrega una relación 1:1 y
  una consulta extra para responder algo que el taller ya puede responder; la
  fecha de cierre no la pide ningún caso de uso.
- **Cerrar sin bloqueo optimista**: dos bedeles podrían cerrar e inscribir a la
  vez sobre datos viejos; el bloqueo del taller es el mismo mecanismo que ya
  usan UC-002 y UC-003.
