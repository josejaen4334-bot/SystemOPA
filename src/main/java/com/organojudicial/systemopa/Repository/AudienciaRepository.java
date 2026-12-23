package com.organojudicial.systemopa.Repository;

import com.organojudicial.systemopa.Model.Audiencia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface AudienciaRepository extends JpaRepository<Audiencia, Long> {
    // los usa CausaController para no borrar causas con audiencias
    boolean existsByCausa(String causa);
    boolean existsBySalaIgnoreCase(String sala);
    List<Audiencia> findByCausa(String causa);
    // rango inclusivo, lo usa la agenda semanal
    List<Audiencia> findByFechaBetween(LocalDate desde, LocalDate hasta);
}
