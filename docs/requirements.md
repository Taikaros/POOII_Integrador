# Requirements — Talleres

Source: `docs/vision.md`. Single actor (bedel), no login.
Project convention: user stories in Spanish as
`Como [rol], quiero [objetivo] para que [beneficio].`

## Functional Requirements

| ID | Title | User Story | Priority | Status |
|----|-------|------------|----------|--------|
| FR-001 | Dar de alta un taller | Como bedel, quiero dar de alta un taller con nombre, fecha límite de inscripción, fecha de inicio y cupo para que los participantes puedan inscribirse hasta la fecha límite. | High | Open |
| FR-002 | Inscribir un participante | Como bedel, quiero inscribir a un participante con nombre y documento en un taller con inscripción abierta y lugar para que quede como inscripto vigente. | High | Open |
| FR-003 | Cancelar una inscripción | Como bedel, quiero cancelar una inscripción vigente para que el lugar vuelva al cupo y se conserve constancia de que existió. | High | Open |
| FR-004 | Consultar inscriptos | Como bedel, quiero consultar los inscriptos vigentes de un taller para que sepa quién sigue inscripto. | High | Open |
| FR-005 | Cerrar las inscripciones de un taller | Como bedel, quiero cerrar las inscripciones de un taller mientras la fecha límite de inscripción no haya vencido para que el taller no reciba nuevas inscripciones. | High | Open |
| FR-006 | Filtrar talleres por fecha de inicio | Como bedel, quiero filtrar el listado de talleres por un rango de fechas de inicio, con una fecha «desde», una fecha «hasta» o ambas, para que encuentre el taller que busco sin recorrer todo el listado. | Medium | Open |
| FR-007 | Validar el rango de fechas | Como bedel, quiero que el sistema me avise en español cuando la fecha «desde» sea posterior a la fecha «hasta» y conserve los valores ingresados, para que corrija el filtro sin volver a escribirlo. | Medium | Open |
| FR-008 | Recorrer el listado paginado | Como bedel, quiero recorrer el listado de talleres de a diez por página, ordenado por identificador ascendente y conservando el filtro aplicado, para encontrar el taller que busco sin perder el contexto. | Medium | Open |
| FR-009 | Exportar inscriptos a CSV | Como bedel, quiero descargar en un archivo CSV los inscriptos vigentes del taller elegido, con su nombre y documento, para abrirlo con una planilla de cálculo. | Medium | Open |

## Non-Functional Requirements

| ID | Title | Requirement | Category | Priority | Status |
|----|-------|-------------|----------|----------|--------|
| NFR-001 | Tiempo de respuesta | Cada página de la aplicación debe responder en menos de 2 segundos en la máquina de bedelía. | Performance | High | Open |
| NFR-002 | Mensajes comprensibles | Todo rechazo de una regla de negocio debe mostrar un mensaje en español en la misma pantalla, sin perder los datos ingresados. | Usability | High | Open |

## Constraints

| ID | Title | Constraint | Category | Source | Priority | Status |
|----|-------|------------|----------|--------|----------|--------|
| C-001 | Plataforma de ejecución | El backend debe ejecutarse en Java 21 con Spring Boot en un único módulo Maven. | Technical | | High | Open |
| C-002 | Persistencia | La persistencia debe usar Spring Data JPA con H2 y migraciones Flyway, con `ddl-auto=validate` y `open-in-view=false`. | Technical | | High | Open |
| C-003 | Presentación | La interfaz debe implementarse con Spring MVC y plantillas JTE con Bootstrap 5.3.3 dentro del marco `layout/marco.jte`. | Technical | | High | Open |
| C-004 | Sin seguridad | La aplicación no debe tener cuentas, contraseñas, roles, sesión ni Spring Security. | Technical | | High | Open |
| C-005 | Tamaño de página fijo | El listado de talleres debe paginarse de a diez talleres por página; el tamaño no debe poder modificarse desde la petición. | Technical | | Medium | Open |
| C-006 | Filtrado y paginación en la base | El filtro por fecha de inicio y la paginación del listado de talleres deben resolverse en la base de datos, sin cargar todos los talleres en memoria. | Technical | | Medium | Open |
