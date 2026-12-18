import { api } from './api'

/** Eliminar la propia cuenta: DELETE /usuarios/me con la contraseña actual para confirmar. */
export function eliminarCuenta(password) {
  return api.delete('/usuarios/me', { body: { password } })
}

/** Activar la opción de publicar en una cuenta creada para buscar: POST /usuarios/publicador. */
export function activarPublicacion() {
  return api.post('/usuarios/publicador')
}
