package app.controller;

import app.controller.dto.ApiResponse;
import app.controller.dto.EliminarCuentaRequest;
import app.service.EliminarCuentaService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Eliminar la propia cuenta, confirmando con la contraseña. */
@RestController
@RequestMapping("/usuarios")
public class EliminarCuentaController {

    private final EliminarCuentaService service;

    public EliminarCuentaController(EliminarCuentaService service) {
        this.service = service;
    }

    @DeleteMapping("/me")
    public ResponseEntity<ApiResponse<Void>> eliminar(@Valid @RequestBody EliminarCuentaRequest request,
                                                      Authentication authentication) {
        service.eliminar(authentication.getName(), request.getPassword());
        return ApiResponse.ok("Tu cuenta se eliminó", null);
    }
}
