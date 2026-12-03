package app.repository;

import app.model.TokenConfirmacionEmail;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface TokenConfirmacionEmailRepository extends JpaRepository<TokenConfirmacionEmail, Long> {

    Optional<TokenConfirmacionEmail> findByTokenHash(String tokenHash);

    /** El último enlace que se le mandó al usuario (para no reenviar varios seguidos). */
    Optional<TokenConfirmacionEmail> findFirstByUsuarioIdOrderByCreadoEnDesc(Long usuarioId);

    /** Borra los enlaces sin usar del usuario: al pedir uno nuevo, los anteriores dejan de servir. */
    void deleteByUsuarioIdAndUsadoEnIsNull(Long usuarioId);

    /** Al eliminar la cuenta. */
    void deleteByUsuarioId(Long usuarioId);
}
