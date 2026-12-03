import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import PestanasVisitas from '../components/PestanasVisitas'
import EstadoVisita from '../components/EstadoVisita'
import { Cargando, ErrorConReintento, Vacio } from '../components/EstadoCarga'
import Estrellas from '../components/resenas/Estrellas'
import ModalResenar from '../components/resenas/ModalResenar'
import { cancelarVisita, listarMisVisitas, obtenerMiAsistencia } from '../services/visitas'
import { listarMisResenas } from '../services/resenas'
import { Aviso, Button, Card } from '../components/ui'
import { useToast } from '../hooks/useToast'
import { HORAS_PARA_CANCELAR, formatearFechaCorta, formatearFechaHora, puedeCancelar, yaNoSePuedeCancelar } from '../utils/visitas'
import { puedeResenar } from '../utils/resenas'

/** Cancelar en dos pasos: el primer toque pide confirmación. */
function BotonCancelar({ solicitud, onCancelada }) {
  const toast = useToast()
  const [confirmando, setConfirmando] = useState(false)
  const [cancelando, setCancelando] = useState(false)

  const cancelar = async () => {
    setCancelando(true)
    try {
      const actualizada = await cancelarVisita(solicitud.id)
      onCancelada(actualizada)
      toast.exito('Cancelaste la visita. Le avisamos a quien publica.')
    } catch (e) {
      toast.error(e, 'No se pudo cancelar la visita')
      setCancelando(false)
      setConfirmando(false)
    }
  }

  if (!confirmando) {
    return (
      <Button variante="peligroSuave" tamanio="sm" onClick={() => setConfirmando(true)}>
        Cancelar visita
      </Button>
    )
  }
  return (
    <div className="flex flex-wrap items-center justify-end gap-2">
      <span className="text-sm text-gray-700">¿Seguro que querés cancelarla?</span>
      <Button variante="secundario" tamanio="sm" onClick={() => setConfirmando(false)} disabled={cancelando}>
        No
      </Button>
      <Button variante="peligro" tamanio="sm" onClick={cancelar} cargando={cancelando}>
        Sí, cancelar
      </Button>
    </div>
  )
}

function TarjetaSolicitud({ solicitud, resena, onResenar, onCancelada }) {
  const { propiedadId, tituloPropiedad, fechaPropuesta, fechaSolicitud, estado, observaciones, asistencia } = solicitud
  const cancelable = puedeCancelar(solicitud)
  // Aceptada, todavía no pasó, pero faltan menos de 3 horas: se explica por qué no hay botón
  const tarde = yaNoSePuedeCancelar(solicitud)
  return (
    <Card as="li" padding="sm">
      <div className="flex flex-wrap items-start justify-between gap-2">
        <Link to={`/propiedades/${propiedadId}`} className="font-bold text-rio-700 hover:underline">
          {tituloPropiedad || `Propiedad #${propiedadId}`}
        </Link>
        <EstadoVisita estado={estado} />
      </div>
      <dl className="mt-2 grid gap-x-6 gap-y-1 text-sm sm:grid-cols-2">
        <div>
          <dt className="inline text-gray-500">Fecha propuesta: </dt>
          <dd className="inline font-bold text-gray-900">{formatearFechaHora(fechaPropuesta)}</dd>
        </div>
        <div>
          <dt className="inline text-gray-500">Solicitada el: </dt>
          <dd className="inline text-gray-700">{formatearFechaHora(fechaSolicitud)}</dd>
        </div>
      </dl>
      {observaciones && <p className="mt-2 whitespace-pre-line text-sm text-gray-600">“{observaciones}”</p>}

      {asistencia === 'AUSENTE' && (
        <p className="mt-3 rounded-xl bg-red-50 px-3 py-2 text-sm text-red-800">Quien publica marcó que no fuiste a esta visita.</p>
      )}

      {cancelable && onCancelada && (
        <div className="mt-3 flex justify-end">
          <BotonCancelar solicitud={solicitud} onCancelada={onCancelada} />
        </div>
      )}
      {tarde && (
        <p className="mt-3 text-right text-xs text-gray-500">
          Faltan menos de {HORAS_PARA_CANCELAR} horas: si no podés ir, avisale a quien publica.
        </p>
      )}

      {/* Reseña después de la visita (#156): solo aceptadas cuya fecha ya pasó, una por visita */}
      {resena ? (
        <p className="mt-3 flex flex-wrap items-center gap-2 rounded-xl bg-gray-100 px-3 py-2 text-sm text-gray-700">
          <span className="font-bold">Ya contaste cómo te fue</span>
          <Estrellas valor={resena.puntuacionPublicador} />
          {resena.respuesta && <span className="text-rio-700">· Quien publica te respondió</span>}
        </p>
      ) : (
        onResenar &&
        puedeResenar(solicitud) && (
          <div className="mt-3 flex justify-end">
            <Button variante="oscuro" onClick={() => onResenar(solicitud)}>
              Contar cómo te fue
            </Button>
          </div>
        )
      )}
    </Card>
  )
}

// Solicitudes de visita realizadas por el usuario (#80), con la reseña después de la visita (#156)
export default function MisVisitas() {
  const [resultado, setResultado] = useState(null)
  const [intento, setIntento] = useState(0)
  // Reseñas que ya escribí, por id de visita. null = no se pudieron cargar: no se ofrece reseñar
  const [resenas, setResenas] = useState(null)
  const [resenando, setResenando] = useState(null) // solicitud con el modal abierto
  // Ausencias y bloqueo: se muestran solo si hay algo que avisar
  const [asistencia, setAsistencia] = useState(null)
  const toast = useToast()

  useEffect(() => {
    let cancelado = false
    listarMisVisitas()
      .then((datos) => {
        if (!cancelado) setResultado({ intento, solicitudes: datos ?? [], error: null })
      })
      .catch((e) => {
        if (!cancelado) setResultado({ intento, solicitudes: [], error: e.mensaje || 'No se pudieron cargar tus solicitudes' })
      })
    obtenerMiAsistencia()
      .then((datos) => !cancelado && setAsistencia(datos))
      .catch(() => {})
    listarMisResenas()
      .then((datos) => {
        if (!cancelado) setResenas(new Map((datos ?? []).map((r) => [r.visitaId, r.resena])))
      })
      .catch(() => {
        if (!cancelado) setResenas(null)
      })
    return () => {
      cancelado = true
    }
  }, [intento])

  const cerrarModal = useCallback(() => setResenando(null), [])

  const alCancelar = (actualizada) => {
    setResultado((anterior) => ({
      ...anterior,
      solicitudes: anterior.solicitudes.map((s) => (s.id === actualizada.id ? { ...s, estado: actualizada.estado } : s)),
    }))
  }

  const alResenar = (resena) => {
    setResenas((anterior) => new Map(anterior).set(resenando.id, resena))
    setResenando(null)
    toast.exito('¡Gracias! Tu reseña ya está publicada')
  }

  let contenido
  if (!resultado || resultado.intento !== intento) {
    contenido = <Cargando etiqueta="Cargando tus solicitudes" />
  } else if (resultado.error) {
    contenido = <ErrorConReintento mensaje={resultado.error} onReintentar={() => setIntento((n) => n + 1)} />
  } else if (resultado.solicitudes.length === 0) {
    contenido = (
      <Vacio
        titulo="Todavía no solicitaste visitas"
        texto="Cuando encuentres una propiedad que te guste, pedí una visita desde su detalle."
        accion="Ver propiedades"
        to="/"
      />
    )
  } else {
    contenido = (
      <ul className="space-y-3">
        {resultado.solicitudes.map((s) => (
          <TarjetaSolicitud
            key={s.id}
            solicitud={s}
            resena={resenas?.get(s.id)}
            onResenar={resenas ? setResenando : null}
            onCancelada={alCancelar}
          />
        ))}
      </ul>
    )
  }

  return (
    <div>
      <PestanasVisitas />
      {asistencia?.bloqueadoHasta ? (
        <Aviso tipo="error" titulo="Por ahora no podés pedir visitas" className="mb-4">
          Quienes publican marcaron que no fuiste a {asistencia.ausencias} visitas. Vas a poder pedir visitas de nuevo a
          partir del {formatearFechaCorta(asistencia.bloqueadoHasta)}. Si no podés ir a una visita, cancelala con tiempo.
        </Aviso>
      ) : (
        asistencia?.ausencias > 0 && (
          <Aviso tipo="advertencia" className="mb-4">
            Tenés {asistencia.ausencias === 1 ? '1 ausencia' : `${asistencia.ausencias} ausencias`} a visitas. Con 3 en 90
            días no vas a poder pedir visitas por un mes. Si no podés ir, cancelá la visita hasta {HORAS_PARA_CANCELAR} horas
            antes.
          </Aviso>
        )
      )}
      {contenido}
      {resenando && <ModalResenar solicitud={resenando} onCerrar={cerrarModal} onResenada={alResenar} />}
    </div>
  )
}
