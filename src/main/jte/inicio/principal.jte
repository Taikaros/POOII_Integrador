@template.layout.marco(
        contenido = @`
        <h1>Inscripción a talleres</h1>
        <p class="pact-lead">Elegí una acción en la barra lateral.</p>

        <div class="pact-area-grid">
            <section class="pact-area-card">
                <div>
                    <h2>Creación y control de oferta</h2>
                    <p>Registrá nuevas actividades definiendo fecha tope de recepción, inicio y cupo máximo, o finalizá anticipadamente la admisión.</p>
                </div>
                <div class="pact-area-links">
                    <a class="pact-chip-link" href="/talleres/nuevo">Nueva actividad</a>
                    <a class="pact-chip-link pact-chip-link--caution" href="/talleres/cerrar">Finalizar admisión</a>
                </div>
            </section>

            <section class="pact-area-card">
                <div>
                    <h2>Gestión de participantes</h2>
                    <p>Anotá personas verificando disponibilidad de vacantes y documento único, o procesá bajas liberando el lugar de inmediato.</p>
                </div>
                <div class="pact-area-links">
                    <a class="pact-chip-link" href="/inscripciones/nueva">Registrar persona</a>
                    <a class="pact-chip-link pact-chip-link--caution" href="/inscripciones/cancelar">Procesar baja</a>
                </div>
            </section>

            <section class="pact-area-card pact-area-card--petrol">
                <div>
                    <h2>Nóminas y exportación CSV</h2>
                    <p>Revisá listados activos filtrando por período de dictado, navegá por páginas y descargá planillas en formato CSV.</p>
                </div>
                <div class="pact-area-links">
                    <a class="pact-chip-link pact-chip-link--petrol" href="/talleres">Ver nóminas y CSV</a>
                </div>
            </section>
        </div>

        <div class="pact-rules-box">
            <strong>Reglas activas en PACT:</strong>
            toda actividad nace abierta con cupo entre 1 y 100 lugares, respetando <code>fecha de alta &lt; fecha límite ≤ fecha de inicio</code>. Las bajas liberan vacante al instante y el cierre manual es definitivo.
        </div>
        `,
        activo = "inicio"
)
