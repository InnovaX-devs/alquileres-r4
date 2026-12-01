import { api } from './api'

// Confirmación del email (#108)

/** Confirma el email con el token del enlace: POST /auth/confirmar-email (público). */
export function confirmarEmail(token) {
  return api.post('/auth/confirmar-email', { token }, { auth: false })
}

/** Manda un enlace nuevo al email del usuario logueado: POST /auth/reenviar-confirmacion. */
export function reenviarConfirmacion() {
  return api.post('/auth/reenviar-confirmacion')
}
