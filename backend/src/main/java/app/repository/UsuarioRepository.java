package app.repository;

import app.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UsuarioRepository extends JpaRepository<Usuario, Long> {
    boolean existsByEmail(String email);
    java.util.Optional<Usuario> findByEmail(String email);

    // Login, registro y recuperar contraseña: las cuentas viejas pueden tener mayúsculas en el email
    boolean existsByEmailIgnoreCase(String email);
    java.util.Optional<Usuario> findByEmailIgnoreCase(String email);
    java.util.List<Usuario> findByInmobiliariaIdOrderByNombreAsc(Long inmobiliariaId);
}