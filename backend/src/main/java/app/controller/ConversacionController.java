package app.controller;

import app.controller.dto.ApiResponse;
import app.controller.dto.ConversacionResponse;
import app.controller.dto.EnviarMensajeRequest;
import app.controller.dto.IniciarConversacionRequest;
import app.controller.dto.MensajeResponse;
import app.service.ConversacionService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** Chat entre quien busca y quien publica. Todo requiere sesión. */
@RestController
@RequestMapping("/conversaciones")
public class ConversacionController {

    private final ConversacionService service;

    public ConversacionController(ConversacionService service) {
        this.service = service;
    }

    /** Escribirle a quien publica una propiedad (crea la conversación si no existía). */
    @PostMapping
    public ResponseEntity<ApiResponse<ConversacionResponse>> iniciar(@Valid @RequestBody IniciarConversacionRequest request,
                                                                    Authentication authentication) {
        return ApiResponse.created("Mensaje enviado",
                service.iniciar(authentication.getName(), request.getPropiedadId(), request.getTexto()));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<ConversacionResponse>>> listar(Authentication authentication) {
        return ApiResponse.ok("Conversaciones", service.listar(authentication.getName()));
    }

    /** Total sin leer, para el contador de la barra: { cantidad }. */
    @GetMapping("/no-leidos")
    public ResponseEntity<ApiResponse<Map<String, Long>>> noLeidos(Authentication authentication) {
        return ApiResponse.ok("Mensajes sin leer", Map.of("cantidad", service.noLeidos(authentication.getName())));
    }

    /** Mensajes de la conversación; con despuesDe, solo los nuevos (el front lo consulta cada pocos segundos). */
    @GetMapping("/{id}/mensajes")
    public ResponseEntity<ApiResponse<List<MensajeResponse>>> mensajes(@PathVariable Long id,
                                                                      @RequestParam(defaultValue = "0") Long despuesDe,
                                                                      Authentication authentication) {
        return ApiResponse.ok("Mensajes", service.mensajes(authentication.getName(), id, despuesDe));
    }

    @PostMapping("/{id}/mensajes")
    public ResponseEntity<ApiResponse<MensajeResponse>> enviar(@PathVariable Long id,
                                                              @Valid @RequestBody EnviarMensajeRequest request,
                                                              Authentication authentication) {
        return ApiResponse.created("Mensaje enviado", service.enviar(authentication.getName(), id, request.getTexto()));
    }

    @PostMapping("/{id}/bloquear")
    public ResponseEntity<ApiResponse<ConversacionResponse>> bloquear(@PathVariable Long id, Authentication authentication) {
        return ApiResponse.ok("Conversación bloqueada", service.bloquear(authentication.getName(), id, true));
    }

    @PostMapping("/{id}/desbloquear")
    public ResponseEntity<ApiResponse<ConversacionResponse>> desbloquear(@PathVariable Long id, Authentication authentication) {
        return ApiResponse.ok("Conversación desbloqueada", service.bloquear(authentication.getName(), id, false));
    }
}
