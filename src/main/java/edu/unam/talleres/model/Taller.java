package edu.unam.talleres.model;

import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Version;

@Entity
public class Taller {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "taller_seq")
    @SequenceGenerator(name = "taller_seq", sequenceName = "taller_seq", allocationSize = 1)
    private Long id;

    @Column(length = 100, nullable = false)
    private String nombre;

    // ADR-009: la fecha de alta la calcula el servicio con el Clock inyectado.
    @Column(name = "fecha_alta", nullable = false)
    private LocalDate fechaAlta;

    @Column(name = "fecha_limite", nullable = false)
    private LocalDate fechaLimite;

    @Column(name = "fecha_inicio", nullable = false)
    private LocalDate fechaInicio;

    private int cupo;

    // ADR-010: el estado de las inscripciones se persiste como texto.
    @Enumerated(EnumType.STRING)
    @Column(length = 20, nullable = false)
    private EstadoTaller estado;

    @Version
    private long version;

    protected Taller() {
    }

    // UC-001 BR-003: el taller nace con las inscripciones abiertas.
    public Taller(String nombre, LocalDate fechaAlta, LocalDate fechaLimite, LocalDate fechaInicio, int cupo) {
        // UC-001 BR-001: el nombre y las tres fechas son obligatorios.
        if (nombre == null || nombre.isBlank()) {
            throw new TallerException("El nombre es obligatorio.");
        }
        if (fechaAlta == null) {
            throw new TallerException("La fecha de alta es obligatoria.");
        }
        if (fechaLimite == null) {
            throw new TallerException("La fecha límite de inscripción es obligatoria.");
        }
        if (fechaInicio == null) {
            throw new TallerException("La fecha de inicio es obligatoria.");
        }
        // UC-001 BR-004: fechaAlta < fechaLimite <= fechaInicio.
        if (!fechaAlta.isBefore(fechaLimite)) {
            throw new TallerException("La fecha límite de inscripción debe ser posterior a la fecha de alta.");
        }
        if (fechaLimite.isAfter(fechaInicio)) {
            throw new TallerException(
                    "La fecha de inicio debe ser posterior o igual a la fecha límite de inscripción.");
        }
        // UC-001 BR-002: el cupo es un entero mayor que cero y menor o igual a cien.
        if (cupo < 1 || cupo > 100) {
            throw new TallerException("El cupo debe ser un número entero mayor que cero y menor o igual a cien.");
        }
        this.nombre = nombre.strip();
        this.fechaAlta = fechaAlta;
        this.fechaLimite = fechaLimite;
        this.fechaInicio = fechaInicio;
        this.cupo = cupo;
        this.estado = EstadoTaller.ABIERTO;
    }

    public Long getId() {
        return id;
    }

    public String getNombre() {
        return nombre;
    }

    public LocalDate getFechaAlta() {
        return fechaAlta;
    }

    public LocalDate getFechaLimite() {
        return fechaLimite;
    }

    public LocalDate getFechaInicio() {
        return fechaInicio;
    }

    // UC-002 BR-005 / UC-005 BR-003: solo un taller abierto admite inscripciones,
    // y lo hace hasta la fecha límite inclusive.
    public boolean estaAbierta(LocalDate hoy) {
        return estado == EstadoTaller.ABIERTO && hoy != null && !hoy.isAfter(fechaLimite);
    }

    // UC-005 BR-001: solo se cierran talleres con las inscripciones abiertas; el
    // cierre se admite hasta la fecha límite inclusive.
    // UC-005 BR-002: el cierre es definitivo, no existe reapertura.
    public void cerrar(LocalDate hoy) {
        // UC-005 A2: al confirmar, el taller ya tiene las inscripciones cerradas.
        if (estado == EstadoTaller.CERRADO) {
            throw new TallerException("Las inscripciones del taller ya están cerradas.");
        }
        // UC-005 A4: el plazo de inscripción venció antes de confirmar el cierre.
        if (hoy == null || hoy.isAfter(fechaLimite)) {
            throw new TallerException("El plazo de inscripción del taller ya venció.");
        }
        // UC-005 BR-004: el cierre no cancela inscripciones ni modifica la fecha límite.
        estado = EstadoTaller.CERRADO;
    }

    public Inscripcion inscribir(String nombre, String documento, long vigentes, boolean duplicado,
            LocalDate hoy) {
        // UC-002 A7 / UC-005 BR-003: un taller cerrado no recibe inscripciones nuevas.
        if (estado == EstadoTaller.CERRADO) {
            throw new InscripcionException("Las inscripciones del taller están cerradas.");
        }
        // UC-002 BR-005: vencida la fecha límite, el taller ya no admite inscripciones.
        if (!estaAbierta(hoy)) {
            throw new InscripcionException("El plazo de inscripción del taller ya venció.");
        }
        // UC-002 BR-002: no se inscribe si las inscripciones vigentes ya cubren el cupo.
        if (vigentes >= this.cupo) {
            throw new InscripcionException("El taller ya no tiene lugar.");
        }
        // UC-002 BR-003: la misma persona no queda dos veces vigente en el mismo taller.
        if (duplicado) {
            throw new InscripcionException("La persona ya está inscripta en el taller.");
        }
        return new Inscripcion(this, nombre, documento);
    }
}
