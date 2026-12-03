import { api } from './api'

// Chat entre quien busca y quien publica

// Aviso de que cambiaron los no leídos (lo escucha el contador de la barra)
const cambios = new EventTarget()

export function onMensajesCambiados(listener) {
  cambios.addEventListener('cambio', listener)
  return () => cambios.removeEventListener('cambio', listener)
}

export function avisarMensajesCambiados() {
  cambios.dispatchEvent(new Event('cambio'))
}

/** Escribirle a quien publica: POST /conversaciones. Devuelve la conversación (con su id). */
export function iniciarConversacion(propiedadId, texto) {
  return api.post('/conversaciones', { propiedadId, texto })
}

/** Mis conversaciones, la más reciente primero. */
export function listarConversaciones() {
  return api.get('/conversaciones')
}

/** Total sin leer: { cantidad }. */
export function contarNoLeidos() {
  return api.get('/conversaciones/no-leidos')
}

/** Mensajes de una conversación; con despuesDe (id), solo los nuevos. Los marca como leídos. */
export function listarMensajes(conversacionId, despuesDe = 0) {
  return api.get(`/conversaciones/${encodeURIComponent(conversacionId)}/mensajes?despuesDe=${encodeURIComponent(despuesDe)}`)
}

export function enviarMensaje(conversacionId, texto) {
  return api.post(`/conversaciones/${encodeURIComponent(conversacionId)}/mensajes`, { texto })
}

export function bloquearConversacion(conversacionId, bloquear) {
  return api.post(`/conversaciones/${encodeURIComponent(conversacionId)}/${bloquear ? 'bloquear' : 'desbloquear'}`)
}
