package edu.unam.talleres.service;

import java.time.Clock;
import java.time.LocalDate;

import edu.unam.talleres.model.Taller;
import edu.unam.talleres.repository.TallerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TallerService {

    private final TallerRepository talleres;

    private final Clock reloj;

    public TallerService(TallerRepository talleres, Clock reloj) {
        this.talleres = talleres;
        this.reloj = reloj;
    }

    @Transactional
    public void darDeAlta(String nombre, LocalDate fechaLimite, LocalDate fechaInicio, int cupo) {
        // ADR-009: la fecha de alta se obtiene del reloj inyectado, nunca de
        // LocalDate.now() dentro de la entidad.
        LocalDate hoy = LocalDate.now(reloj);
        talleres.save(new Taller(nombre, hoy, fechaLimite, fechaInicio, cupo));
    }
}
