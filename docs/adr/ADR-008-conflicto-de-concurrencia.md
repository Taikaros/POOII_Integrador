# ADR-008: El conflicto de concurrencia se traduce a una excepción de dominio

**Estado:** Aceptada
**Fecha:** 2026-12-03

## Contexto

ADR-003 decidió que, si la versión del taller cambió, la operación falla con una
excepción de dominio y la transacción no confirma nada. La implementación
anterior no cumplía esa consecuencia: `InscripcionController` y
`CancelacionController` capturaban
`org.springframework.orm.ObjectOptimisticLockingFailureException`, una excepción
de persistencia. Eso acoplaba la capa web a Spring/JPA y dejaba el mensaje de
negocio fuera del dominio.

Además, el conflicto no salta en la línea que ejecuta `save`: Hibernate lo
detecta al hacer `flush` o al confirmar la transacción, es decir, después de que
el método `@Transactional` del servicio retorna. Si la traducción se hiciera
solo alrededor de la llamada al servicio, el controlador seguiría recibiendo la
excepción de Spring.

## Decisión

- Se agrega `edu.unam.talleres.model.ConflictoDeConcurrenciaException`, que
  extiende `RuntimeException` y transporta el mensaje de negocio junto con la
  causa original.
- `InscripcionService.inscribir` y `CancelacionService.cancelar` fuerzan el
  `flush` del repositorio dentro de su propia transacción, después de guardar.
  Así el conflicto optimista se produce antes de salir del borde transaccional
  y puede traducirse en el servicio.
- Alrededor de ese `flush`, los servicios capturan
  `OptimisticLockingFailureException` (incluida
  `ObjectOptimisticLockingFailureException`) y lanzan
  `ConflictoDeConcurrenciaException` conservando la causa.
- Los controladores capturan únicamente excepciones de dominio
  (`TallerException`, `InscripcionException`,
  `ConflictoDeConcurrenciaException`). No importan ni conocen excepciones de
  Spring/JPA.
- El mensaje visible no cambia: UC-002 A4 muestra «El taller cambió y la
  inscripción no quedó hecha.» y UC-003 A1 muestra «La inscripción ya no está
  vigente.».
- La transacción sigue siendo la del servicio (ADR-001) y el bloqueo sigue
  siendo optimista (ADR-003).

## Consecuencias

- El controlador depende solo del dominio para decidir qué mensaje mostrar.
- El conflicto se traduce de forma determinista dentro del servicio; no depende
  de que el interceptor transaccional lo exponga al controlador.
- El `flush` explícito agrega una escritura por operación, un costo
  despreciable frente a la garantía de consistencia.
- Una prueba con dos hilos reales sobre el mismo taller verifica que una
  inscripción gana y la otra recibe la excepción de dominio, sin mocks.

## Alternativas consideradas

- **Capturar en el controlador** (situación anterior): funciona porque el
  controlador está fuera de la transacción, pero obliga a la capa web a conocer
  Spring/JPA y no cumple ADR-003.
- **Traducir con un `TransactionSynchronization` después del commit**: permite
  distinguir confirmación de rollback, pero agrega complejidad y el mensaje
  llegaría demasiado tarde para armar el modelo de la vista.
- **Usar `TransactionTemplate` en un servicio de fachada sin transacción**:
  duplica el borde transaccional y contradice ADR-001.
