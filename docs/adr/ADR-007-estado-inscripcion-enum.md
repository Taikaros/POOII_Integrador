# ADR-007: El estado de la inscripción es un enum

**Estado:** Aceptada
**Fecha:** 2026-11-27

## Contexto

`Inscripcion.estado` es un `String` con las constantes `VIGENTE` y `CANCELADA`.
Cualquier texto puede asignarse al campo y los repositorios aceptan `String`
como parámetro, así que un valor mal escrito no se detecta hasta que se consulta
la base. El dominio pierde la garantía de que solo existen dos estados.

## Decisión

- Se crea `edu.unam.talleres.model.EstadoInscripcion` con los valores
  `VIGENTE` y `CANCELADA`.
- `Inscripcion.estado` pasa a ser `EstadoInscripcion`, anotado con
  `@Enumerated(EnumType.STRING)` para que la columna `estado` siga guardando
  exactamente `'VIGENTE'` o `'CANCELADA'`.
- Los repositorios y servicios usan el enum en sus firmas y consultas.
- `Inscripcion.VIGENTE` e `Inscripcion.CANCELADA` pasan a ser alias del enum,
  para que el código que ya los usa como nombre de negocio siga legible.
- No hay migración nueva: la columna y su `CHECK` no cambian.

## Consecuencias

- El compilador impide estados que no estén en el enum.
- Las pruebas que leen la columna con JDBC comparan contra el nombre del enum
  (`.name()`), porque por JDBC el valor sigue siendo un `String`.
- El comportamiento de los casos de uso y lo que ve el bedel no cambian.
