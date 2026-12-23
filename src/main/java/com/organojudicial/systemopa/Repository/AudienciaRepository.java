package com.organojudicial.systemopa.Repository;

import com.organojudicial.systemopa.Model.Audiencia;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface AudienciaRepository extends JpaRepository<Audiencia, Long> {
    boolean existsByCausa(String causa);
    boolean existsBySalaIgnoreCase(String sala);
    List<Audiencia> findByCausa(String causa);
    List<Audiencia> findByFechaBetween(LocalDate desde, LocalDate hasta);
}
