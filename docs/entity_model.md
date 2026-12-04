# Entity Model

## Entity Relationship Diagram

```mermaid
erDiagram
    TALLER ||--o{ INSCRIPCION : "recibe"
```

### TALLER

Actividad de extensión con nombre, fecha de alta, fecha límite de inscripción, fecha de inicio, cupo y estado; nace abierta y recibe inscripciones hasta la fecha límite inclusive, salvo que el bedel las cierre antes.

| Attribute | Description | Data Type | Length/Precision | Validation Rules |
|-----------|-------------|-----------|------------------|------------------|
| id | Identificador único del taller | Long | 19 | Primary Key, Sequence |
| nombre | Nombre del taller | String | 100 | Not Null |
| fecha_alta | Fecha en que el taller fue dado de alta | Date | - | Not Null |
| fecha_limite | Último día inclusive para inscribirse | Date | - | Not Null |
| fecha_inicio | Fecha en que se dicta el taller | Date | - | Not Null |
| cupo | Cantidad máxima de inscripciones vigentes | Integer | 10 | Not Null, Min: 1, Max: 100 |
| estado | Estado de las inscripciones del taller | String | 20 | Not Null, Values: ABIERTO, CERRADO |
| version | Versión para bloqueo optimista | Long | 19 | Not Null |

### INSCRIPCION

Vínculo entre un participante y un taller, vigente hasta su cancelación.

| Attribute | Description | Data Type | Length/Precision | Validation Rules |
|-----------|-------------|-----------|------------------|------------------|
| id | Identificador único de la inscripción | Long | 19 | Primary Key, Sequence |
| taller_id | Taller al que pertenece la inscripción | Long | 19 | Not Null, Foreign Key (TALLER.id) |
| nombre | Nombre del participante | String | 100 | Not Null |
| documento | Documento que identifica al participante | String | 9 | Not Null |
| estado | Vigencia de la inscripción | String | 20 | Not Null, Values: VIGENTE, CANCELADA |

**Constraints:** `fecha_alta < fecha_limite <= fecha_inicio`. La cantidad de inscripciones en estado VIGENTE de un taller no supera su cupo. El par taller y documento es único entre inscripciones en estado VIGENTE. Solo una inscripción en estado VIGENTE puede pasar a CANCELADA. La inscripción se admite hasta `fecha_limite` inclusive. El cierre de inscripciones es definitivo: un taller en estado CERRADO no vuelve a ABIERTO ni admite inscripciones aunque no haya vencido la fecha límite.
