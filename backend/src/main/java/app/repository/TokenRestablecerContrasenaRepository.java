package app.repository;

import app.model.TokenRestablecerContrasena;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TokenRestablecerContrasenaRepository extends JpaRepository<TokenRestablecerContrasena, Long> {

    Optional<TokenRestablecerContrasena> findByTokenHash(String tokenHash);

    Optional<TokenRestablecerContrasena> findFirstByUsuarioIdOrderByCreadoEnDesc(Long usuarioId);

    /** Al pedir uno nuevo, o al usar uno, los demás sin usar dejan de servir. */
    void deleteByUsuarioIdAndUsadoEnIsNull(Long usuarioId);

    /** Al eliminar la cuenta. */
    void deleteByUsuarioId(Long usuarioId);
}
