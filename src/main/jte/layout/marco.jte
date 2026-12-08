@param gg.jte.Content contenido
@param String activo

<!DOCTYPE html>
<html lang="es">
<head>
    <meta charset="utf-8"/>
    <meta name="viewport" content="width=device-width, initial-scale=1"/>
    <meta name="description" content="PACT — Página Administradora de Creación de Talleres. Gestión de actividades, control de cupos, inscripciones y exportación CSV."/>
    <meta name="theme-color" content="#1C5061"/>
    <meta property="og:type" content="website"/>
    <meta property="og:site_name" content="PACT · Talleres"/>
    <meta property="og:title" content="Talleres (PACT) — Página Administradora de Creación de Talleres"/>
    <meta property="og:description" content="Administración de talleres, control de cupos, inscripciones con asistentes de fecha/DNI, notificaciones Pop y exportación CSV."/>
    <meta property="og:image" content="/og-pact.png"/>
    <meta property="og:image:type" content="image/png"/>
    <meta property="og:image:width" content="1280"/>
    <meta property="og:image:height" content="640"/>
    <meta name="twitter:card" content="summary_large_image"/>
    <meta name="twitter:title" content="Talleres (PACT) — Página Administradora de Creación de Talleres"/>
    <meta name="twitter:description" content="Administración de talleres, control de cupos, inscripciones y exportación CSV."/>
    <meta name="twitter:image" content="/og-pact.png"/>
    <link rel="icon" type="image/svg+xml" href="/logo.svg"/>
    <link rel="icon" type="image/png" sizes="32x32" href="/favicon-32x32.png"/>
    <link rel="alternate icon" href="/favicon.ico"/>
    <link rel="apple-touch-icon" sizes="180x180" href="/apple-touch-icon.png"/>
    <link rel="stylesheet" href="/webjars/bootstrap/5.3.3/css/bootstrap.min.css"/>
    <link rel="stylesheet" href="/estilos.css"/>
    <title>Talleres</title>
</head>
<body class="pact-body">
<div class="pact-topbar">
    <div class="pact-topbar-brand">
        <span class="pact-topbar-dot" aria-hidden="true"></span>
        <span>PACT · Página Administradora de Creación de Talleres</span>
    </div>
    <div class="pact-topbar-actions">
        <span class="pact-topbar-tag">Panel de Administración</span>
        <button type="button" id="toggle-sonido" class="pact-sound-btn" aria-pressed="true" title="Activar o silenciar sonidos de interfaz">
            <svg width="14" height="14" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" focusable="false">
                <polygon points="11 5 6 9 2 9 2 15 6 15 11 19 11 5"></polygon>
                <path d="M15.54 8.46a5 5 0 0 1 0 7.07"></path>
                <path d="M19.07 4.93a10 10 0 0 1 0 14.14"></path>
            </svg>
            <span data-sonido-texto>Sonido: ON</span>
        </button>
    </div>
</div>

<header class="pact-header">
    <div class="pact-brand">
        <img src="/logo.svg" alt="Talleres" width="42" height="42"/>
        <div class="pact-brand-text">
            <span class="pact-brand-title">Talleres</span>
            <span class="pact-brand-sub">Página Administradora de Creación de Talleres (PACT)</span>
        </div>
    </div>
    <div class="pact-header-badge">
        <svg width="15" height="15" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" focusable="false">
            <rect x="3" y="3" width="7" height="7"></rect>
            <rect x="14" y="3" width="7" height="7"></rect>
            <rect x="14" y="14" width="7" height="7"></rect>
            <rect x="3" y="14" width="7" height="7"></rect>
        </svg>
        <span>Consola Operativa PACT</span>
    </div>
</header>

<div class="pact-shell">
    <nav class="pact-sidebar" aria-label="Menú principal">
        <div class="pact-nav-group-label" aria-hidden="true">Panel General</div>
        @if(activo.equals("inicio"))
        <a class="btn btn-primary mb-2" href="/">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" focusable="false"><path d="M3 9l9-7 9 7v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"></path><polyline points="9 22 9 12 15 12 15 22"></polyline></svg>
            Inicio
        </a>
        @else
        <a class="btn btn-outline-primary mb-2" href="/">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" focusable="false"><path d="M3 9l9-7 9 7v11a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2z"></path><polyline points="9 22 9 12 15 12 15 22"></polyline></svg>
            Inicio
        </a>
        @endif

        <div class="pact-nav-group-label" aria-hidden="true">Gestión de Talleres</div>
        @if(activo.equals("alta"))
        <a class="btn btn-primary mb-2" href="/talleres/nuevo">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" focusable="false"><rect x="3" y="4" width="18" height="18" rx="2" ry="2"></rect><line x1="16" y1="2" x2="16" y2="6"></line><line x1="8" y1="2" x2="8" y2="6"></line><line x1="3" y1="10" x2="21" y2="10"></line><line x1="12" y1="14" x2="12" y2="18"></line><line x1="10" y1="16" x2="14" y2="16"></line></svg>
            Dar de alta un taller
        </a>
        @else
        <a class="btn btn-outline-primary mb-2" href="/talleres/nuevo">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" focusable="false"><rect x="3" y="4" width="18" height="18" rx="2" ry="2"></rect><line x1="16" y1="2" x2="16" y2="6"></line><line x1="8" y1="2" x2="8" y2="6"></line><line x1="3" y1="10" x2="21" y2="10"></line><line x1="12" y1="14" x2="12" y2="18"></line><line x1="10" y1="16" x2="14" y2="16"></line></svg>
            Dar de alta un taller
        </a>
        @endif

        @if(activo.equals("cerrar"))
        <a class="btn btn-primary pact-nav-caution mb-2" href="/talleres/cerrar">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" focusable="false"><rect x="3" y="11" width="18" height="11" rx="2" ry="2"></rect><path d="M7 11V7a5 5 0 0 1 10 0v4"></path></svg>
            Cerrar inscripciones
        </a>
        @else
        <a class="btn btn-outline-primary pact-nav-caution mb-2" href="/talleres/cerrar">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" focusable="false"><rect x="3" y="11" width="18" height="11" rx="2" ry="2"></rect><path d="M7 11V7a5 5 0 0 1 10 0v4"></path></svg>
            Cerrar inscripciones
        </a>
        @endif

        <div class="pact-nav-group-label" aria-hidden="true">Operación de Inscripciones</div>
        @if(activo.equals("inscribir"))
        <a class="btn btn-primary mb-2" href="/inscripciones/nueva">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" focusable="false"><path d="M16 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"></path><circle cx="8.5" cy="7" r="4"></circle><line x1="20" y1="8" x2="20" y2="14"></line><line x1="23" y1="11" x2="17" y2="11"></line></svg>
            Inscribir un participante
        </a>
        @else
        <a class="btn btn-outline-primary mb-2" href="/inscripciones/nueva">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" focusable="false"><path d="M16 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"></path><circle cx="8.5" cy="7" r="4"></circle><line x1="20" y1="8" x2="20" y2="14"></line><line x1="23" y1="11" x2="17" y2="11"></line></svg>
            Inscribir un participante
        </a>
        @endif

        @if(activo.equals("cancelar"))
        <a class="btn btn-primary pact-nav-caution mb-2" href="/inscripciones/cancelar">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" focusable="false"><path d="M16 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"></path><circle cx="8.5" cy="7" r="4"></circle><line x1="18" y1="8" x2="23" y2="13"></line><line x1="23" y1="8" x2="18" y2="13"></line></svg>
            Cancelar una inscripción
        </a>
        @else
        <a class="btn btn-outline-primary pact-nav-caution mb-2" href="/inscripciones/cancelar">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" focusable="false"><path d="M16 21v-2a4 4 0 0 0-4-4H5a4 4 0 0 0-4 4v2"></path><circle cx="8.5" cy="7" r="4"></circle><line x1="18" y1="8" x2="23" y2="13"></line><line x1="23" y1="8" x2="18" y2="13"></line></svg>
            Cancelar una inscripción
        </a>
        @endif

        <div class="pact-nav-group-label" aria-hidden="true">Consultas y Reportes</div>
        @if(activo.equals("consultar"))
        <a class="btn btn-primary mb-2" href="/talleres">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" focusable="false"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"></path><polyline points="14 2 14 8 20 8"></polyline><line x1="16" y1="13" x2="8" y2="13"></line><line x1="16" y1="17" x2="8" y2="17"></line></svg>
            Consultar inscriptos
        </a>
        @else
        <a class="btn btn-outline-primary mb-2" href="/talleres">
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" focusable="false"><path d="M14 2H6a2 2 0 0 0-2 2v16a2 2 0 0 0 2 2h12a2 2 0 0 0 2-2V8z"></path><polyline points="14 2 14 8 20 8"></polyline><line x1="16" y1="13" x2="8" y2="13"></line><line x1="16" y1="17" x2="8" y2="17"></line></svg>
            Consultar inscriptos
        </a>
        @endif
    </nav>

    <main class="pact-main" data-seccion="${activo}">
        <div class="pact-sheet">
            @if(activo.equals("cerrar"))
            <div class="pact-caution-strip">
                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" focusable="false"><path d="M10.29 3.86L1.82 18a2 2 0 0 0 1.71 3h16.94a2 2 0 0 0 1.71-3L13.71 3.86a2 2 0 0 0-3.42 0z"></path><line x1="12" y1="9" x2="12" y2="13"></line><line x1="12" y1="17" x2="12.01" y2="17"></line></svg>
                <span>Acción irreversible: una vez confirmado, la actividad no admite reapertura de cupos.</span>
            </div>
            @elseif(activo.equals("cancelar"))
            <div class="pact-caution-strip">
                <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true" focusable="false"><circle cx="12" cy="12" r="10"></circle><line x1="12" y1="8" x2="12" y2="12"></line><line x1="12" y1="16" x2="12.01" y2="16"></line></svg>
                <span>Verificá el número de documento antes de anular el registro seleccionado.</span>
            </div>
            @endif
            ${contenido}
        </div>
    </main>
</div>

<div id="pact-toast-root" class="pact-toast-stack" aria-live="polite" aria-atomic="false"></div>

<footer class="pact-footer">
    <span>PACT · Página Administradora de Creación de Talleres</span>
    <span>Panel de Gestión de Actividades y Cupos</span>
</footer>

<script src="/ui-feedback.js" defer></script>
</body>
</html>
