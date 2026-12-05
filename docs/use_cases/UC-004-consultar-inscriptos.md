# Use Case: Consultar inscriptos

## Overview

**Use Case ID:** UC-004  
**Use Case Name:** Consultar inscriptos  
**Primary Actor:** Bedel  
**Goal:** Consultar y, si lo necesita, descargar los inscriptos vigentes de un taller para saber quién sigue inscripto  
**Trigger:** El bedel solicita consultar los inscriptos de un taller  
**Status:** Approved  

**Requirements:** [FR-004, FR-006, FR-007, FR-008, FR-009, NFR-001, NFR-002, C-001, C-002, C-003, C-004, C-005, C-006](../requirements.md)

## Preconditions

_Ninguna — el bedel puede consultar los inscriptos en cualquier momento._

## Main Success Scenario

1. El bedel abre la consulta de inscriptos.
2. El sistema muestra la primera página del listado de talleres, de a diez talleres y ordenado por identificador ascendente, con los campos «desde» y «hasta» para filtrar por fecha de inicio.
3. El bedel recorre el listado y, si lo necesita, lo filtra por fecha de inicio hasta encontrar el taller.
4. El bedel elige el taller.
5. El sistema muestra los inscriptos vigentes del taller con su nombre y documento.

## Alternative Flows

### A1: Rango de fechas inválido

**Trigger:** La fecha «desde» es posterior a la fecha «hasta» (step 3)  
**Flow:**

1. El sistema no aplica el filtro y muestra el mensaje en español «La fecha "desde" no puede ser posterior a la fecha "hasta".», conservando las fechas ingresadas.
2. Use case continues at step 3.

### A2: El listado no tiene talleres

**Trigger:** No hay talleres dados de alta o ninguno coincide con el filtro por fecha de inicio (step 3)  
**Flow:**

1. El sistema muestra un mensaje en español que indica que no hay talleres para mostrar, conservando las fechas ingresadas.
2. Use case continues at step 3.

### A3: El taller elegido ya no existe

**Trigger:** El taller elegido ya no existe (step 4)  
**Flow:**

1. El sistema vuelve a mostrar el listado de talleres, sin crear, modificar ni eliminar datos.
2. Use case continues at step 4.

### A4: Taller sin inscriptos vigentes

**Trigger:** El taller no tiene inscripciones vigentes (step 5)  
**Flow:**

1. El sistema muestra un mensaje en español que indica que el taller no tiene inscriptos vigentes.
2. Use case ends.

### A5: Descargar los inscriptos en CSV

**Trigger:** El bedel solicita descargar en un archivo CSV los inscriptos del taller elegido (step 5)  
**Flow:**

1. El sistema entrega un archivo CSV con el encabezado `Nombre,Documento` y una fila por cada inscripto vigente del taller, con su nombre y documento.
2. Use case ends.

### A6: El bedel abandona la consulta

**Trigger:** El bedel decide no consultar ningún taller (step 3)  
**Flow:**

1. El sistema descarta la consulta y las fechas ingresadas.
2. Use case ends.

## Postconditions

### Success Postconditions

- El bedel conoce los inscriptos vigentes del taller elegido.
- Si el bedel solicitó la descarga, obtiene un archivo CSV con el encabezado `Nombre,Documento` y una fila por cada inscripto vigente del taller.

### Failure Postconditions

- No se crea, modifica ni elimina ningún taller ni ninguna inscripción.
- Un rango de fechas inválido nunca se presenta como un listado sin resultados.

## Business Rules

### BR-001: Solo vigentes

La consulta y la exportación incluyen únicamente las inscripciones en estado vigente. Las canceladas no aparecen.

### BR-002: Datos mostrados

De cada inscripto vigente se muestran el nombre y el documento.

### BR-003: Talleres consultables

El listado de talleres incluye todos los talleres dados de alta, estén abiertos o cerrados, y no depende del vencimiento de la fecha límite de inscripción.

### BR-004: Filtro por fecha de inicio

El filtro es opcional. El bedel puede indicar solo la fecha «desde», solo la fecha «hasta» o ambas; el rango es inclusivo sobre la fecha de inicio del taller. Sin fechas, el listado muestra todos los talleres. Las fechas se ingresan con formato dd/mm/aaaa.

### BR-005: Rango de fechas inválido

Si la fecha «desde» es posterior a la fecha «hasta», el sistema no aplica el filtro, muestra el mensaje en español «La fecha "desde" no puede ser posterior a la fecha "hasta".» y conserva las fechas ingresadas. Un rango inválido no se interpreta como un listado sin resultados.

### BR-006: Paginación

El listado de talleres se muestra de a diez talleres por página, ordenado por identificador ascendente, y la pantalla numera las páginas desde 1. El tamaño de página es fijo. Al cambiar de página o elegir un taller se conservan la fecha «desde», la fecha «hasta» y el taller elegido.

### BR-007: Exportación CSV

La descarga entrega un archivo CSV con el encabezado `Nombre,Documento` y una fila por cada inscripto vigente del taller elegido. Los valores que contienen coma, comilla o salto de línea se escapan entre comillas dobles. El archivo se descarga con el nombre `inscriptos-<id>.csv`, donde `<id>` es el identificador del taller.

### BR-008: Consulta de solo lectura

La consulta, el filtro, la paginación y la exportación no crean, modifican ni eliminan talleres ni inscripciones.
