# ADR-011: El cierre de inscripciones ocupa `/talleres/cerrar` en la barra lateral

**Estado:** Aceptada
**Fecha:** 2026-12-03

## Contexto

ADR-004 fija el marco de pantalla compartido y enumera los destinos de la barra
lateral. La Parte 5 agrega UC-005 «Cerrar la inscripción de un taller», que
necesita una pantalla propia: elegir un taller con las inscripciones abiertas y
confirmar el cierre. El catálogo de ADR-004 no incluye esa pantalla y no dice con
qué botón ni con qué ruta se llega a ella.

## Decisión

- La pantalla de UC-005 se dibuja dentro de `layout/marco.jte`, como toda
  pantalla (ADR-004), con `activo = "cerrar"`.
- La barra lateral suma un sexto destino al catálogo de ADR-004:

  | Botón | Ruta | `activo` |
  |-------|------|----------|
  | Cerrar inscripciones | `/talleres/cerrar` | `cerrar` |

- El formulario de la pantalla confirma el cierre contra la misma ruta
  (`POST /talleres/cerrar`), igual que las pantallas de UC-002 y UC-003.
- ADR-004 sigue vigente en todo lo demás. Esta ADR amplía su catálogo de
  destinos; no la reemplaza ni cambia su decisión sobre el marco.

## Consecuencias

- El bedel llega al cierre desde la barra lateral, sin recordar una URL.
- La ruta cuelga de `/talleres`, junto al alta y la consulta, porque la acción
  opera sobre un taller.
- La pantalla de consulta conserva `/talleres` y no comparte plantilla con la de
  cierre: son dos casos de uso distintos.
- Si otro caso de uso necesita una pantalla nueva, debe ampliar el catálogo con
  otra ADR en lugar de editar ADR-004.

## Alternativas consideradas

- **Editar la tabla de ADR-004**: es la vía más corta, pero una decisión
  aceptada solo se cambia con una ADR que la reemplace, y aquí el marco no
  cambia: solo se agrega un destino.
- **Reutilizar `/talleres` con una acción de cierre**: mezcla dos casos de uso en
  la misma ruta y obliga a la pantalla de consulta a conocer el cierre.
- **Colgar el cierre de `/inscripciones`**: el cierre es una propiedad del
  taller, no de una inscripción; la ruta quedaría fuera de su recurso.
- **Una ruta de primer nivel `/cierre`**: rompe la agrupación por recurso que ya
  usan `/talleres/nuevo`, `/talleres/cerrar` y `/talleres`.
