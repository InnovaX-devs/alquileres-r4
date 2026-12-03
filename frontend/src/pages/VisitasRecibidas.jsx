import { useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import PestanasVisitas from '../components/PestanasVisitas'
import EstadoVisita from '../components/EstadoVisita'
import { Cargando, ErrorConReintento, Vacio } from '../components/EstadoCarga'
import { cambiarEstadoVisita, listarVisitasRecibidas, marcarAsistencia } from '../services/visitas'
import { formatearFechaHora, formatearHistorialAsistencia, visitaYaPaso } from '../utils/visitas'
import { formatearUbicacion } from '../utils/propiedad'
import { Button, Card } from '../components/ui'
import { useToast } from '../hooks/useToast'
import TarjetaResena from '../components/resenas/TarjetaResena'
import { listarResenasRecibidas } from '../services/resenas'

/** "¿Se presentó?" para visitas aceptadas que ya pasaron. Se puede corregir. */
function MarcarAsistencia({ solicitud, onMarcada }) {
  const toast = useToast()
  const [guardando, setGuardando] = useState(null)
  const actual = solicitud.asistencia

  const marcar = async (valor) => {
    setGuardando(valor)
    try {
      await marcarAsistencia(solicitud.id, valor)
      onMarcada(solicitud.id, valor)
      toast.exito(valor === 'PRESENTE' ? 'Marcaste que se presentó' : 'Marcaste que no se presentó')
    } catch (e) {
      toast.error(e, 'No se pudo guardar la asistencia')
    } finally {
      setGuardando(null)
    }
  }

  const boton = (valor, texto) => (
    <Button
      variante={actual === valor ? 'oscuro' : 'secundario'}
      tamanio="sm"
      aria-pressed={actual === valor}
      onClick={() => marcar(valor)}
      disabled={guardando !== null || actual === valor}
      cargando={guardando === valor}
    >
      {texto}
    </Button>
  )

  return (
    <div className="mt-4 flex flex-wrap items-center justify-end gap-2 border-t border-gray-100 pt-3">
      <span className="mr-auto text-sm text-gray-700">
        {actual ? 'Asistencia marcada. Podés corregirla:' : '¿Se presentó a la visita?'}
      </span>
      {boton('PRESENTE', 'Se presentó')}
      {boton('AUSENTE', 'No se presentó')}
    </div>
  )
}

function TarjetaRecibida({ solicitud, resena, onCambiarEstado, onRespondida, onAsistencia }) {
  const { id, estado, fechaPropuesta, fechaSolicitud, observaciones, solicitante, propiedad } = solicitud
  const ausencias = solicitante?.visitasAusentes ?? 0
  const [guardando, setGuardando] = useState(null) // 'ACEPTADA' | 'RECHAZADA' mientras se guarda
  const toast = useToast()

  const cambiar = async (nuevo) => {
    setGuardando(nuevo)
    try {
      await onCambiarEstado(id, nuevo)
      toast.exito(nuevo === 'ACEPTADA' ? 'Aceptaste la visita' : 'Rechazaste la visita')
    } catch (e) {
      toast.error(e, 'No se pudo actualizar la solicitud')
    } finally {
      setGuardando(null)
    }
  }

  return (
    <Card as="li" padding="sm">
      <div className="flex flex-wrap items-start justify-between gap-2">
        <div>
          <Link to={`/propiedades/${propiedad?.id}`} className="font-bold text-rio-700 hover:underline">
            {propiedad?.titulo || `Propiedad #${propiedad?.id}`}
          </Link>
          {propiedad && <p className="text-sm text-gray-500">{formatearUbicacion(propiedad)}</p>}
        </div>
        <EstadoVisita estado={estado} />
      </div>

      <div className="mt-3 grid gap-4 sm:grid-cols-2">
        <div className="text-sm">
          <p className="text-gray-500">Solicitante</p>
          <p className="font-bold text-gray-900">{solicitante?.nombre || 'Sin nombre'}</p>
          {/* Si va a las visitas que pide: ayuda a decidir si aceptar */}
          <p className={`text-xs ${ausencias > 0 ? 'font-bold text-red-700' : 'text-gray-500'}`}>
            {formatearHistorialAsistencia(solicitante)}
          </p>
          {solicitante?.email && (
            <a href={`mailto:${solicitante.email}`} className="block text-rio-600 hover:underline break-all">
              {solicitante.email}
            </a>
          )}
          {solicitante?.telefono && (
            <a href={`tel:${solicitante.telefono.replace(/[^\d+]/g, '')}`} className="block text-rio-600 hover:underline">
              {solicitante.telefono}
            </a>
          )}
        </div>
        <div className="text-sm">
          <p className="text-gray-500">Fecha propuesta</p>
          <p className="font-bold text-gray-900">{formatearFechaHora(fechaPropuesta)}</p>
          <p className="mt-1 text-xs text-gray-500">Solicitada el {formatearFechaHora(fechaSolicitud)}</p>
        </div>
      </div>

      {observaciones && <p className="mt-3 whitespace-pre-line text-sm text-gray-600">“{observaciones}”</p>}

      {/* Solo las pendientes se pueden responder: las procesadas no vuelven a PENDIENTE */}
      {estado === 'PENDIENTE' && (
        <div className="mt-4 flex justify-end gap-2">
          <Button
            variante="secundario"
            onClick={() => cambiar('RECHAZADA')}
            disabled={guardando !== null}
            cargando={guardando === 'RECHAZADA'}
          >
            {guardando === 'RECHAZADA' ? 'Rechazando...' : 'Rechazar'}
          </Button>
          <Button
            variante="exito"
            onClick={() => cambiar('ACEPTADA')}
            disabled={guardando !== null}
            cargando={guardando === 'ACEPTADA'}
          >
            {guardando === 'ACEPTADA' ? 'Aceptando...' : 'Aceptar'}
          </Button>
        </div>
      )}

      {visitaYaPaso(solicitud) && <MarcarAsistencia solicitud={solicitud} onMarcada={onAsistencia} />}

      {/* Reseña de quien visitó (#156): el publicador puede responderla una vez */}
      {resena && (
        <div className="mt-4">
          <p className="mb-2 text-sm font-bold text-gray-700">Reseña de la visita</p>
          <TarjetaResena resena={resena} puedeResponder onRespondida={(r) => onRespondida(id, r)} />
        </div>
      )}
    </Card>
  )
}

const FILTROS = [
  { valor: 'PENDIENTE', label: 'Pendientes' },
  { valor: 'RESENAS', label: 'Con reseña' },
  { valor: 'TODAS', label: 'Todas' },
]

// Solicitudes recibidas sobre las propiedades del publicador, con Aceptar y Rechazar (#81)
export default function VisitasRecibidas() {
  const [resultado, setResultado] = useState(null)
  const [intento, setIntento] = useState(0)
  const [filtro, setFiltro] = useState('PENDIENTE')
  // Respondidas en esta visita a la página: siguen visibles en "Pendientes" con su nuevo estado
  const [recienRespondidas, setRecienRespondidas] = useState(() => new Set())
  // Reseñas de mis propiedades por id de visita (#156). Si no cargan, las solicitudes se ven igual
  const [resenas, setResenas] = useState(() => new Map())

  useEffect(() => {
    let cancelado = false
    listarVisitasRecibidas()
      .then((datos) => {
        if (!cancelado) setResultado({ intento, solicitudes: datos ?? [], error: null })
      })
      .catch((e) => {
        if (!cancelado) setResultado({ intento, solicitudes: [], error: e.mensaje || 'No se pudieron cargar las solicitudes' })
      })
    listarResenasRecibidas()
      .then((datos) => {
        if (!cancelado) setResenas(new Map((datos ?? []).map((r) => [r.visitaId, r.resena])))
      })
      .catch(() => {})
    return () => {
      cancelado = true
    }
  }, [intento])

  // Actualiza la solicitud en la lista sin recargar la página
  const cambiarEstado = async (id, estado) => {
    const actualizada = await cambiarEstadoVisita(id, estado)
    setResultado((anterior) => ({
      ...anterior,
      solicitudes: anterior.solicitudes.map((s) => (s.id === id ? { ...s, estado: actualizada?.estado ?? estado } : s)),
    }))
    setRecienRespondidas((anterior) => new Set(anterior).add(id))
  }

  const alMarcarAsistencia = (id, asistencia) => {
    setResultado((anterior) => ({
      ...anterior,
      solicitudes: anterior.solicitudes.map((s) => (s.id === id ? { ...s, asistencia } : s)),
    }))
  }

  const alResponder = (visitaId, resena) => {
    setResenas((anterior) => new Map(anterior).set(visitaId, resena))
  }

  const elegirFiltro = (valor) => {
    setFiltro(valor)
    setRecienRespondidas(new Set())
  }

  let contenido
  if (!resultado || resultado.intento !== intento) {
    contenido = <Cargando etiqueta="Cargando solicitudes recibidas" />
  } else if (resultado.error) {
    contenido = <ErrorConReintento mensaje={resultado.error} onReintentar={() => setIntento((n) => n + 1)} />
  } else if (resultado.solicitudes.length === 0) {
    contenido = (
      <Vacio
        titulo="Todavía no recibiste solicitudes"
        texto="Cuando alguien pida visitar una de tus propiedades, vas a verlo acá."
        accion="Publicar una propiedad"
        to="/publicar"
      />
    )
  } else {
    const pendientes = resultado.solicitudes.filter((s) => s.estado === 'PENDIENTE')
    const conResena = resultado.solicitudes.filter((s) => resenas.has(s.id))
    const cantidades = { PENDIENTE: pendientes.length, RESENAS: conResena.length, TODAS: resultado.solicitudes.length }
    let visibles = resultado.solicitudes
    if (filtro === 'PENDIENTE') {
      visibles = resultado.solicitudes.filter((s) => s.estado === 'PENDIENTE' || recienRespondidas.has(s.id))
    } else if (filtro === 'RESENAS') {
      visibles = conResena
    }
    contenido = (
      <>
        <div role="group" aria-label="Filtrar solicitudes" className="mb-4 inline-flex gap-1 rounded-xl border-2 border-gray-200 bg-white p-1">
          {FILTROS.map(({ valor, label }) => (
            <button
              key={valor}
              onClick={() => elegirFiltro(valor)}
              aria-pressed={filtro === valor}
              className={`min-h-10 rounded-lg px-3.5 text-[15px] font-bold transition-colors focus:outline-none focus-visible:ring-3 focus-visible:ring-rio-600 ${
                filtro === valor ? 'bg-pino-800 text-white' : 'text-gray-600 hover:text-gray-900'
              }`}
            >
              {label} ({cantidades[valor]})
            </button>
          ))}
        </div>
        {visibles.length === 0 ? (
          filtro === 'RESENAS' ? (
            <Vacio
              titulo="Todavía no tenés reseñas"
              texto="Después de una visita aceptada, quien la hizo puede contar cómo le fue. Vas a verlo acá."
            />
          ) : (
            <Vacio titulo="No tenés solicitudes pendientes" texto="Ya respondiste todas. Podés verlas en “Todas”." />
          )
        ) : (
          <ul className="space-y-3">
            {visibles.map((s) => (
              <TarjetaRecibida
                key={s.id}
                solicitud={s}
                resena={resenas.get(s.id)}
                onCambiarEstado={cambiarEstado}
                onRespondida={alResponder}
                onAsistencia={alMarcarAsistencia}
              />
            ))}
          </ul>
        )}
      </>
    )
  }

  return (
    <div>
      <PestanasVisitas />
      {contenido}
    </div>
  )
}
