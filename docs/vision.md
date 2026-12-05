# El problema

En la facultad, la inscripción a los talleres de extensión se anota en papel o en planillas sueltas. Se supera el cupo, la misma persona queda anotada dos veces y nadie sabe con certeza quién sigue inscripto. El resultado es tiempo perdido en la bedelía y talleres que arrancan con la lista mal armada.

# La visión

Se propone una aplicación web simple que registre cada taller y cada inscripción, y que impida superar el cupo o anotar dos veces a la misma persona. Dar de alta un taller, inscribir, cancelar y consultar la lista debe poder hacerse desde la bedelía, sin planillas.

# Quiénes participan

La aplicación la usa la bedelía, abierta en esa máquina. Hay un solo actor, el bedel. No hay usuarios, contraseñas, roles ni inicio de sesión.

- **Bedel**: da de alta un taller, inscribe a un participante, cancela una inscripción vigente, cierra las inscripciones de un taller y consulta los inscriptos de un taller.

# Los talleres

Cada taller tiene nombre, fecha de alta, fecha límite de inscripción, fecha de inicio y cupo. La fecha de alta la registra el sistema con el reloj de la aplicación. El cupo es un entero mayor que cero. Las fechas cumplen `fechaAlta < fechaLimite <= fechaInicio`. Al darlo de alta, el taller nace abierto y puede recibir inscripciones hasta la fecha límite inclusive, salvo que el bedel cierre las inscripciones antes.

# La inscripción

El bedel inscribe a un participante, con nombre y documento, en un taller con inscripción abierta que todavía tiene lugar. La inscripción se admite hasta la fecha límite inclusive.

Reglas:

- Solo se ofrecen talleres con las inscripciones abiertas: estado abierto y fecha límite de inscripción no vencida.
- No se inscribe si las inscripciones vigentes ya cubren el cupo.
- La misma persona no queda dos veces vigente en el mismo taller. La persona se reconoce por el documento.

# El cierre de inscripciones

El bedel puede cerrar las inscripciones de un taller antes de la fecha límite. Un taller cerrado no recibe nuevas inscripciones, aunque el plazo de inscripción no haya vencido. El cierre es definitivo: un taller cerrado no vuelve a abrirse. El cierre no modifica las inscripciones vigentes ni la fecha límite de inscripción.

# La cancelación

El bedel cancela una inscripción vigente. El lugar vuelve al cupo. La inscripción no se borra: queda registro de que existió y deja de estar vigente. Solo se puede cancelar una inscripción vigente.

# La consulta

El bedel consulta los inscriptos de un taller para saber quién sigue vigente.

Para encontrar el taller, el bedel puede filtrar el listado por rango de fechas de inicio: una fecha «desde», una fecha «hasta» o ambas. Si la fecha «desde» es posterior a la fecha «hasta», el sistema muestra un mensaje de validación en español y conserva los valores ingresados. El listado se recorre paginado, de a diez talleres por página y ordenado por identificador ascendente. Una vez elegido el taller, el bedel ve sus inscriptos vigentes y puede descargarlos en un archivo CSV, con nombre y documento, para abrirlos con una planilla de cálculo.
