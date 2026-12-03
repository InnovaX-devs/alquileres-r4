import { Outlet } from 'react-router-dom'
import { useAuth } from '../hooks/useAuth'
import { CargandoPagina } from './ui'
import { Vacio } from './EstadoCarga'

/**
 * Rutas solo para administradores. Va adentro de ProtectedRoute (ya hay sesión). La seguridad real
 * está en el back (SecurityConfig): esto solo evita mostrar una pantalla que no va a funcionar.
 */
export default function RutaAdmin() {
  const { usuario, cargando } = useAuth()
  if (cargando || !usuario) return <CargandoPagina etiqueta="Cargando" />
  if (usuario.rol !== 'ADMIN') {
    return <Vacio titulo="No tenés acceso a esta sección" texto="Es solo para administradores." accion="Ir al inicio" to="/" />
  }
  return <Outlet />
}
