import { api } from './api'

/** Perfil público de una inmobiliaria: GET /inmobiliarias/{id}/perfil. Con sesión verificada incluye el contacto. */
export function obtenerPerfilInmobiliaria(id) {
  return api.get(`/inmobiliarias/${encodeURIComponent(id)}/perfil`)
}

/** Inmobiliarias que faltan verificar (solo ADMIN): GET /inmobiliarias/sin-verificar. */
export function listarInmobiliariasSinVerificar() {
  return api.get('/inmobiliarias/sin-verificar')
}

/** Verificar o quitar la verificación (solo ADMIN): PATCH /inmobiliarias/{id}/verificacion. */
export function cambiarVerificacionInmobiliaria(id, verificada) {
  return api.patch(`/inmobiliarias/${encodeURIComponent(id)}/verificacion`, { verificada })
}
