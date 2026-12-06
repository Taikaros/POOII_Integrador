# ADR-012: Filtros, paginación y exportación CSV en la consulta

**Estado:** Aceptada
**Fecha:** 2026-12-05

## Contexto

UC-004 «Consultar inscriptos» muestra hoy, en `GET /talleres`, un único
selector con todos los talleres y, al elegir uno, la tabla de sus inscriptos
vigentes. La Parte 5 agrega la extensión optativa «Filtros y exportación»: el
bedel necesita acotar los talleres por rango de fechas de inicio, recorrer el
listado paginado y descargar los inscriptos del taller elegido en un archivo
CSV. El esquema actual ya tiene `Taller.fechaInicio`, así que la extensión no
requiere columnas ni migraciones nuevas.

También hay que decidir cómo se desacopla el formato de exportación de la lógica
de consulta, sin romper la organización por capa de ADR-005 ni el comportamiento
de ADR-006 cuando el taller no existe.

## Decisión

### Filtro por rango de fechas de inicio

- `GET /talleres` acepta los parámetros opcionales `desde` y `hasta`, ambos
  `LocalDate` en formato ISO (`AAAA-MM-DD`) y ambos inclusivos sobre
  `Taller.fechaInicio`.
- Las combinaciones válidas son: sin fechas (todos los talleres), solo `desde`
  (fecha de inicio mayor o igual), solo `hasta` (fecha de inicio menor o igual)
  o ambas (rango cerrado).
- Si `desde` es posterior a `hasta`, el sistema no ejecuta la consulta y muestra
  en la misma pantalla el mensaje en español «La fecha "desde" no puede ser
  posterior a la fecha "hasta".», conservando los valores ingresados (NFR-002).
  Un rango inválido no se interpreta como «sin resultados».
- El filtro solo acota la lista de talleres que se ofrece para consultar; no
  cambia las reglas de UC-004 sobre los inscriptos (BR-001 y BR-002).
- La consulta se resuelve en la base con un método del repositorio que recibe
  las dos fechas anulables y un `Pageable`; una única consulta JPQL con
  comparaciones condicionadas alcanza para las cuatro combinaciones. No se
  filtran los talleres en memoria.

### Paginación del listado

- `GET /talleres` recibe el parámetro `page` (base 0, como en Spring Data) y
  arma un `PageRequest` con tamaño fijo `10` y orden por `id` ascendente. La
  pantalla muestra la numeración de página en base 1.
- El tamaño no se toma de la petición: queda fijo en una constante de la capa
  correspondiente para que un parámetro externo no altere la respuesta ni el
  costo de la consulta.
- Al cambiar de página o elegir un taller se conservan los parámetros `desde`,
  `hasta` y `tallerId` vigentes, de modo que el filtro no se pierda durante la
  navegación.
- Sin parámetros, la pantalla mantiene el comportamiento esperado de UC-004:
  primera página, sin filtro y los talleres ordenados por `id`.

### Descarga CSV

- La descarga se expone en `GET /talleres/{id}/inscriptos.csv`.
- La respuesta usa `Content-Type: text/csv; charset=UTF-8` y
  `Content-Disposition: attachment; filename="inscriptos-<id>.csv"`.
- El archivo tiene el encabezado `Nombre,Documento` y una fila por cada
  inscripción vigente del taller, con el nombre y el documento que también
  muestra la pantalla (UC-004 BR-001 y BR-002). Los valores que contienen coma,
  comilla o salto de línea se escapan entre comillas dobles según la convención
  CSV; el contenido se escribe en UTF-8.
- La exportación es de solo lectura: no crea, modifica ni elimina datos.
- Se mantiene ADR-006: el controlador reutiliza `ConsultaService.consulta(id)`,
  que devuelve `Optional<ConsultaResultado>`. Si el taller no existe, responde
  `redirect:/talleres`, igual que el flujo de consulta, en lugar de introducir
  un 404 específico de la descarga.

### Patrón Strategy para el formato de exportación

- En la capa `service` (ADR-005) se define la interfaz
  `ExportadorInscriptos` con una operación de exportación sobre el resultado de
  la consulta (`ConsultaResultado`).
- `ExportadorCsv` es la implementación concreta y se registra como componente
  de Spring. Es la única clase que conoce el formato CSV: encabezado, escape,
  separadores y codificación.
- `ConsultaService` depende de la interfaz `ExportadorInscriptos`, no de
  `ExportadorCsv`, y expone una operación de exportación que reutiliza
  `consulta(id)` y delega la serialización en la estrategia. El controlador
  resuelve el `Optional` y arma la respuesta HTTP con los encabezados, sin
  conocer el formato.
- La interfaz y su implementación quedan en `service`, de modo que la prueba
  ArchUnit de ADR-005 sigue verificando el mismo esquema de capas y no aparece
  una dependencia nueva desde `controller` hacia una implementación concreta.

## Consecuencias

- No hay cambios de esquema ni migración Flyway: `fecha_inicio` ya existe.
- La pantalla `/talleres` conserva su ruta y su selección de taller; suma el
  filtro, la navegación entre páginas y el enlace de descarga del taller
  elegido.
- El formato de exportación se puede reemplazar o ampliar (por ejemplo, otra
  implementación de `ExportadorInscriptos`) sin modificar `ConsultaService` ni
  el controlador.
- Las pruebas posteriores deben cubrir: filtro por `desde`, por `hasta` y por
  ambos; rango inválido con mensaje y datos conservados; tamaño y orden de la
  página; contenido, encabezados y codificación del CSV; y redirección a
  `/talleres` cuando el taller no existe.
- Un listado vacío por filtro no es un error: la pantalla lo informa como
  listado sin talleres y conserva los filtros ingresados.

## Alternativas consideradas

- **Filtrar y paginar en memoria:** evita tocar el repositorio, pero carga todos
  los talleres y contradice NFR-001 a medida que crece el padrón; Spring Data
  `Pageable` ya resuelve el corte en la base.
- **`Specification` para armar el filtro dinámico:** es más flexible, pero para
  dos fechas anulables agrega clases y complejidad; una consulta JPQL con
  parámetros opcionales cubre las cuatro combinaciones.
- **Tamaño de página elegible por el bedel:** da más control, pero expone la
  respuesta a tamaños arbitrarios y no lo pide la extensión; un valor fijo de 10
  mantiene el listado legible y previsible.
- **Responder 404 cuando el taller no existe:** es más «REST», pero rompe el
  comportamiento de ADR-006 y la continuidad de la pantalla de consulta; el
  redirect a `/talleres` mantiene un único flujo para el bedel.
- **Armar el CSV en el controlador o dentro de `ConsultaService`:** evita una
  interfaz, pero mezcla el formato con la capa web o con la lógica de consulta y
  obliga a tocar esas clases para agregar otro formato; Strategy deja el formato
  aislado en una implementación.
- **Exportar también las inscripciones canceladas:** daría una historia
  completa, pero contradice UC-004 BR-001; el archivo debe contener únicamente
  los inscriptos vigentes.
