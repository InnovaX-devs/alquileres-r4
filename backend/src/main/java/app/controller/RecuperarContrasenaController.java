package app.controller;

import app.controller.dto.ApiResponse;
import app.controller.dto.RecuperarContrasenaRequest;
import app.controller.dto.RestablecerContrasenaRequest;
import app.service.RecuperarContrasenaService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Recuperar la contraseña con un enlace por email. Ambos endpoints son públicos. */
@RestController
@RequestMapping("/auth")
public class RecuperarContrasenaController {

    private final RecuperarContrasenaService service;

    public RecuperarContrasenaController(RecuperarContrasenaService service) {
        this.service = service;
    }

    /** Siempre responde lo mismo, exista o no la cuenta. */
    @PostMapping("/recuperar-contrasena")
    public ResponseEntity<ApiResponse<Void>> recuperar(@Valid @RequestBody RecuperarContrasenaRequest request) {
        service.solicitar(request.getEmail());
        return ApiResponse.ok("Si el email está registrado, te mandamos un enlace para elegir una contraseña nueva", null);
    }

    @PostMapping("/restablecer-contrasena")
    public ResponseEntity<ApiResponse<Void>> restablecer(@Valid @RequestBody RestablecerContrasenaRequest request) {
        service.restablecer(request.getToken(), request.getPassword());
        return ApiResponse.ok("Tu contraseña se cambió. Ya podés iniciar sesión", null);
    }
}
