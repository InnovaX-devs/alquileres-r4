import { api } from './api'

// Reseñas después de la visita (#155 back, #156 front)

/** Reseñar una visita aceptada que ya pasó: POST /visitas/{id}/resena. */
export function crearResena(visitaId, { coincideConFotos, puntuacionPublicador, comentario }) {
  return api.post(`/visitas/${encodeURIComponent(visitaId)}/resena`, {
    coincideConFotos,
    puntuacionPublicador,
    comentario: comentario?.trim() || null,
  })
}

/** El publicador responde una reseña (una sola vez): POST /resenas/{id}/respuesta. */
export function responderResena(resenaId, respuesta) {
  return api.post(`/resenas/${encodeURIComponent(resenaId)}/respuesta`, { respuesta })
}

/** Reseñas visibles de una propiedad: GET /propiedades/{id}/resenas → { promedio, cantidad, resenas }. Es público. */
export function listarResenasPropiedad(propiedadId) {
  return api.get(`/propiedades/${encodeURIComponent(propiedadId)}/resenas`)
}

/** Reseñas que escribí, con su visita: GET /resenas/mias → [{ visitaId, propiedadId, tituloPropiedad, resena }]. */
export function listarMisResenas() {
  return api.get('/resenas/mias')
}

/** Reseñas de las propiedades que publico: GET /resenas/recibidas (mismo formato que listarMisResenas). */
export function listarResenasRecibidas() {
  return api.get('/resenas/recibidas')
}

/** Denunciar una reseña: POST /resenas/{id}/denuncias. */
export function denunciarResena(resenaId, motivo) {
  return api.post(`/resenas/${encodeURIComponent(resenaId)}/denuncias`, { motivo })
}

// ── Moderación (solo ADMIN) ──

/** Reseñas con denuncias sin revisar: GET /resenas/denunciadas → [{ resena, propiedadId, tituloPropiedad, denuncias }]. */
export function listarResenasDenunciadas() {
  return api.get('/resenas/denunciadas')
}

/** Ocultar una reseña denunciada: POST /resenas/{id}/ocultar. */
export function ocultarResena(resenaId) {
  return api.post(`/resenas/${encodeURIComponent(resenaId)}/ocultar`)
}

/** Dejar la reseña publicada y cerrar sus denuncias: POST /resenas/{id}/desestimar-denuncias. */
export function desestimarDenuncias(resenaId) {
  return api.post(`/resenas/${encodeURIComponent(resenaId)}/desestimar-denuncias`)
}
