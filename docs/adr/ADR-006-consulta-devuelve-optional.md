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
- El controlador de UC-004 resuelve el `Optional` y mantiene el comportamiento
  que ya tiene hoy cuando el taller no existe: vuelve a la lista de talleres,
  sin crear ni modificar datos. Esta mejora no cambia lo que ve el bedel.
- El tipo del DTO y la pantalla no cambian: el `Optional` se resuelve antes de
  armar el modelo de la vista.

## Consecuencias

- La ausencia del taller pasa a estar explicada en la firma del método.
- La prueba del servicio verifica que el `Optional` está vacío para un id
  inexistente; la prueba del controlador sigue verificando la redirección a la
  lista de talleres.
- Esta decisión no cambia ninguna regla de negocio ni ninguna pantalla que ya
  estuviera funcionando: solo reemplaza el `null` por un `Optional`.
