# Use Case: Cerrar la inscripción de un taller

## Overview

**Use Case ID:** UC-005  
**Use Case Name:** Cerrar la inscripción de un taller  
**Primary Actor:** Bedel  
**Goal:** Cerrar las inscripciones de un taller antes de la fecha límite para que no reciba nuevas inscripciones  
**Trigger:** El bedel decide cerrar las inscripciones de un taller  
**Status:** Approved  

**Requirements:** [FR-005, NFR-001, NFR-002, C-001, C-002, C-003, C-004](../requirements.md)

## Preconditions

- Existe al menos un taller dado de alta por UC-001.

## Main Success Scenario

1. El bedel solicita cerrar las inscripciones de un taller.
2. El sistema muestra los talleres con inscripción abierta.
3. El bedel elige el taller y confirma el cierre.
4. El sistema deja el taller en estado cerrado y muestra la confirmación.

## Alternative Flows

### A1: No hay talleres con inscripción abierta

**Trigger:** Ningún taller tiene las inscripciones abiertas (step 2)  
**Flow:**

1. El sistema muestra un mensaje en español que indica que no hay talleres con inscripción abierta.
2. Use case ends.

### A2: El taller ya no está abierto

**Trigger:** El taller elegido ya está cerrado o su fecha límite de inscripción venció (step 4)  
**Flow:**

1. El sistema muestra un mensaje en español que indica que el taller ya no tiene las inscripciones abiertas.
2. Use case ends.

### A3: El taller cambió durante la confirmación

**Trigger:** El taller cambió entre la elección y la confirmación y el cierre no puede decidirse sobre datos actualizados (step 4)  
**Flow:**

1. El sistema muestra un mensaje en español que indica que el taller cambió y las inscripciones no se cerraron.
2. Use case ends.

### A4: El bedel abandona el cierre

**Trigger:** El bedel decide no cerrar las inscripciones de ningún taller (step 3)  
**Flow:**

1. El sistema descarta el cierre.
2. Use case ends.

## Postconditions

### Success Postconditions

- El taller queda en estado cerrado.
- El taller no recibe nuevas inscripciones.
- Las inscripciones vigentes y la fecha límite de inscripción del taller no cambian.

### Failure Postconditions

- Ningún taller cambia de estado.
- Las inscripciones vigentes existentes no se modifican.

## Business Rules

### BR-001: Talleres que se pueden cerrar

Solo se cierran talleres con las inscripciones abiertas: estado abierto y fecha límite de inscripción no vencida.

### BR-002: Cierre definitivo

Un taller cerrado no vuelve a abrirse. El cierre no se revierte.

### BR-003: Sin inscripciones nuevas

Un taller cerrado no recibe inscripciones nuevas aunque la fecha límite de inscripción no haya vencido.

### BR-004: Inscriptos y fecha límite conservados

El cierre no cancela inscripciones vigentes ni modifica la fecha límite de inscripción del taller.
