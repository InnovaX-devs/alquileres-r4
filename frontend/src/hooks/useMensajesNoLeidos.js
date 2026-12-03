import { useEffect, useState } from 'react'
import { useAuth } from './useAuth'
import { contarNoLeidos, onMensajesCambiados } from '../services/conversaciones'
import { INTERVALO_NO_LEIDOS_MS } from '../utils/chat'

/**
 * Mensajes sin leer (contador de la barra). Se consulta cada 30 segundos con la pestaña visible, al
 * volver a la pestaña y cuando se lee una conversación. Sin sesión devuelve 0.
 */
export function useMensajesNoLeidos() {
  const { token } = useAuth()
  const [conteo, setConteo] = useState({ token: null, cantidad: 0 })

  useEffect(() => {
    if (!token) return
    let vigente = true
    const consultar = () => {
      if (document.visibilityState !== 'visible') return
      contarNoLeidos()
        .then((datos) => vigente && setConteo({ token, cantidad: datos?.cantidad ?? 0 }))
        .catch(() => {})
    }
    consultar()
    const intervalo = setInterval(consultar, INTERVALO_NO_LEIDOS_MS)
    const desuscribir = onMensajesCambiados(consultar)
    document.addEventListener('visibilitychange', consultar)
    return () => {
      vigente = false
      clearInterval(intervalo)
      desuscribir()
      document.removeEventListener('visibilitychange', consultar)
    }
  }, [token])

  return token && conteo.token === token ? conteo.cantidad : 0
}
