package app.repository;

import app.model.Inmobiliaria;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InmobiliariaRepository extends JpaRepository<Inmobiliaria, Long> {
    boolean existsByEmail(String email);

    /** Las que faltan verificar, de la más vieja a la más nueva (panel de administración). */
    java.util.List<Inmobiliaria> findByVerificadaFalseOrderByCreatedAtAsc();
}