import { useState } from 'react'
import { useLocation, useNavigate } from 'react-router-dom'
import { Aviso, Button, Modal } from '../ui'
import { useAuth } from '../../hooks/useAuth'
import { iniciarConversacion } from '../../services/conversaciones'
import { LARGO_MAXIMO_MENSAJE } from '../../utils/chat'

/** "Enviar mensaje" en el detalle: abre un modal para el primer mensaje y lleva a la conversación. */
export default function BotonEscribir({ propiedadId, tituloPropiedad }) {
  const { estaAutenticado } = useAuth()
  const navigate = useNavigate()
  const location = useLocation()
  const [abierto, setAbierto] = useState(false)
  const [texto, setTexto] = useState('')
  const [error, setError] = useState(null)
  const [enviando, setEnviando] = useState(false)

  if (!estaAutenticado) {
    return (
      <Button variante="secundario" to="/login" state={{ from: location }} anchoCompleto>
        Iniciá sesión para enviar un mensaje
      </Button>
    )
  }

  const enviar = async (event) => {
    event.preventDefault()
    if (!texto.trim()) {
      setError('Escribí un mensaje')
      return
    }
    setEnviando(true)
    setError(null)
    try {
      const conversacion = await iniciarConversacion(propiedadId, texto.trim())
      navigate(`/mensajes/${conversacion.id}`)
    } catch (e) {
      setError(e.mensaje || 'No se pudo enviar el mensaje')
      setEnviando(false)
    }
  }

  return (
    <>
      <Button variante="secundario" anchoCompleto onClick={() => setAbierto(true)}>
        Enviar mensaje
      </Button>
      {abierto && (
        <Modal titulo="Escribile a quien publica" subtitulo={tituloPropiedad} onCerrar={() => !enviando && setAbierto(false)}>
          <form onSubmit={enviar} noValidate className="space-y-4">
            <label htmlFor="primer-mensaje" className="block text-sm font-bold text-gray-700">
              Tu mensaje
            </label>
            <textarea
              id="primer-mensaje"
              rows={4}
              maxLength={LARGO_MAXIMO_MENSAJE}
              value={texto}
              onChange={(e) => setTexto(e.target.value)}
              placeholder="Hola, ¿sigue disponible? ¿Se puede visitar esta semana?"
              className="block w-full rounded-xl border-2 border-gray-200 px-3 py-2 text-[15px] focus:border-rio-600 focus:outline-none"
            />
            {error && <Aviso tipo="error">{error}</Aviso>}
            <div className="flex justify-end gap-2">
              <Button variante="secundario" onClick={() => setAbierto(false)} disabled={enviando}>
                Cancelar
              </Button>
              <Button type="submit" cargando={enviando}>
                Enviar
              </Button>
            </div>
          </form>
        </Modal>
      )}
    </>
  )
}
