/* ==========================================================================
   PACT UI — Notificaciones Pop (Toasts), Fechas dd/mm/aaaa, DNI con puntos y Audio
   ADR-014 — Sin archivos binarios ni cambios en contratos de backend.
   ========================================================================== */
(function () {
    "use strict";

    var STORAGE_KEY = "talleres_pact_sonido";
    var SESSION_ARMED_KEY = "talleres_pact_audio_armado";
    var audioCtx = null;

    /* -------------------- 1. Motor de sonido (Web Audio API) -------------------- */

    function sonidoActivo() {
        try {
            return window.localStorage.getItem(STORAGE_KEY) !== "off";
        } catch (_) {
            return true;
        }
    }

    function guardarPreferencia(activo) {
        try {
            window.localStorage.setItem(STORAGE_KEY, activo ? "on" : "off");
        } catch (_) {
            /* entorno sin localStorage */
        }
    }

    function marcarInteraccion() {
        try {
            window.sessionStorage.setItem(SESSION_ARMED_KEY, "1");
        } catch (_) {
            /* ignorar */
        }
    }

    function huboInteraccionPrevia() {
        try {
            return window.sessionStorage.getItem(SESSION_ARMED_KEY) === "1";
        } catch (_) {
            return false;
        }
    }

    function conContextoListo(callback) {
        if (!sonidoActivo()) {
            return;
        }
        try {
            var Ctx = window.AudioContext || window.webkitAudioContext;
            if (!Ctx) {
                return;
            }
            if (!audioCtx) {
                audioCtx = new Ctx();
            }
            if (audioCtx.state === "running") {
                callback(audioCtx);
            } else {
                audioCtx.resume().then(function () {
                    if (audioCtx && audioCtx.state === "running") {
                        callback(audioCtx);
                    }
                }).catch(function () {});
            }
        } catch (_) {
            /* silencioso en entornos headless sin audio */
        }
    }

    function programarNota(ctx, frecuencia, duracionSeg, volumen, tipo, retrasoSeg) {
        try {
            var inicio = ctx.currentTime + (retrasoSeg || 0);
            var osc = ctx.createOscillator();
            var gain = ctx.createGain();
            osc.type = tipo || "triangle";
            osc.frequency.setValueAtTime(frecuencia, inicio);

            gain.gain.setValueAtTime(0.0001, inicio);
            gain.gain.linearRampToValueAtTime(volumen, inicio + 0.01);
            gain.gain.exponentialRampToValueAtTime(0.0001, inicio + duracionSeg);

            osc.connect(gain);
            gain.connect(ctx.destination);
            osc.start(inicio);
            osc.stop(inicio + duracionSeg + 0.02);
        } catch (_) {
            /* ignorar */
        }
    }

    function sonidoClick() {
        conContextoListo(function (ctx) {
            programarNota(ctx, 680, 0.032, 0.16, "triangle", 0);
            programarNota(ctx, 920, 0.028, 0.12, "sine", 0.015);
        });
    }

    function sonidoPop() {
        conContextoListo(function (ctx) {
            programarNota(ctx, 880, 0.045, 0.15, "sine", 0);
            programarNota(ctx, 1174.66, 0.065, 0.15, "sine", 0.038);
        });
    }

    function sonidoExito() {
        conContextoListo(function (ctx) {
            programarNota(ctx, 523.25, 0.11, 0.24, "triangle", 0);
            programarNota(ctx, 659.25, 0.12, 0.24, "triangle", 0.085);
            programarNota(ctx, 783.99, 0.19, 0.26, "sine", 0.17);
        });
    }

    function sonidoAlerta() {
        conContextoListo(function (ctx) {
            programarNota(ctx, 349.23, 0.11, 0.24, "triangle", 0);
            programarNota(ctx, 277.18, 0.17, 0.25, "triangle", 0.105);
        });
    }

    function actualizarBotonSonido(btn) {
        if (!btn) {
            return;
        }
        var activo = sonidoActivo();
        btn.setAttribute("aria-pressed", activo ? "true" : "false");
        var etiqueta = btn.querySelector("[data-sonido-texto]");
        if (etiqueta) {
            etiqueta.textContent = activo ? "Sonido: ON" : "Sonido: OFF";
        }
    }

    /* -------------------- 2. Notificaciones Pop flotantes (Toasts) -------------------- */

    var ICONOS_TOAST = {
        success: '<svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.4" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><polyline points="20 6 9 17 4 12"></polyline></svg>',
        danger: '<svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.3" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="12" cy="12" r="10"></circle><line x1="12" y1="8" x2="12" y2="12"></line><line x1="12" y1="16" x2="12.01" y2="16"></line></svg>',
        info: '<svg width="17" height="17" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2.3" stroke-linecap="round" stroke-linejoin="round" aria-hidden="true"><circle cx="12" cy="12" r="10"></circle><line x1="12" y1="16" x2="12" y2="12"></line><line x1="12" y1="8" x2="12.01" y2="8"></line></svg>'
    };

    function mostrarNotificacionPop(tipo, titulo, detalle, duracionMs) {
        var contenedor = document.getElementById("pact-toast-root");
        if (!contenedor) {
            return;
        }
        var variante = ICONOS_TOAST[tipo] ? tipo : "info";
        var ms = duracionMs || 4400;

        /* Mantener máximo 3 notificaciones simultáneas */
        while (contenedor.children.length >= 3) {
            contenedor.removeChild(contenedor.firstElementChild);
        }

        var toast = document.createElement("div");
        toast.className = "pact-toast pact-toast--" + variante;
        toast.style.setProperty("--pact-toast-ms", ms + "ms");

        var icono = document.createElement("div");
        icono.className = "pact-toast-icon";
        icono.innerHTML = ICONOS_TOAST[variante];

        var cuerpo = document.createElement("div");
        cuerpo.className = "pact-toast-body";

        var elTitulo = document.createElement("div");
        elTitulo.className = "pact-toast-title";
        elTitulo.textContent = titulo;

        var elDetalle = document.createElement("div");
        elDetalle.className = "pact-toast-desc";
        elDetalle.textContent = detalle;

        cuerpo.appendChild(elTitulo);
        cuerpo.appendChild(elDetalle);

        var btnCerrar = document.createElement("button");
        btnCerrar.type = "button";
        btnCerrar.className = "pact-toast-close";
        btnCerrar.setAttribute("aria-label", "Cerrar aviso");
        btnCerrar.textContent = "×";

        var barra = document.createElement("div");
        barra.className = "pact-toast-bar";

        toast.appendChild(icono);
        toast.appendChild(cuerpo);
        toast.appendChild(btnCerrar);
        toast.appendChild(barra);
        contenedor.appendChild(toast);

        var cerrado = false;
        var temporizador = null;
        var restante = ms;
        var marcaInicio = Date.now();

        function retirar() {
            if (cerrado) {
                return;
            }
            cerrado = true;
            if (temporizador) {
                window.clearTimeout(temporizador);
            }
            toast.classList.add("pact-toast--closing");
            window.setTimeout(function () {
                if (toast.parentNode) {
                    toast.parentNode.removeChild(toast);
                }
            }, 190);
        }

        function iniciarCuenta() {
            marcaInicio = Date.now();
            temporizador = window.setTimeout(retirar, restante);
        }

        btnCerrar.addEventListener("click", retirar);
        toast.addEventListener("mouseenter", function () {
            if (temporizador) {
                window.clearTimeout(temporizador);
                restante = Math.max(600, restante - (Date.now() - marcaInicio));
            }
        });
        toast.addEventListener("mouseleave", iniciarCuenta);

        iniciarCuenta();
    }

    /* -------------------- 3. Auto-formato inteligente de fechas (dd/mm/aaaa) -------------------- */

    function fechaCalendarioValida(dia, mes, anio) {
        if (mes < 1 || mes > 12 || dia < 1 || dia > 31 || anio < 1900 || anio > 2199) {
            return null;
        }
        var prueba = new Date(anio, mes - 1, dia);
        if (prueba.getFullYear() !== anio || prueba.getMonth() !== mes - 1 || prueba.getDate() !== dia) {
            return null;
        }
        var dd = dia < 10 ? "0" + dia : String(dia);
        var mm = mes < 10 ? "0" + mes : String(mes);
        return dd + "/" + mm + "/" + anio;
    }

    function normalizarFechaTexto(crudo, alSalir) {
        if (!crudo) {
            return crudo;
        }
        var limpio = crudo.trim();
        if (!limpio) {
            return crudo;
        }

        var conSep = /^(\d{1,2})[\/\-.](\d{1,2})[\/\-.](\d{2,4})$/.exec(limpio);
        if (conSep) {
            var dSep = parseInt(conSep[1], 10);
            var mSep = parseInt(conSep[2], 10);
            var yTxt = conSep[3];
            if (yTxt.length === 4) {
                return fechaCalendarioValida(dSep, mSep, parseInt(yTxt, 10)) || crudo;
            }
            if (alSalir && yTxt.length === 2) {
                return fechaCalendarioValida(dSep, mSep, 2000 + parseInt(yTxt, 10)) || crudo;
            }
            return crudo;
        }

        if (!/^\d+$/.test(limpio)) {
            return crudo;
        }

        var minAnio = alSalir ? 1900 : 2000;
        var maxAnio = alSalir ? 2199 : 2099;
        var anio;
        var candidata;

        if (limpio.length === 8) {
            anio = parseInt(limpio.slice(4, 8), 10);
            if (anio >= 1900 && anio <= 2199) {
                candidata = fechaCalendarioValida(
                    parseInt(limpio.slice(0, 2), 10),
                    parseInt(limpio.slice(2, 4), 10),
                    anio
                );
                if (candidata) {
                    return candidata;
                }
            }
        } else if (limpio.length === 7) {
            anio = parseInt(limpio.slice(3, 7), 10);
            if (anio >= minAnio && anio <= maxAnio) {
                candidata = fechaCalendarioValida(
                    parseInt(limpio.slice(0, 1), 10),
                    parseInt(limpio.slice(1, 3), 10),
                    anio
                ) || fechaCalendarioValida(
                    parseInt(limpio.slice(0, 2), 10),
                    parseInt(limpio.slice(2, 3), 10),
                    anio
                );
                if (candidata) {
                    return candidata;
                }
            }
        } else if (limpio.length === 6) {
            anio = parseInt(limpio.slice(2, 6), 10);
            if (anio >= minAnio && anio <= maxAnio) {
                candidata = fechaCalendarioValida(
                    parseInt(limpio.slice(0, 1), 10),
                    parseInt(limpio.slice(1, 2), 10),
                    anio
                );
                if (candidata) {
                    return candidata;
                }
            }
        }
        return crudo;
    }

    function destellarCampo(campo) {
        campo.classList.add("pact-autoformatted");
        window.setTimeout(function () {
            campo.classList.remove("pact-autoformatted");
        }, 420);
    }

    function conectarAsistenteFecha(campo) {
        if (!campo) {
            return;
        }
        campo.setAttribute("inputmode", "numeric");
        campo.setAttribute("autocomplete", "off");

        var ayuda = document.createElement("small");
        ayuda.className = "pact-field-hint";
        ayuda.textContent = "Podés escribir los números seguidos (ej. 8122026 → 08/12/2026).";
        if (campo.parentNode) {
            campo.parentNode.appendChild(ayuda);
        }

        function aplicar(alSalir, notificar) {
            var antes = campo.value;
            var despues = normalizarFechaTexto(antes, alSalir);
            if (despues !== antes) {
                campo.value = despues;
                destellarCampo(campo);
                if (notificar) {
                    sonidoPop();
                    mostrarNotificacionPop("info", "Fecha normalizada", "Convertida al formato oficial " + despues, 2600);
                }
            }
        }

        campo.addEventListener("input", function () {
            marcarInteraccion();
            aplicar(false, true);
        });

        campo.addEventListener("blur", function () {
            aplicar(true, true);
        });

        if (campo.form) {
            campo.form.addEventListener("submit", function () {
                aplicar(true, false);
            });
        }
    }

    /* -------------------- 4. Auto-formato de DNI con puntos (42.716.261) -------------------- */

    function formatearPuntosMiles(digitos) {
        return digitos.replace(/\B(?=(\d{3})+(?!\d))/g, ".");
    }

    function conectarAsistenteDocumento(campo) {
        if (!campo) {
            return;
        }
        campo.setAttribute("inputmode", "numeric");
        campo.setAttribute("autocomplete", "off");

        var ayuda = document.createElement("small");
        ayuda.className = "pact-field-hint";
        ayuda.textContent = "Se separa con puntos automáticamente al escribir (ej. 42.716.261).";
        if (campo.parentNode) {
            campo.parentNode.appendChild(ayuda);
        }

        campo.addEventListener("input", function () {
            marcarInteraccion();
            var actual = campo.value;
            if (!actual || !/^[\d.]+$/.test(actual)) {
                return;
            }
            var cursor = typeof campo.selectionStart === "number" ? campo.selectionStart : actual.length;
            var digitosAntesCursor = actual.slice(0, cursor).replace(/\D/g, "").length;
            var soloDigitos = actual.replace(/\D/g, "").slice(0, 9);
            var formateado = formatearPuntosMiles(soloDigitos);

            if (formateado === actual) {
                return;
            }
            campo.value = formateado;

            if (document.activeElement === campo && typeof campo.setSelectionRange === "function") {
                var nuevaPos = 0;
                var contados = 0;
                while (nuevaPos < formateado.length && contados < digitosAntesCursor) {
                    if (/\d/.test(formateado.charAt(nuevaPos))) {
                        contados++;
                    }
                    nuevaPos++;
                }
                campo.setSelectionRange(nuevaPos, nuevaPos);
            }
        });

        campo.addEventListener("focus", function () {
            if (campo.value && /^\d{4,9}$/.test(campo.value)) {
                campo.value = formatearPuntosMiles(campo.value);
            }
        });

        if (campo.form) {
            campo.form.addEventListener("submit", function () {
                if (campo.value && /^[\d.]+$/.test(campo.value)) {
                    campo.value = campo.value.replace(/\./g, "");
                }
            });
        }
    }

    /* -------------------- 5. Inicialización general -------------------- */

    document.addEventListener("DOMContentLoaded", function () {
        var btnSonido = document.getElementById("toggle-sonido");
        actualizarBotonSonido(btnSonido);

        if (btnSonido) {
            btnSonido.addEventListener("click", function () {
                marcarInteraccion();
                var nuevoEstado = !sonidoActivo();
                guardarPreferencia(nuevoEstado);
                actualizarBotonSonido(btnSonido);
                if (nuevoEstado) {
                    sonidoExito();
                    mostrarNotificacionPop("success", "Sonido activado", "Confirmaciones acústicas habilitadas en PACT.", 2800);
                } else {
                    mostrarNotificacionPop("info", "Sonido silenciado", "Las notificaciones pop seguirán visibles en pantalla.", 2800);
                }
            });
        }

        document.addEventListener("pointerdown", function (ev) {
            var objetivo = ev.target && ev.target.closest
                ? ev.target.closest("button[type='submit'], .pact-sidebar a.btn, .pact-chip-link, .pagination a, .btn-outline-secondary")
                : null;
            if (objetivo) {
                marcarInteraccion();
                sonidoClick();
            }
        });

        /* Toast pop al iniciar descarga de CSV */
        document.addEventListener("click", function (ev) {
            var enlaceCsv = ev.target && ev.target.closest
                ? ev.target.closest("a.btn-outline-secondary[href*='.csv']")
                : null;
            if (enlaceCsv) {
                sonidoPop();
                mostrarNotificacionPop("info", "Exportación CSV iniciada", "Generando archivo con la nómina activa.", 3200);
            }
        });

        document.addEventListener("change", function (ev) {
            if (ev.target && (ev.target.tagName === "SELECT" || ev.target.type === "date")) {
                marcarInteraccion();
                sonidoClick();
            }
        });

        conectarAsistenteFecha(document.getElementById("fechaLimite"));
        conectarAsistenteFecha(document.getElementById("fechaInicio"));
        conectarAsistenteDocumento(document.getElementById("documento"));

        /* Notificación Pop + sonido al recibir resultado del servidor
           (el texto del toast resume el estado sin clonar literal el .alert para mantener Playwright strict mode) */
        var alertaExito = document.querySelector(".alert-success");
        var alertaError = document.querySelector(".alert-danger");
        if (alertaExito) {
            mostrarNotificacionPop("success", "Operación confirmada", "Los cambios se guardaron correctamente en PACT.", 4500);
            if (huboInteraccionPrevia()) {
                sonidoExito();
            }
        } else if (alertaError) {
            mostrarNotificacionPop("danger", "No se pudo completar", "Revisá la indicación marcada en el formulario.", 5000);
            if (huboInteraccionPrevia()) {
                sonidoAlerta();
            }
        }
    });
})();
