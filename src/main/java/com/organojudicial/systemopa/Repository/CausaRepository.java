package com.organojudicial.systemopa.Repository;

import com.organojudicial.systemopa.Model.Causa;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CausaRepository extends JpaRepository<Causa, Long> {
    boolean existsByNumero(String numero);
    java.util.Optional<Causa> findByNumero(String numero);
}
