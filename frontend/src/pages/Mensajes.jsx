import { useCallback, useEffect, useState } from 'react'
import { useParams } from 'react-router-dom'
import ListaConversaciones from '../components/chat/ListaConversaciones'
import VistaConversacion from '../components/chat/VistaConversacion'
import { CargandoPagina } from '../components/ui'
import { ErrorConReintento, Vacio } from '../components/EstadoCarga'
import { listarConversaciones, onMensajesCambiados } from '../services/conversaciones'
import { INTERVALO_NO_LEIDOS_MS } from '../utils/chat'

/**
 * Mensajes: la lista de conversaciones y la abierta (/mensajes/:id). En pantallas grandes van una al
 * lado de la otra; en el celular se ve una sola.
 */
export default function Mensajes() {
  const { id } = useParams()
  const [resultado, setResultado] = useState(null) // { conversaciones, error }
  const [intento, setIntento] = useState(0)

  const cargar = useCallback(() => {
    listarConversaciones()
      .then((datos) => setResultado({ conversaciones: datos ?? [], error: null }))
      .catch((e) =>
        setResultado((anterior) => anterior?.conversaciones?.length
          ? anterior // si ya había una lista, se deja la que estaba
          : { conversaciones: [], error: e.mensaje || 'No se pudieron cargar tus mensajes' }),
      )
  }, [])

  // La lista se refresca cada 30 segundos y cuando se leen mensajes (para los no leídos)
  useEffect(() => {
    cargar()
    const intervalo = setInterval(() => document.visibilityState === 'visible' && cargar(), INTERVALO_NO_LEIDOS_MS)
    const desuscribir = onMensajesCambiados(cargar)
    return () => {
      clearInterval(intervalo)
      desuscribir()
    }
  }, [cargar, intento])

  const actualizar = useCallback((cambiada) => {
    setResultado((anterior) => ({
      ...anterior,
      conversaciones: anterior.conversaciones
        .map((c) => (c.id === cambiada.id ? { ...c, ...cambiada } : c))
        .sort((a, b) => new Date(b.ultimoMensajeEn) - new Date(a.ultimoMensajeEn)),
    }))
  }, [])

  if (!resultado) return <CargandoPagina etiqueta="Cargando mensajes" />
  if (resultado.error) return <ErrorConReintento mensaje={resultado.error} onReintentar={() => setIntento((n) => n + 1)} />

  const { conversaciones } = resultado
  const abierta = conversaciones.find((c) => String(c.id) === String(id))

  return (
    <div>
      <h1 className={`text-[2.25rem] leading-tight font-extrabold tracking-[-0.03em] ${id ? 'max-lg:hidden' : ''}`}>Mensajes</h1>
      {conversaciones.length === 0 ? (
        <div className="mt-6">
          <Vacio
            titulo="Todavía no tenés mensajes"
            texto="Desde el detalle de una propiedad podés escribirle a quien la publica."
            accion="Ver propiedades"
            to="/"
          />
        </div>
      ) : (
        <div className="mt-6 grid h-[calc(100vh-220px)] min-h-[480px] overflow-hidden rounded-2xl border-2 border-gray-200 bg-white lg:grid-cols-[340px_minmax(0,1fr)] max-lg:mt-0">
          <div className={`min-h-0 overflow-y-auto border-gray-100 lg:border-r ${id ? 'max-lg:hidden' : ''}`}>
            <ListaConversaciones conversaciones={conversaciones} activaId={id} />
          </div>
          <div className={`min-h-0 ${id ? '' : 'max-lg:hidden'}`}>
            {abierta ? (
              <VistaConversacion key={abierta.id} conversacion={abierta} onCambio={actualizar} />
            ) : (
              <div className="flex h-full items-center justify-center p-6 text-center text-gray-500">
                {id ? 'No encontramos esta conversación.' : 'Elegí una conversación para ver los mensajes.'}
              </div>
            )}
          </div>
        </div>
      )}
    </div>
  )
}
