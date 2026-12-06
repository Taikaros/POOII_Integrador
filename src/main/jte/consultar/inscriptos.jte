@param edu.unam.talleres.dto.ConsultaFormulario formulario

@template.layout.marco(
        contenido = @`
        <h1>Consultar inscriptos</h1>

        @if(formulario.error() != null)
        <p class="alert alert-danger">${formulario.error()}</p>
        @endif
        @if(formulario.aviso() != null)
        <p class="alert alert-info">${formulario.aviso()}</p>
        @endif

        <form method="get" action="/talleres">
            <input type="hidden" name="page" value="${formulario.pagina()}"/>
            <div class="row g-3 align-items-end">
                <div class="col-auto">
                    <label class="form-label" for="desde">Desde</label>
                    <input class="form-control" id="desde" name="desde" type="date" value="${formulario.desde()}"/>
                </div>
                <div class="col-auto">
                    <label class="form-label" for="hasta">Hasta</label>
                    <input class="form-control" id="hasta" name="hasta" type="date" value="${formulario.hasta()}"/>
                </div>
                <div class="col">
                    <label class="form-label" for="tallerId">Taller</label>
                    <select class="form-select" id="tallerId" name="tallerId">
                        @if(formulario.tallerId().isEmpty())
                        <option value="" selected>Todos los talleres</option>
                        @else
                        <option value="">Todos los talleres</option>
                        @endif
                        @for(var taller : formulario.talleres())
                        @if(taller.id().toString().equals(formulario.tallerId()))
                        <option value="${taller.id()}" selected>${taller.nombre()}</option>
                        @else
                        <option value="${taller.id()}">${taller.nombre()}</option>
                        @endif
                        @endfor
                    </select>
                </div>
                <div class="col-auto">
                    <button class="btn btn-primary" type="submit">Consultar</button>
                </div>
            </div>
        </form>

        @if(formulario.totalPaginas() > 1)
        <nav class="mt-3" aria-label="Páginas de talleres">
            <ul class="pagination">
                @if(formulario.hayPaginaAnterior())
                <li class="page-item">
                    <a class="page-link" href="${formulario.enlacePagina(formulario.pagina() - 1)}">Anterior</a>
                </li>
                @endif
                @for(var numero : formulario.paginas())
                @if(numero == formulario.pagina())
                <li class="page-item active">
                    <a class="page-link" href="${formulario.enlacePagina(numero)}">${numero + 1}</a>
                </li>
                @else
                <li class="page-item">
                    <a class="page-link" href="${formulario.enlacePagina(numero)}">${numero + 1}</a>
                </li>
                @endif
                @endfor
                @if(formulario.hayPaginaSiguiente())
                <li class="page-item">
                    <a class="page-link" href="${formulario.enlacePagina(formulario.pagina() + 1)}">Siguiente</a>
                </li>
                @endif
            </ul>
        </nav>
        @endif

        @if(formulario.consultado())
        <h2 class="mt-4">Inscriptos de ${formulario.tallerNombre()}</h2>
        @if(formulario.inscriptos().isEmpty())
        <p class="alert alert-info">El taller no tiene inscriptos vigentes.</p>
        @else
        <table class="table">
            <thead>
                <tr>
                    <th>Nombre</th>
                    <th>Documento</th>
                </tr>
            </thead>
            <tbody>
                @for(var inscripto : formulario.inscriptos())
                <tr>
                    <td>${inscripto.nombre()}</td>
                    <td>${inscripto.documento()}</td>
                </tr>
                @endfor
            </tbody>
        </table>
        <a class="btn btn-outline-secondary" href="${formulario.enlaceDescarga()}">Descargar CSV</a>
        @endif
        @endif
        `,
        activo = "consultar"
)
