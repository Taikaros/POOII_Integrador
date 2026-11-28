# ADR-006: La consulta devuelve Optional

**Estado:** Aceptada
**Fecha:** 2026-11-27

## Contexto

`ConsultaService.consulta(Long)` termina con `.orElse(null)`. Cuando el bedel
pide consultar un taller que ya no existe, el servicio devuelve `null` y el
controlador debe acordarse de comprobarlo. Un `null` no documenta la ausencia
en la firma y es una fuente de `NullPointerException` en cualquier llamador
nuevo.

## Decisión

- `ConsultaService.consulta(Long)` devuelve `Optional<ConsultaResultado>`.
- El controlador de UC-004 decide qué mostrar cuando el `Optional` está vacío:
  el mismo mensaje de «taller no válido» que ya usa la aplicación cuando el
  taller elegido no existe, sin crear ni modificar datos.
- El tipo del DTO y la pantalla no cambian: el `Optional` se resuelve antes de
  armar el modelo de la vista.

## Consecuencias

- La ausencia del taller pasa a estar explicada en la firma del método.
- El flujo alternativo correspondiente de UC-004 se prueba con un id inexistente
  y verifica el mensaje en la vista, no solo el valor devuelto por el servicio.
- Esta decisión no cambia ninguna regla de negocio ni ninguna pantalla que ya
  estuviera funcionando: solo reemplaza el `null` por un `Optional`.
