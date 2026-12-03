import { useState } from 'react'
import { Link, useLocation } from 'react-router-dom'
import { Aviso, Button, Card, Input } from '../components/ui'
import PantallaAcceso from '../components/PantallaAcceso'
import { pedirEnlaceRecuperacion } from '../services/recuperarContrasena'

const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/

/** Pide el enlace para elegir una contraseña nueva. Siempre dice lo mismo, exista o no la cuenta. */
export default function RecuperarContrasena() {
  const location = useLocation()
  const [email, setEmail] = useState(location.state?.email ?? '')
  const [error, setError] = useState(null)
  const [enviando, setEnviando] = useState(false)
  const [enviado, setEnviado] = useState(false)

  const enviar = async (event) => {
    event.preventDefault()
    if (!EMAIL_REGEX.test(email.trim())) {
      setError('Ingresá un email válido')
      return
    }
    setError(null)
    setEnviando(true)
    try {
      await pedirEnlaceRecuperacion(email.trim())
      setEnviado(true)
    } catch (e) {
      setError(e.mensaje || 'No se pudo enviar el pedido')
    } finally {
      setEnviando(false)
    }
  }

  return (
    <PantallaAcceso titulo="Recuperar contraseña">
      {enviado ? (
        <Aviso tipo="exito" titulo="Revisá tu correo">
          Si <strong>{email.trim()}</strong> está registrado, te mandamos un enlace para elegir una contraseña nueva.
          Vence en 1 hora. Si no lo ves, mirá en spam.
        </Aviso>
      ) : (
        <Card as="form" onSubmit={enviar} noValidate className="space-y-4">
          <p className="text-[15px] text-gray-600">
            Escribí el email con el que te registraste y te mandamos un enlace para elegir una contraseña nueva.
          </p>
          <Input
            id="email"
            label="Email"
            type="email"
            autoComplete="email"
            value={email}
            onChange={(e) => setEmail(e.target.value)}
            error={error}
          />
          <Button type="submit" cargando={enviando} anchoCompleto>
            Enviar enlace
          </Button>
        </Card>
      )}

      <p className="mt-4 text-center text-sm text-gray-600">
        <Link to="/login" className="font-bold text-rio-600 hover:text-gray-900">
          Volver a ingresar
        </Link>
      </p>
    </PantallaAcceso>
  )
}
