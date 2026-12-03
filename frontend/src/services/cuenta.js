import { api } from './api'

/** Eliminar la propia cuenta: DELETE /usuarios/me con la contraseña actual para confirmar. */
export function eliminarCuenta(password) {
  return api.delete('/usuarios/me', { body: { password } })
}
