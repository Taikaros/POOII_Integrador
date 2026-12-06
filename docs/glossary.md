# Glossary — Talleres

| Term | Definition | Avoid |
|------|------------|-------|
| Bedel | Persona de bedelía que opera la aplicación. Es el único actor. | Usuario, Administrador |
| Taller | Actividad de extensión con nombre, fecha de alta, fecha límite de inscripción, fecha de inicio y cupo que nace abierto y recibe inscripciones hasta la fecha límite inclusive, salvo que el bedel cierre las inscripciones antes. | Curso |
| Fecha de alta | Día en que el bedel da de alta el taller. La registra el sistema con el reloj de la aplicación; no se carga en el formulario. | Fecha de creación, Fecha de registro |
| Fecha límite de inscripción | Último día, inclusive, en que el taller admite inscripciones. Es posterior a la fecha de alta y no posterior a la fecha de inicio. | Fin de inscripción |
| Fecha de inicio | Día en que se dicta el taller. No puede ser anterior a la fecha límite de inscripción. | Fecha del taller, Comienzo |
| Participante | Persona que se inscribe a un taller, identificada por nombre y documento. | Alumno, Cliente |
| Inscripción | Vínculo entre un participante y un taller. Es vigente hasta que se cancela; cancelada queda como constancia sin vigencia. | Anotación, Registro, Reserva |
| Cupo | Cantidad máxima de inscripciones vigentes que admite un taller. Entero mayor que cero y menor o igual que cien. | Capacidad, Vacante |
| Documento | Dato que identifica a un participante y distingue si la misma persona ya está vigente en el taller. | DNI, Cédula |
| Cierre de inscripciones | Acción del bedel que impide nuevas inscripciones en un taller mientras la fecha límite de inscripción no haya vencido. Es definitivo: el taller cerrado no vuelve a abrirse ni recibe inscripciones. | Clausura, Suspensión |
| Filtro por fecha de inicio | Acotación opcional del listado de talleres por rango de fechas de inicio, con una fecha «desde», una fecha «hasta» o ambas, inclusivas sobre la fecha de inicio. | Búsqueda por rango |
| Exportación CSV | Archivo de texto descargable con el encabezado `Nombre,Documento` y una fila por cada inscripto vigente del taller elegido, para abrirlo con una planilla de cálculo. | Exportación Excel, Descarga de planilla |
