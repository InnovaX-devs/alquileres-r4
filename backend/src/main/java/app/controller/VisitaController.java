package app.controller;

import app.controller.dto.ApiResponse;
import app.controller.dto.CambiarEstadoVisitaRequest;
import app.controller.dto.HistorialAsistenciaResponse;
import app.controller.dto.MarcarAsistenciaRequest;
import app.controller.dto.SolicitudVisitaRecibidaResponse;
import app.controller.dto.SolicitudVisitaRequest;
import app.controller.dto.SolicitudVisitaResponse;
import app.model.SolicitudVisita;
import app.service.VisitaService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/visitas")
public class VisitaController {

    private final VisitaService visitaService;

    public VisitaController(VisitaService visitaService) {
        this.visitaService = visitaService;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<SolicitudVisitaResponse>> solicitarVisita(
            @Valid @RequestBody SolicitudVisitaRequest request,
            Authentication authentication
    ) {
        SolicitudVisita solicitud = visitaService.solicitarVisita(request, authentication.getName());
        return ApiResponse.created("Solicitud de visita creada", SolicitudVisitaResponse.from(solicitud));
    }

    /** Solicitudes de visita realizadas por el usuario autenticado (issue #56). */
    @GetMapping("/mias")
    public ResponseEntity<ApiResponse<List<SolicitudVisitaResponse>>> listarMias(Authentication authentication) {
        List<SolicitudVisitaResponse> mias = visitaService.listarMias(authentication.getName())
                .stream()
                .map(SolicitudVisitaResponse::from)
                .toList();
        return ApiResponse.ok("Solicitudes obtenidas", mias);
    }

    /** Solicitudes de visita recibidas sobre las propiedades del publicador autenticado (issue #57). */
    @GetMapping("/recibidas")
    public ResponseEntity<ApiResponse<List<SolicitudVisitaRecibidaResponse>>> listarRecibidas(
            Authentication authentication
    ) {
        List<SolicitudVisita> solicitudes = visitaService.listarRecibidas(authentication.getName());
        // Historial de asistencia de cada solicitante, en una sola consulta
        java.util.Map<Long, HistorialAsistenciaResponse> historiales = visitaService.historiales(
                solicitudes.stream().map(s -> s.getUsuario().getId()).distinct().toList());
        List<SolicitudVisitaRecibidaResponse> recibidas = solicitudes.stream()
                .map(s -> SolicitudVisitaRecibidaResponse.from(s,
                        historiales.getOrDefault(s.getUsuario().getId(), HistorialAsistenciaResponse.vacio())))
                .toList();
        return ApiResponse.ok("Solicitudes recibidas obtenidas", recibidas);
    }

    @PatchMapping("/{id}/estado")
    public ResponseEntity<ApiResponse<SolicitudVisitaResponse>> cambiarEstado(
            @PathVariable Long id,
            @RequestBody CambiarEstadoVisitaRequest request,
            Authentication authentication
    ) {
        SolicitudVisita solicitud = visitaService.cambiarEstado(id, request, authentication.getName());
        return ApiResponse.ok("Estado de la visita actualizado", SolicitudVisitaResponse.from(solicitud));
    }

    /** Quien pidió la visita la cancela (una aceptada, hasta 3 horas antes). */
    @PostMapping("/{id}/cancelar")
    public ResponseEntity<ApiResponse<SolicitudVisitaResponse>> cancelar(@PathVariable Long id,
                                                                        Authentication authentication) {
        SolicitudVisita solicitud = visitaService.cancelar(id, authentication.getName());
        return ApiResponse.ok("Visita cancelada", SolicitudVisitaResponse.from(solicitud));
    }

    /** El publicador marca si se presentó (después de la fecha de una visita aceptada). */
    @PatchMapping("/{id}/asistencia")
    public ResponseEntity<ApiResponse<SolicitudVisitaRecibidaResponse>> marcarAsistencia(
            @PathVariable Long id,
            @Valid @RequestBody MarcarAsistenciaRequest request,
            Authentication authentication
    ) {
        SolicitudVisita solicitud = visitaService.marcarAsistencia(id, request, authentication.getName());
        return ApiResponse.ok("Asistencia guardada", SolicitudVisitaRecibidaResponse.from(solicitud));
    }

    /** Mi historial de asistencia y, si lo hay, hasta cuándo no puedo pedir visitas. */
    @GetMapping("/mi-asistencia")
    public ResponseEntity<ApiResponse<HistorialAsistenciaResponse>> miAsistencia(Authentication authentication) {
        return ApiResponse.ok("Historial de asistencia", visitaService.miHistorial(authentication.getName()));
    }
}
