import { useState } from 'react'
import BotonesOpcion from '../BotonesOpcion'
import { crearResena } from '../../services/resenas'
import { OPCIONES_COINCIDENCIA, TEXTO_MAXIMO } from '../../utils/resenas'
import { Aviso, Button, Modal, Textarea } from '../ui'

const OPCIONES_PUNTUACION = [1, 2, 3, 4, 5].map((n) => ({ valor: n, label: `${n} ★` }))

/**
 * "Contar cómo te fue" (#156): las tres preguntas de la reseña → POST /visitas/{id}/resena.
 *
 * @param {object}   props.solicitud   la visita (de GET /visitas/mias)
 * @param {Function} props.onCerrar
 * @param {Function} props.onResenada  recibe la reseña creada
 */
export default function ModalResenar({ solicitud, onCerrar, onResenada }) {
  const [coincide, setCoincide] = useState(null)
  const [puntuacion, setPuntuacion] = useState(null)
  const [comentario, setComentario] = useState('')
  const [errores, setErrores] = useState({})
  const [errorGeneral, setErrorGeneral] = useState(null)
  const [enviando, setEnviando] = useState(false)

  const enviar = async (event) => {
    event.preventDefault()
    setErrorGeneral(null)

    const nuevos = {
      coincide: coincide ? null : 'Elegí una opción',
      puntuacion: puntuacion ? null : 'Elegí una puntuación',
    }
    setErrores(nuevos)
    if (nuevos.coincide || nuevos.puntuacion) {
      document.getElementById(nuevos.coincide ? 'resena-coincide' : 'resena-puntuacion')?.focus()
      return
    }

    setEnviando(true)
    try {
      const resena = await crearResena(solicitud.id, {
        coincideConFotos: coincide,
        puntuacionPublicador: puntuacion,
        comentario,
      })
      onResenada(resena)
    } catch (e) {
      setErrorGeneral(e.detalles?.join('. ') || e.mensaje || 'No se pudo enviar la reseña')
    } finally {
      setEnviando(false)
    }
  }

  return (
    <Modal titulo="Contar cómo te fue" subtitulo={solicitud.tituloPropiedad} onCerrar={onCerrar}>
      <form onSubmit={enviar} noValidate className="mt-5 space-y-5">
        <BotonesOpcion
          id="resena-coincide"
          label="¿La propiedad era como en las fotos?"
          opciones={OPCIONES_COINCIDENCIA}
          valor={coincide}
          onCambiar={(valor) => {
            setCoincide((actual) => (actual === valor ? null : valor))
            setErrores((e) => ({ ...e, coincide: null }))
          }}
          error={errores.coincide}
        />

        <BotonesOpcion
          id="resena-puntuacion"
          label="¿Cómo te atendió quien publica?"
          ayuda="1 es muy mal, 5 es excelente"
          opciones={OPCIONES_PUNTUACION}
          valor={puntuacion}
          onCambiar={(valor) => {
            setPuntuacion((actual) => (actual === valor ? null : valor))
            setErrores((e) => ({ ...e, puntuacion: null }))
          }}
          error={errores.puntuacion}
        />

        <Textarea
          id="resena-comentario"
          label="¿Algo más que quieras contar?"
          opcional
          rows={3}
          maxLength={TEXTO_MAXIMO}
          placeholder="Ej: la cocina es más chica de lo que parece, pero la atención fue muy buena"
          value={comentario}
          onChange={(e) => setComentario(e.target.value)}
          contador={{ actual: comentario.length, maximo: TEXTO_MAXIMO }}
        />

        <p className="text-xs text-gray-500">La reseña se publica solo con tu nombre de pila.</p>

        {errorGeneral && <Aviso tipo="error">{errorGeneral}</Aviso>}

        <div className="flex justify-end gap-2">
          <Button variante="secundario" onClick={onCerrar}>
            Cancelar
          </Button>
          <Button type="submit" cargando={enviando}>
            {enviando ? 'Enviando...' : 'Publicar reseña'}
          </Button>
        </div>
      </form>
    </Modal>
  )
}
