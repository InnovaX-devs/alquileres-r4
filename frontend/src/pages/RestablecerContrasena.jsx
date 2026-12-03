import { useState } from 'react'
import { Link, useNavigate, useSearchParams } from 'react-router-dom'
import { Aviso, Button, Card, Input } from '../components/ui'
import PantallaAcceso from '../components/PantallaAcceso'
import { restablecerContrasena } from '../services/recuperarContrasena'

const PASSWORD_MIN = 8

/** Página del enlace que llega por email: /restablecer-contrasena?token=... */
export default function RestablecerContrasena() {
  const [params] = useSearchParams()
  const token = params.get('token') ?? ''
  const navigate = useNavigate()

  const [password, setPassword] = useState('')
  const [confirmacion, setConfirmacion] = useState('')
  const [errores, setErrores] = useState({})
  const [errorEnlace, setErrorEnlace] = useState(token ? null : 'El enlace no es válido')
  const [enviando, setEnviando] = useState(false)

  const enviar = async (event) => {
    event.preventDefault()
    const encontrados = {}
    if (password.length < PASSWORD_MIN) encontrados.password = `Tiene que tener al menos ${PASSWORD_MIN} caracteres`
    if (confirmacion !== password) encontrados.confirmacion = 'Las contraseñas no coinciden'
    setErrores(encontrados)
    if (Object.keys(encontrados).length > 0) return

    setEnviando(true)
    try {
      await restablecerContrasena(token, password)
      navigate('/login', { replace: true, state: { contrasenaCambiada: true } })
    } catch (e) {
      // 400: enlace inválido, vencido o ya usado
      setErrorEnlace(e.mensaje || 'No se pudo cambiar la contraseña')
      setEnviando(false)
    }
  }

  if (errorEnlace) {
    return (
      <PantallaAcceso titulo="Elegir contraseña nueva">
        <Aviso tipo="error" titulo="No pudimos usar este enlace">
          {errorEnlace}.
        </Aviso>
        <Button to="/recuperar-contrasena" anchoCompleto className="mt-4">
          Pedir un enlace nuevo
        </Button>
      </PantallaAcceso>
    )
  }

  return (
    <PantallaAcceso titulo="Elegir contraseña nueva">
      <Card as="form" onSubmit={enviar} noValidate className="space-y-4">
        <Input
          id="password"
          label="Contraseña nueva"
          type="password"
          autoComplete="new-password"
          value={password}
          onChange={(e) => setPassword(e.target.value)}
          error={errores.password}
          ayuda={`Al menos ${PASSWORD_MIN} caracteres.`}
        />
        <Input
          id="confirmacion"
          label="Repetir contraseña"
          type="password"
          autoComplete="new-password"
          value={confirmacion}
          onChange={(e) => setConfirmacion(e.target.value)}
          error={errores.confirmacion}
        />
        <Button type="submit" cargando={enviando} anchoCompleto>
          Cambiar contraseña
        </Button>
      </Card>
      <p className="mt-4 text-center text-sm text-gray-600">
        <Link to="/login" className="font-bold text-rio-600 hover:text-gray-900">
          Volver a ingresar
        </Link>
      </p>
    </PantallaAcceso>
  )
}
