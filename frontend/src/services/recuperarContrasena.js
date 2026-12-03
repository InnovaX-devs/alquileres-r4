import { api } from './api'

// Recuperar la contraseña con un enlace por email. Los dos endpoints son públicos.

/** POST /auth/recuperar-contrasena: responde lo mismo exista o no la cuenta. */
export function pedirEnlaceRecuperacion(email) {
  return api.post('/auth/recuperar-contrasena', { email }, { auth: false })
}

/** POST /auth/restablecer-contrasena con el token del enlace y la contraseña nueva. */
export function restablecerContrasena(token, password) {
  return api.post('/auth/restablecer-contrasena', { token, password }, { auth: false })
}
