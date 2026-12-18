import { api } from './api'

/** Registra una inmobiliaria (POST /inmobiliarias): quien la crea queda como su administrador y ella, sin verificar. */
export function crearInmobiliaria(datos) {
  return api.post('/inmobiliarias', datos)
}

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
