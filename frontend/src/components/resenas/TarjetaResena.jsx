import { useCallback, useState } from 'react'
import { useLocation } from 'react-router-dom'
import { useAuth } from '../../hooks/useAuth'
import { responderResena } from '../../services/resenas'
import { useToast } from '../../hooks/useToast'
import { COINCIDENCIA_FOTOS, TEXTO_MAXIMO } from '../../utils/resenas'
import { formatearFechaHora } from '../../utils/visitas'
import { Button, Textarea } from '../ui'
import Estrellas from './Estrellas'
import ModalDenunciarResena from './ModalDenunciarResena'

function FormularioRespuesta({ resena, onRespondida }) {
  const [abierto, setAbierto] = useState(false)
  const [texto, setTexto] = useState('')
  const [error, setError] = useState(null)
  const [enviando, setEnviando] = useState(false)
  const toast = useToast()

  if (!abierto) {
    return (
      <Button variante="suave" tamanio="sm" onClick={() => setAbierto(true)} className="mt-3 -ml-3.5">
        Responder
      </Button>
    )
  }

  const enviar = async (event) => {
    event.preventDefault()
    if (!texto.trim()) {
      setError('Escribí tu respuesta')
      return
    }
    setEnviando(true)
    try {
      const respondida = await responderResena(resena.id, texto.trim())
      toast.exito('Respuesta publicada')
      onRespondida(respondida)
    } catch (e) {
      setError(e.detalles?.join('. ') || e.mensaje || 'No se pudo publicar la respuesta')
    } finally {
      setEnviando(false)
    }
  }

  return (
    <form onSubmit={enviar} noValidate className="mt-3 space-y-2">
      <Textarea
        id={`respuesta-${resena.id}`}
        label="Tu respuesta"
        ayuda="Se publica debajo de la reseña. Solo podés responder una vez."
        rows={3}
        autoFocus
        maxLength={TEXTO_MAXIMO}
        value={texto}
        onChange={(e) => {
          setTexto(e.target.value)
          setError(null)
        }}
        error={error}
        contador={{ actual: texto.length, maximo: TEXTO_MAXIMO }}
      />
      <div className="flex justify-end gap-2">
        <Button variante="secundario" tamanio="sm" onClick={() => setAbierto(false)} disabled={enviando}>
          Cancelar
        </Button>
        <Button type="submit" variante="oscuro" tamanio="sm" cargando={enviando}>
          {enviando ? 'Publicando...' : 'Publicar respuesta'}
        </Button>
      </div>
    </form>
  )
}

/**
 * Una reseña con la respuesta del publicador debajo (#156).
 *
 * @param {object}   props.resena
 * @param {boolean}  [props.puedeResponder]  muestra "Responder" si todavía no tiene respuesta (publicador)
 * @param {Function} [props.onRespondida]    recibe la reseña con la respuesta
 * @param {boolean}  [props.denunciable=true]
 * @param {string|Component} [props.as='article']
 */
export default function TarjetaResena({ resena, puedeResponder = false, onRespondida, denunciable = true, as: Etiqueta = 'article' }) {
  const { nombreAutor, coincideConFotos, puntuacionPublicador, comentario, fecha, respuesta, fechaRespuesta } = resena
  const coincidencia = COINCIDENCIA_FOTOS[coincideConFotos]
  const { estaAutenticado } = useAuth()
  const location = useLocation()
  const [denunciando, setDenunciando] = useState(false)
  const cerrarDenuncia = useCallback(() => setDenunciando(false), [])

  return (
    <Etiqueta className="rounded-2xl border border-gray-200 bg-white p-4">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div className="flex flex-wrap items-center gap-x-3 gap-y-1">
          <p className="font-bold text-gray-900">{nombreAutor}</p>
          <Estrellas valor={puntuacionPublicador} etiqueta={`Atención: ${puntuacionPublicador} de 5`} />
        </div>
        <p className="text-xs text-gray-500">{formatearFechaHora(fecha)}</p>
      </div>

      {coincidencia && (
        <span className={`mt-2 inline-block rounded-full border px-2.5 py-0.5 text-xs font-bold ${coincidencia.clases}`}>
          {coincidencia.label}
        </span>
      )}

      {comentario && <p className="mt-2 whitespace-pre-line text-[15px] text-gray-700">{comentario}</p>}

      {respuesta ? (
        <div className="mt-3 rounded-xl border-l-4 border-rio-300 bg-rio-50 px-3 py-2">
          <p className="text-sm font-bold text-rio-800">
            Respuesta de quien publica <span className="font-normal text-gray-500">· {formatearFechaHora(fechaRespuesta)}</span>
          </p>
          <p className="mt-1 whitespace-pre-line text-[15px] text-gray-700">{respuesta}</p>
        </div>
      ) : (
        puedeResponder && <FormularioRespuesta resena={resena} onRespondida={onRespondida} />
      )}

      {denunciable && (
        <div className="mt-2 flex justify-end">
          {estaAutenticado ? (
            <Button variante="peligroSuave" tamanio="sm" onClick={() => setDenunciando(true)}>
              Denunciar
            </Button>
          ) : (
            <Button variante="fantasma" tamanio="sm" to="/login" state={{ from: location }}>
              Iniciá sesión para denunciar
            </Button>
          )}
        </div>
      )}

      {denunciando && <ModalDenunciarResena resena={resena} onCerrar={cerrarDenuncia} />}
    </Etiqueta>
  )
}
