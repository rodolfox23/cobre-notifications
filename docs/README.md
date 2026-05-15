# Guía de documentación

**Quién es qué:** Los Markdown de `docs/` que enlaza esta guía (formal, vista del código, ADR, seguridad, API, diagramas y apoyo automatizado) son **parte de la solución entregada** para el case. La carpeta [`arquitectura/entrega/`](arquitectura/entrega/) reúne **PDF y LaTeX de referencia** (PRD, DDD, UML, etc.): material de **contexto de producto** asociado al dominio Cobre; **no** sustituye ese texto ni el código como criterio principal de evaluación. El **enunciado oficial** del case lo publica Cobre por su canal (p. ej. PDF en inglés).

**Orden sugerido** (de arquitectura a operación):

1. [Documento formal](arquitectura/01-formal/Cobre_Notification_System_Architecture.md) — diseño completo; [PDF](arquitectura/01-formal/Cobre_Notification_System_Architecture.pdf) como exportación opcional.
2. [Vista del código](arquitectura/02-sistema/architecture.md) — hexagonal y flujos.
3. [Diagramas](arquitectura/03-diagramas/design-diagrams.md) — Mermaid (y `.puml` en la misma carpeta).
4. [ADR](arquitectura/02-sistema/architecture-decisions.md) · [Seguridad](arquitectura/02-sistema/security.md)
5. [Contrato API](api.md)

**Case:** [Apoyo automatizado](apoyo-automatizado-desarrollo.md) y [capturas](evidencia/).

**Qué mirar si evalúas el case (lista corta):**

- **Tarea 1 — Diseño** (escala, resiliencia, C4/UML): formal → architecture → diagramas. **Contexto de producto** (historias, métricas, RNF amplios): PDF PRD/DDD en [`arquitectura/entrega/`](arquitectura/entrega/) — referencia; no reemplaza el documento formal.
- **Tarea 2 — Implementación** (hexagonal, endpoints, `notification_events.json`): código bajo `com.testprogramacion.notifications` y [api.md](api.md).
- **Tarea 3 — OWASP** (≥3 riesgos + mitigaciones): [security.md](arquitectura/02-sistema/security.md).
- **Uso de IA** (prompts / capturas): apoyo automatizado + carpeta `evidencia/`.
- **Proceso** (GitHub, último commit antes de la fecha de entrega): no está desarrollado en esta guía; depende de cómo se publique el repositorio y del calendario de entrega.

**Material de referencia:** en [`arquitectura/entrega/`](arquitectura/entrega/) están **PRD**, **DDD**, **UML** y fuentes LaTeX/PDF alineadas al dominio Cobre (contexto y requisitos ampliados). **Lo central para evaluar** está en el **documento formal**, el **código** y los **ADR**. Para métricas o historias de usuario más amplias, se puede **revisar** esos PDF.

**Opcional:** repasar `entrega/` junto al enunciado del case en inglés.

**PDF del documento formal:** lo que se edita y versiona es el `.md`; el `.pdf` es solo una copia exportada **si piden entregar en PDF**. Desde la raíz del repositorio (donde está `build.gradle`), con [Pandoc](https://pandoc.org/) y motor TeX si aplica:  
`pandoc docs/arquitectura/01-formal/Cobre_Notification_System_Architecture.md -o docs/arquitectura/01-formal/Cobre_Notification_System_Architecture.pdf`  
Si no hay motor TeX, lo más simple es **exportar a PDF** desde el editor (Markdown PDF, Typora, etc.).

[Volver al README del repositorio](../README.md)
