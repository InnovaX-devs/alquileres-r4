package app.controller;

import app.controller.dto.ApiResponse;
import app.controller.dto.DenunciaResenaRequest;
import app.controller.dto.ResenaDeVisitaResponse;
import app.controller.dto.ResenaDenunciadaResponse;
import app.controller.dto.ResenaRequest;
import app.controller.dto.ResenaResponse;
import app.controller.dto.ResenasPropiedadResponse;
import app.controller.dto.RespuestaResenaRequest;
import app.service.ResenaService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Reseñas después de la visita (issue #155).
 * GET /propiedades/{id}/resenas es público; la moderación (/resenas/denunciadas, ocultar y
 * desestimar) es solo ADMIN (ver SecurityConfig); el resto requiere JWT.
 */
@RestController
public class ResenaController {

    private final ResenaService resenaService;

    public ResenaController(ResenaService resenaService) {
        this.resenaService = resenaService;
    }

    @PostMapping("/visitas/{id}/resena")
    public ResponseEntity<ApiResponse<ResenaResponse>> crear(@PathVariable Long id,
                                                             @Valid @RequestBody ResenaRequest request,
                                                             Authentication authentication) {
        return ApiResponse.created("Reseña publicada", resenaService.crear(id, request, authentication.getName()));
    }

    @PostMapping("/resenas/{id}/respuesta")
    public ResponseEntity<ApiResponse<ResenaResponse>> responder(@PathVariable Long id,
                                                                 @Valid @RequestBody RespuestaResenaRequest request,
                                                                 Authentication authentication) {
        return ApiResponse.created("Respuesta publicada",
                resenaService.responder(id, request, authentication.getName()));
    }

    @GetMapping("/propiedades/{id}/resenas")
    public ResponseEntity<ApiResponse<ResenasPropiedadResponse>> listarDePropiedad(@PathVariable Long id) {
        return ApiResponse.ok("Reseñas obtenidas", resenaService.listarDePropiedad(id));
    }

    /** Reseñas que escribió el usuario autenticado, con la visita de cada una (issue #156). */
    @GetMapping("/resenas/mias")
    public ResponseEntity<ApiResponse<List<ResenaDeVisitaResponse>>> listarMias(Authentication authentication) {
        return ApiResponse.ok("Reseñas obtenidas", resenaService.listarMias(authentication.getName()));
    }

    /** Reseñas de las propiedades que publica el usuario autenticado (issue #156). */
    @GetMapping("/resenas/recibidas")
    public ResponseEntity<ApiResponse<List<ResenaDeVisitaResponse>>> listarRecibidas(Authentication authentication) {
        return ApiResponse.ok("Reseñas recibidas obtenidas", resenaService.listarRecibidas(authentication.getName()));
    }

    @PostMapping("/resenas/{id}/denuncias")
    public ResponseEntity<ApiResponse<Void>> denunciar(@PathVariable Long id,
                                                       @Valid @RequestBody DenunciaResenaRequest request,
                                                       Authentication authentication) {
        resenaService.denunciar(id, request, authentication.getName());
        return ApiResponse.created("Denuncia enviada", null);
    }

    @GetMapping("/resenas/denunciadas")
    public ResponseEntity<ApiResponse<List<ResenaDenunciadaResponse>>> listarDenunciadas() {
        return ApiResponse.ok("Reseñas denunciadas obtenidas", resenaService.listarDenunciadas());
    }

    @PostMapping("/resenas/{id}/ocultar")
    public ResponseEntity<ApiResponse<Void>> ocultar(@PathVariable Long id) {
        resenaService.ocultar(id);
        return ApiResponse.ok("Reseña ocultada", null);
    }

    @PostMapping("/resenas/{id}/desestimar-denuncias")
    public ResponseEntity<ApiResponse<Void>> desestimarDenuncias(@PathVariable Long id) {
        resenaService.desestimarDenuncias(id);
        return ApiResponse.ok("Denuncias desestimadas", null);
    }
}
