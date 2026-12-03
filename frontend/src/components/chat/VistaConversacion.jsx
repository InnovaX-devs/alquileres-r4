import { useEffect, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import { Aviso, Button, Spinner } from '../ui'
import { useToast } from '../../hooks/useToast'
import { avisarMensajesCambiados, bloquearConversacion, enviarMensaje, listarMensajes } from '../../services/conversaciones'
import { INTERVALO_MENSAJES_MS, LARGO_MAXIMO_MENSAJE, agregarMensajes, formatearMomento, ultimoId } from '../../utils/chat'

/**
 * Una conversación abierta: los mensajes, el campo para escribir y el menú para bloquear.
 * Busca mensajes nuevos cada 5 segundos mientras la pestaña está visible.
 *
 * @param {object}   props.conversacion  de GET /conversaciones
 * @param {Function} props.onCambio      recibe la conversación actualizada (bloqueo, último mensaje)
 */
export default function VistaConversacion({ conversacion, onCambio }) {
  const toast = useToast()
  const [estado, setEstado] = useState({ id: null, mensajes: [], error: null })
  const [texto, setTexto] = useState('')
  const [enviando, setEnviando] = useState(false)
  const [bloqueando, setBloqueando] = useState(false)
  const lista = useRef(null)
  const ultimo = useRef(0)
  const id = conversacion.id
  const cargado = estado.id === id

  // Primera carga y consulta periódica de los nuevos
  useEffect(() => {
    let vigente = true
    ultimo.current = 0

    const traer = async (primera) => {
      if (!primera && document.visibilityState !== 'visible') return
      try {
        const nuevos = await listarMensajes(id, ultimo.current)
        if (!vigente) return
        setEstado((anterior) => {
          const base = anterior.id === id ? anterior.mensajes : []
          const mensajes = agregarMensajes(base, nuevos ?? [])
          ultimo.current = ultimoId(mensajes)
          return { id, mensajes, error: null }
        })
        if (nuevos?.length) avisarMensajesCambiados()
      } catch (e) {
        if (vigente && primera) setEstado({ id, mensajes: [], error: e.mensaje || 'No se pudo cargar la conversación' })
      }
    }

    traer(true)
    const intervalo = setInterval(() => traer(false), INTERVALO_MENSAJES_MS)
    return () => {
      vigente = false
      clearInterval(intervalo)
    }
  }, [id])

  // Baja al último mensaje cuando llegan nuevos
  const cantidad = cargado ? estado.mensajes.length : 0
  useEffect(() => {
    if (lista.current) lista.current.scrollTop = lista.current.scrollHeight
  }, [cantidad])

  const enviar = async (event) => {
    event?.preventDefault()
    const limpio = texto.trim()
    if (!limpio || enviando) return
    setEnviando(true)
    try {
      const mensaje = await enviarMensaje(id, limpio)
      setTexto('')
      setEstado((anterior) => {
        const mensajes = agregarMensajes(anterior.mensajes, [mensaje])
        ultimo.current = ultimoId(mensajes)
        return { ...anterior, mensajes }
      })
      onCambio({ ...conversacion, ultimoMensaje: limpio, ultimoMensajeEn: mensaje.enviadoEn })
    } catch (e) {
      toast.error(e, 'No se pudo enviar el mensaje')
    } finally {
      setEnviando(false)
    }
  }

  // Enter envía; Shift+Enter hace un salto de línea
  const teclas = (event) => {
    if (event.key === 'Enter' && !event.shiftKey && !event.nativeEvent.isComposing) {
      event.preventDefault()
      enviar()
    }
  }

  const cambiarBloqueo = async () => {
    setBloqueando(true)
    try {
      const actualizada = await bloquearConversacion(id, !conversacion.bloqueada)
      onCambio(actualizada)
      toast.exito(actualizada.bloqueada ? 'Bloqueaste la conversación' : 'Desbloqueaste la conversación')
    } catch (e) {
      toast.error(e)
    } finally {
      setBloqueando(false)
    }
  }

  return (
    <section aria-label={`Conversación con ${conversacion.contraparte}`} className="flex h-full min-h-0 flex-col">
      <header className="flex items-center justify-between gap-3 border-b border-gray-100 px-4 py-3">
        <div className="min-w-0">
          <Link to="/mensajes" className="mb-1 inline-block text-sm font-bold text-rio-700 hover:underline lg:hidden">
            ← Conversaciones
          </Link>
          <h2 className="truncate text-lg font-bold text-gray-900">{conversacion.contraparte}</h2>
          <Link to={`/propiedades/${conversacion.propiedadId}`} className="block truncate text-sm text-rio-700 hover:underline">
            {conversacion.propiedadTitulo || `Propiedad #${conversacion.propiedadId}`}
          </Link>
        </div>
        {(!conversacion.bloqueada || conversacion.bloqueadaPorMi) && (
          <Button variante="peligroSuave" tamanio="sm" onClick={cambiarBloqueo} cargando={bloqueando}>
            {conversacion.bloqueada ? 'Desbloquear' : 'Bloquear'}
          </Button>
        )}
      </header>

      <div ref={lista} className="min-h-0 flex-1 space-y-2 overflow-y-auto bg-gray-50 px-4 py-4" aria-live="polite">
        {!cargado ? (
          <div className="flex justify-center py-10">
            <Spinner etiqueta="Cargando mensajes" className="text-rio-600" />
          </div>
        ) : estado.error ? (
          <Aviso tipo="error">{estado.error}</Aviso>
        ) : (
          estado.mensajes.map((m) => (
            <div key={m.id} className={`flex ${m.mio ? 'justify-end' : 'justify-start'}`}>
              <div
                className={`max-w-[80%] rounded-2xl px-3.5 py-2 text-[15px] shadow-sm ${
                  m.mio ? 'rounded-br-md bg-pino-800 text-white' : 'rounded-bl-md bg-white text-gray-900'
                }`}
              >
                {!m.mio && conversacion.soyPublicador === false && conversacion.contraparte !== m.autor && (
                  <p className="text-xs font-bold text-rio-700">{m.autor}</p>
                )}
                <p className="whitespace-pre-wrap break-words">{m.texto}</p>
                <p className={`mt-0.5 text-right text-[11px] ${m.mio ? 'text-white/70' : 'text-gray-500'}`}>
                  {formatearMomento(m.enviadoEn)}
                </p>
              </div>
            </div>
          ))
        )}
      </div>

      {conversacion.bloqueada ? (
        <p className="border-t border-gray-100 px-4 py-4 text-center text-sm text-gray-600">
          {conversacion.bloqueadaPorMi
            ? 'Bloqueaste esta conversación. Desbloqueala para volver a escribir.'
            : 'No podés escribir en esta conversación.'}
        </p>
      ) : (
        <form onSubmit={enviar} className="flex items-end gap-2 border-t border-gray-100 p-3">
          <label htmlFor="mensaje-nuevo" className="sr-only">
            Escribí un mensaje
          </label>
          <textarea
            id="mensaje-nuevo"
            rows={1}
            maxLength={LARGO_MAXIMO_MENSAJE}
            value={texto}
            onChange={(e) => setTexto(e.target.value)}
            onKeyDown={teclas}
            placeholder="Escribí un mensaje"
            className="max-h-32 min-h-11 flex-1 resize-none rounded-xl border-2 border-gray-200 bg-white px-3 py-2 text-[15px] focus:border-rio-600 focus:outline-none"
          />
          <Button type="submit" cargando={enviando} disabled={!texto.trim()}>
            Enviar
          </Button>
        </form>
      )}
    </section>
  )
}
