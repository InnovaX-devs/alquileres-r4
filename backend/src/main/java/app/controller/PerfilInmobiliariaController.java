package app.controller;

import app.controller.dto.ApiResponse;
import app.controller.dto.PerfilInmobiliariaResponse;
import app.service.PerfilInmobiliariaService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Perfil público de una inmobiliaria. Sin sesión se ve todo menos el contacto. */
@RestController
@RequestMapping("/inmobiliarias")
public class PerfilInmobiliariaController {

    private final PerfilInmobiliariaService service;

    public PerfilInmobiliariaController(PerfilInmobiliariaService service) {
        this.service = service;
    }

    @GetMapping("/{id}/perfil")
    public ResponseEntity<ApiResponse<PerfilInmobiliariaResponse>> perfil(@PathVariable Long id,
                                                                         Authentication authentication) {
        String email = authentication != null ? authentication.getName() : null;
        return ApiResponse.ok("Perfil de la inmobiliaria", service.perfil(id, email));
    }
}
