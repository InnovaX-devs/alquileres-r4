package app.controller;

import app.controller.dto.ApiResponse;
import app.controller.dto.ConfirmarEmailRequest;
import app.service.ConfirmacionEmailService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Confirmación del email de los usuarios (issue #108). */
@RestController
@RequestMapping("/auth")
public class ConfirmacionEmailController {

    private final ConfirmacionEmailService confirmacionEmailService;

    public ConfirmacionEmailController(ConfirmacionEmailService confirmacionEmailService) {
        this.confirmacionEmailService = confirmacionEmailService;
    }

    /** Público: lo llama el front con el token del enlace que llegó por email. */
    @PostMapping("/confirmar-email")
    public ResponseEntity<ApiResponse<Void>> confirmar(@RequestBody ConfirmarEmailRequest request) {
        confirmacionEmailService.confirmar(request.getToken());
        return ApiResponse.ok("Email confirmado", null);
    }

    /** Requiere estar logueado: manda un enlace nuevo al email del usuario. */
    @PostMapping("/reenviar-confirmacion")
    public ResponseEntity<ApiResponse<Void>> reenviar(Authentication authentication) {
        confirmacionEmailService.reenviar(authentication.getName());
        return ApiResponse.ok("Te mandamos un nuevo email de confirmación", null);
    }
}
