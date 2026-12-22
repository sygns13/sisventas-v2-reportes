# CLAUDE.md — sisventas-v2/reportes

Guía para Claude Code en este repo. Spec: [`../../.specs/12-reportes/`](../../.specs/12-reportes/) (requirements, design, tasks). Modelo de lectura: ADR-006. Stack y concurrencia: ADR-007. Eventos: ADR-015. Migración: ADR-017. Estructura de repos: ADR-018 (`../../.specs/adr/`).

## Qué es

Reportes de la v2 (Java 21, Spring Boot, JasperReports 7): proyecciones `rpt_*` alimentadas por eventos NATS, reportes PDF/XLSX, representaciones impresas (tickets de 75 mm y A4), subgrafo GraphQL analítico y gRPC `HistoricoVentas` (diferido con `15`).

## Comandos

- `gitleaks detect` — escaneo de secretos.
- Pendiente: compilar, probar, lint y levantar el servicio (T3).

## Arquitectura

- Pendiente (design §1): `proyecciones/`, `consultas/`, `jasper/`, `qr/`, `letras/` (T3–T8).

## Reglas de oro

- No modificar nada fuera de `sisventas-v2/`. El legado (`Angular-Frontend`, `Java-Backend`, `bd`) es solo lectura.
- Sin secretos en git: `.env`, certificados y llaves están en `.gitignore`; `gitleaks detect` debe salir limpio. No copiar secretos del legado.
- E/S no bloqueante, deadlines y cancelación (ADR-007). Multiempresa: tenant del token + RLS (ADR-005); un reporte nunca mezcla tenants (REP-R3).
- El modelo de lectura es derivado: ninguna escritura de negocio (REP-R1). Importes en `numeric`, sin recalcular lo que ya viene calculado (REP-R2).
- Plantillas sin SQL (patrón bean) y precompiladas en el *build*; nunca `ResourceUtils` ni compilación por petición.
- Si una decisión no está en la spec o en una ADR aceptada: detenerse y preguntar.
- Rama principal `master`. Una tarea de `tasks.md` = una rama `tarea/<spec>-<Tn>` = un PR. Commits convencionales. Sin merge sin revisión del usuario.
- Al terminar una tarea: marcar la casilla en `.specs/<spec>/tasks.md`, actualizar `trazabilidad.md`/`preguntas.md` si corresponde y este archivo si cambian comandos o convenciones.
