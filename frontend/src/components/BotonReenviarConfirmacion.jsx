import { useState } from 'react'
import { Button } from './ui'
import { useToast } from '../hooks/useToast'
import { reenviarConfirmacion } from '../services/confirmacionEmail'

/**
 * Pide un nuevo email de confirmación (#108). Después de mandarlo queda deshabilitado: el backend
 * no deja pedir otro hasta pasado un minuto.
 */
export default function BotonReenviarConfirmacion({ email, variante = 'advertencia', className = '' }) {
  const toast = useToast()
  const [enviando, setEnviando] = useState(false)
  const [enviado, setEnviado] = useState(false)

  const reenviar = async () => {
    setEnviando(true)
    try {
      await reenviarConfirmacion()
      setEnviado(true)
      toast.exito(email ? `Te mandamos un nuevo enlace a ${email}.` : 'Te mandamos un nuevo enlace.')
    } catch (e) {
      // 503: el backend no pudo mandar el email (los 5xx no muestran el mensaje del backend)
      toast.error(e.status === 503 ? 'No pudimos enviar el email. Probá de nuevo en unos minutos.' : e)
    } finally {
      setEnviando(false)
    }
  }

  if (enviado) {
    return <p className={`text-sm font-bold ${className}`}>Listo, revisá tu correo (también la carpeta de spam).</p>
  }

  return (
    <Button variante={variante} tamanio="sm" onClick={reenviar} cargando={enviando} className={className}>
      Reenviar email de confirmación
    </Button>
  )
}
