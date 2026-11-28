# ADR-005: Los paquetes se organizan por capa

**Estado:** Aceptada
**Fecha:** 2026-11-27

## Contexto

El proyecto tiene hoy un paquete por caso de uso bajo `edu.unam.talleres`:
`alta`, `inscribir`, `cancelar`, `consultar` e `inicio`. Esa organización produce
un ciclo entre paquetes: `alta` usa `inscribir` (la entidad `Taller` crea
`Inscripcion` y lanza `InscripcionException`) e `inscribir` usa `alta`
(`InscripcionService` y `InscripcionRepository` necesitan `Taller` y
`TallerRepository`). `cancelar` y `consultar` importan a los dos. El mismo
concepto se reparte entre paquetes y aparecen dependencias cruzadas sin un
límite claro.

La convención de paquetes publicada en `AGENTS.md` y en la copia local del skill
`implement` describe esa organización antigua. Si no se actualiza junto con esta
decisión, una corrida posterior del skill reintroduce los paquetes por caso de
uso.

## Decisión

- Los paquetes se organizan por capa bajo `edu.unam.talleres`:
  `controller`, `service`, `model`, `repository` y `dto`.
- `model` contiene las entidades JPA (`Taller`, `Inscripcion`) y las excepciones
  de dominio (`TallerException`, `InscripcionException`).
- `repository` contiene `TallerRepository` e `InscripcionRepository`.
- `service` contiene los servicios de aplicación de los casos de uso.
- `dto` contiene los formularios y opciones que se pasan a las plantillas
  (`FormularioAltaTaller`, `FormularioInscripcion`, `FormularioCancelacion`,
  `ConsultaFormulario`, `TallerOpcion`, `InscripcionOpcion`, `InscriptoOpcion` y
  `ConsultaResultado`).
- `controller` contiene los controladores MVC de los casos de uso y de la
  pantalla de inicio.
- La clase de arranque `TalleresApplication` permanece en el paquete raíz
  `edu.unam.talleres`.
- Las plantillas JTE actualizan los nombres completos en sus directivas `@param`
  para apuntar a los DTOs en la capa `dto`.
- Esta reorganización no cambia ningún comportamiento: reglas, mensajes,
  rutas, nombres de vista ni esquema de la base.

## Consecuencias

- Desaparece el ciclo entre `alta` e `inscribir`: la dependencia entre entidades
  queda dentro de `model` y los servicios y repositorios dependen de `model` y
  `repository`.
- Una prueba ArchUnit verifica que no hay ciclos entre paquetes y que cada capa
  solo usa las que le corresponden.
- El diff de este cambio debe mostrar solamente clases movidas, imports y
  directivas `@param` de plantillas. Cualquier cambio de comportamiento se
  revierte.
- `AGENTS.md` y `.opencode/skills/implement/SKILL.md` pasan a describir esta
  convención, de modo que las corridas posteriores de `/implement` no contradigan
  la decisión.
- No se crean módulos Maven nuevos: el proyecto sigue siendo un único módulo.
