import { useEffect, useRef, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { useAuth } from '../hooks/useAuth'
import { confirmarEmail } from '../services/confirmacionEmail'
import BotonReenviarConfirmacion from '../components/BotonReenviarConfirmacion'
import { Aviso, Button, CargandoPagina } from '../components/ui'

/**
 * Página del enlace que llega por email (#108): /confirmar-email?token=...
 * Es pública: el enlace se puede abrir en otro dispositivo, sin sesión.
 */
export default function ConfirmarEmail() {
  const [params] = useSearchParams()
  const token = params.get('token') ?? ''
  const { estaAutenticado, usuario, recargarUsuario } = useAuth()

  // { estado: 'confirmando' | 'ok' | 'error', mensaje? }
  const [resultado, setResultado] = useState(
    token ? { estado: 'confirmando' } : { estado: 'error', mensaje: 'El enlace de confirmación no es válido' },
  )

  // El token sirve una sola vez: en desarrollo StrictMode corre el efecto dos veces y la segunda
  // llamada daría "ya fue usado". Se recuerda qué token ya se mandó.
  const enviado = useRef(null)

  useEffect(() => {
    if (!token || enviado.current === token) return
    enviado.current = token
    confirmarEmail(token)
      .then(() => {
        setResultado({ estado: 'ok' })
        // Si tiene la sesión abierta, se actualiza `verificado` sin volver a entrar
        if (estaAutenticado) recargarUsuario().catch(() => {})
      })
      .catch((e) => setResultado({ estado: 'error', mensaje: e.mensaje || 'No se pudo confirmar el email' }))
  }, [token, estaAutenticado, recargarUsuario])

  if (resultado.estado === 'confirmando') return <CargandoPagina etiqueta="Confirmando tu email" />

  return (
    <div className="mx-auto max-w-xl py-8">
      <h1 className="text-[2.25rem] leading-tight font-extrabold tracking-[-0.03em]">Confirmación de email</h1>

      {resultado.estado === 'ok' ? (
        <>
          <Aviso tipo="exito" titulo="¡Listo! Tu email quedó confirmado." className="mt-6">
            Si además tenés el perfil completo (nombre, teléfono y documento), ya podés ver el contacto de quienes
            publican.
          </Aviso>
          <div className="mt-6 flex flex-wrap gap-2">
            {estaAutenticado ? (
              <Button to="/perfil">Ir a mi perfil</Button>
            ) : (
              <Button to="/login">Iniciar sesión</Button>
            )}
            <Button variante="fantasma" to="/">
              Ver propiedades
            </Button>
          </div>
        </>
      ) : (
        <>
          <Aviso tipo="error" titulo="No pudimos confirmar tu email" className="mt-6">
            {resultado.mensaje}.
          </Aviso>
          <div className="mt-6">
            {!estaAutenticado && (
              <>
                <p className="text-[15px] text-gray-600">Iniciá sesión para pedir un enlace nuevo desde tu perfil.</p>
                <Button to="/login" state={{ from: { pathname: '/perfil' } }} className="mt-3">
                  Iniciar sesión
                </Button>
              </>
            )}
            {estaAutenticado && usuario?.emailVerificado && (
              <Button to="/perfil">Tu email ya está confirmado: ir a mi perfil</Button>
            )}
            {estaAutenticado && usuario && !usuario.emailVerificado && (
              <BotonReenviarConfirmacion email={usuario.email} variante="primario" />
            )}
          </div>
        </>
      )}
    </div>
  )
}
