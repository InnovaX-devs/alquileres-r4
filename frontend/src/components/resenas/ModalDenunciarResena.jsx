import { useState } from 'react'
import BotonesOpcion from '../BotonesOpcion'
import { denunciarResena } from '../../services/resenas'
import { MOTIVOS_DENUNCIA, TEXTO_MAXIMO, armarMotivoDenuncia } from '../../utils/resenas'
import { Aviso, Button, Modal, Textarea } from '../ui'

/**
 * Denunciar una reseña (#156): motivo (ofensiva, falsa, datos personales u otro) → POST /resenas/{id}/denuncias.
 * La revisa un administrador, que la oculta o desestima la denuncia.
 */
export default function ModalDenunciarResena({ resena, onCerrar }) {
  const [motivo, setMotivo] = useState(null)
  const [detalle, setDetalle] = useState('')
  const [errores, setErrores] = useState({})
  const [errorGeneral, setErrorGeneral] = useState(null)
  const [enviando, setEnviando] = useState(false)
  const [enviada, setEnviada] = useState(false)

  const esOtro = motivo === 'OTRO'
  // El prefijo ("Tiene datos personales: ") también cuenta para el máximo del backend
  const maximoDetalle = TEXTO_MAXIMO - 30

  const enviar = async (event) => {
    event.preventDefault()
    setErrorGeneral(null)

    const nuevos = {
      motivo: motivo ? null : 'Elegí un motivo',
      detalle: esOtro && !detalle.trim() ? 'Contanos el motivo' : null,
    }
    setErrores(nuevos)
    if (nuevos.motivo || nuevos.detalle) {
      document.getElementById(nuevos.motivo ? 'denuncia-motivo' : 'denuncia-detalle')?.focus()
      return
    }

    setEnviando(true)
    try {
      await denunciarResena(resena.id, armarMotivoDenuncia(motivo, detalle))
      setEnviada(true)
    } catch (e) {
      setErrorGeneral(e.detalles?.join('. ') || e.mensaje || 'No se pudo enviar la denuncia')
    } finally {
      setEnviando(false)
    }
  }

  return (
    <Modal titulo="Denunciar reseña" subtitulo={`Reseña de ${resena.nombreAutor}`} onCerrar={onCerrar}>
      {enviada ? (
        <div className="mt-6 text-center">
          <p className="font-bold text-green-700">¡Gracias por avisarnos!</p>
          <p className="mt-1 text-sm text-gray-600">Vamos a revisar la reseña.</p>
          <Button variante="secundario" onClick={onCerrar} className="mt-6">
            Cerrar
          </Button>
        </div>
      ) : (
        <form onSubmit={enviar} noValidate className="mt-5 space-y-5">
          <BotonesOpcion
            id="denuncia-motivo"
            label="¿Por qué la denunciás?"
            opciones={MOTIVOS_DENUNCIA}
            valor={motivo}
            onCambiar={(valor) => {
              setMotivo((actual) => (actual === valor ? null : valor))
              setErrores({})
            }}
            error={errores.motivo}
          />

          <Textarea
            id="denuncia-detalle"
            label={esOtro ? 'Contanos el motivo' : 'Detalle'}
            opcional={!esOtro}
            rows={3}
            maxLength={maximoDetalle}
            value={detalle}
            onChange={(e) => {
              setDetalle(e.target.value)
              setErrores((er) => ({ ...er, detalle: null }))
            }}
            error={errores.detalle}
            contador={{ actual: detalle.length, maximo: maximoDetalle }}
          />

          {errorGeneral && <Aviso tipo="error">{errorGeneral}</Aviso>}

          <div className="flex justify-end gap-2">
            <Button variante="secundario" onClick={onCerrar}>
              Cancelar
            </Button>
            <Button type="submit" variante="peligro" cargando={enviando}>
              {enviando ? 'Enviando...' : 'Denunciar'}
            </Button>
          </div>
        </form>
      )}
    </Modal>
  )
}
