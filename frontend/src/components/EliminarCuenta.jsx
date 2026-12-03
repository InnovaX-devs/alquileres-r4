import { useState } from 'react'
import { useNavigate } from 'react-router-dom'
import { Aviso, Button, Card, Input, Modal } from './ui'
import { useAuth } from '../hooks/useAuth'
import { useToast } from '../hooks/useToast'
import { eliminarCuenta } from '../services/cuenta'

/**
 * Sección "Eliminar cuenta" del perfil. Pide la contraseña en un modal; al terminar cierra la sesión.
 * El back explica si no se puede (por ejemplo, si administra una inmobiliaria).
 */
export default function EliminarCuenta() {
  const { logout } = useAuth()
  const toast = useToast()
  const navigate = useNavigate()
  const [abierto, setAbierto] = useState(false)
  const [password, setPassword] = useState('')
  const [error, setError] = useState(null)
  const [enviando, setEnviando] = useState(false)

  const cerrar = () => {
    if (enviando) return
    setAbierto(false)
    setPassword('')
    setError(null)
  }

  const confirmar = async (event) => {
    event.preventDefault()
    if (!password) {
      setError('Ingresá tu contraseña para confirmar')
      return
    }
    setEnviando(true)
    setError(null)
    try {
      await eliminarCuenta(password)
      logout()
      toast.exito('Tu cuenta se eliminó.')
      navigate('/', { replace: true })
    } catch (e) {
      setError(e.status === 403 ? 'La contraseña no es correcta' : e.mensaje || 'No se pudo eliminar la cuenta')
      setEnviando(false)
    }
  }

  return (
    <Card as="section" className="mt-6 border-2 border-red-100">
      <h2 className="text-xl font-bold">Eliminar cuenta</h2>
      <p className="mt-2 text-[15px] text-gray-600">
        Se borran tus datos personales, tus propiedades publicadas como particular (con sus fotos), tus favoritos,
        alertas y pedidos de visita. Tus reseñas quedan publicadas a nombre de &quot;Usuario&quot;. No se puede deshacer.
      </p>
      <Button variante="peligroSuave" tamanio="sm" className="mt-4" onClick={() => setAbierto(true)}>
        Eliminar mi cuenta
      </Button>

      {abierto && (
        <Modal titulo="¿Eliminar tu cuenta?" subtitulo="Esto no se puede deshacer." onCerrar={cerrar}>
          <form onSubmit={confirmar} noValidate className="space-y-4">
            <Input
              id="password-eliminar"
              label="Tu contraseña"
              type="password"
              autoComplete="current-password"
              value={password}
              onChange={(e) => setPassword(e.target.value)}
            />
            {error && <Aviso tipo="error">{error}</Aviso>}
            <div className="flex flex-wrap justify-end gap-2">
              <Button variante="secundario" onClick={cerrar} disabled={enviando}>
                Cancelar
              </Button>
              <Button type="submit" variante="peligro" cargando={enviando}>
                Eliminar definitivamente
              </Button>
            </div>
          </form>
        </Modal>
      )}
    </Card>
  )
}
