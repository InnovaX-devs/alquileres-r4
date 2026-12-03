import { useCallback, useEffect, useState } from 'react'
import { Link } from 'react-router-dom'
import { Button } from '../components/ui'
import { ErrorConReintento, Vacio } from '../components/EstadoCarga'
import { CargandoPagina } from '../components/ui'
import TarjetaResena from '../components/resenas/TarjetaResena'
import { useToast } from '../hooks/useToast'
import { desestimarDenuncias, listarResenasDenunciadas, ocultarResena } from '../services/resenas'
import { cambiarVerificacionInmobiliaria, listarInmobiliariasSinVerificar } from '../services/inmobiliarias'

/** Carga una lista y permite recargarla. */
function useLista(cargar) {
  const [estado, setEstado] = useState({ cargando: true, datos: [], error: null })
  const [intento, setIntento] = useState(0)
  useEffect(() => {
    let cancelado = false
    cargar()
      .then((datos) => !cancelado && setEstado({ cargando: false, datos: datos ?? [], error: null }))
      .catch((e) => !cancelado && setEstado({ cargando: false, datos: [], error: e.mensaje || 'No se pudo cargar' }))
    return () => {
      cancelado = true
    }
  }, [cargar, intento])
  const recargar = useCallback(() => setIntento((n) => n + 1), [])
  const quitar = useCallback((filtro) => setEstado((e) => ({ ...e, datos: e.datos.filter(filtro) })), [])
  return { ...estado, recargar, quitar }
}

function ResenasDenunciadas() {
  const toast = useToast()
  const { cargando, datos, error, recargar, quitar } = useLista(listarResenasDenunciadas)
  const [ocupada, setOcupada] = useState(null)

  const resolver = async (resenaId, accion) => {
    setOcupada(resenaId)
    try {
      if (accion === 'ocultar') await ocultarResena(resenaId)
      else await desestimarDenuncias(resenaId)
      quitar((item) => item.resena.id !== resenaId)
      toast.exito(accion === 'ocultar' ? 'Reseña ocultada.' : 'Denuncias desestimadas: la reseña sigue publicada.')
    } catch (e) {
      toast.error(e)
    } finally {
      setOcupada(null)
    }
  }

  if (cargando) return <CargandoPagina etiqueta="Cargando reseñas denunciadas" />
  if (error) return <ErrorConReintento mensaje={error} onReintentar={recargar} />
  if (datos.length === 0) return <Vacio titulo="No hay reseñas denunciadas" texto="Cuando alguien denuncie una reseña, aparece acá." />

  return (
    <ul className="space-y-6">
      {datos.map(({ resena, propiedadId, tituloPropiedad, denuncias }) => (
        <li key={resena.id} className="rounded-2xl border-2 border-gray-200 bg-white p-4">
          <p className="text-sm text-gray-600">
            En{' '}
            <Link to={`/propiedades/${propiedadId}`} className="font-bold text-rio-700 hover:underline">
              {tituloPropiedad || `la propiedad ${propiedadId}`}
            </Link>
          </p>
          <div className="mt-2">
            <TarjetaResena resena={resena} denunciable={false} />
          </div>
          <h3 className="mt-4 text-sm font-bold text-gray-900">
            {denuncias.length === 1 ? '1 denuncia' : `${denuncias.length} denuncias`}
          </h3>
          <ul className="mt-1 list-disc space-y-0.5 pl-5 text-[15px] text-gray-700">
            {denuncias.map((denuncia) => (
              <li key={denuncia.id}>{denuncia.motivo}</li>
            ))}
          </ul>
          <div className="mt-4 flex flex-wrap gap-2">
            <Button variante="peligro" tamanio="sm" cargando={ocupada === resena.id} onClick={() => resolver(resena.id, 'ocultar')}>
              Ocultar reseña
            </Button>
            <Button variante="secundario" tamanio="sm" disabled={ocupada === resena.id} onClick={() => resolver(resena.id, 'desestimar')}>
              Desestimar denuncias
            </Button>
          </div>
        </li>
      ))}
    </ul>
  )
}

function InmobiliariasSinVerificar() {
  const toast = useToast()
  const { cargando, datos, error, recargar, quitar } = useLista(listarInmobiliariasSinVerificar)
  const [ocupada, setOcupada] = useState(null)

  const verificar = async (inmobiliaria) => {
    setOcupada(inmobiliaria.id)
    try {
      await cambiarVerificacionInmobiliaria(inmobiliaria.id, true)
      quitar((item) => item.id !== inmobiliaria.id)
      toast.exito(`${inmobiliaria.nombre} quedó verificada.`)
    } catch (e) {
      toast.error(e)
    } finally {
      setOcupada(null)
    }
  }

  if (cargando) return <CargandoPagina etiqueta="Cargando inmobiliarias" />
  if (error) return <ErrorConReintento mensaje={error} onReintentar={recargar} />
  if (datos.length === 0) return <Vacio titulo="No hay inmobiliarias por verificar" texto="Todas las inmobiliarias registradas están verificadas." />

  return (
    <ul className="divide-y-2 divide-gray-200 rounded-2xl border-2 border-gray-200 bg-white">
      {datos.map((inmobiliaria) => (
        <li key={inmobiliaria.id} className="flex flex-wrap items-center justify-between gap-3 p-4">
          <div className="min-w-0">
            <Link to={`/inmobiliarias/${inmobiliaria.id}`} className="font-bold text-gray-900 hover:underline">
              {inmobiliaria.nombre}
            </Link>
            <p className="text-sm text-gray-600 break-all">
              {[inmobiliaria.email, inmobiliaria.telefono].filter(Boolean).join(' · ')}
            </p>
          </div>
          <Button tamanio="sm" cargando={ocupada === inmobiliaria.id} onClick={() => verificar(inmobiliaria)}>
            Verificar
          </Button>
        </li>
      ))}
    </ul>
  )
}

const PESTANAS = [
  { id: 'resenas', label: 'Reseñas denunciadas', Contenido: ResenasDenunciadas },
  { id: 'inmobiliarias', label: 'Inmobiliarias por verificar', Contenido: InmobiliariasSinVerificar },
]

/** Panel de administración: moderar reseñas denunciadas (#155) y verificar inmobiliarias (#61). */
export default function Admin() {
  const [activa, setActiva] = useState(PESTANAS[0].id)
  const { Contenido } = PESTANAS.find((p) => p.id === activa)

  const teclas = (event) => {
    if (!['ArrowLeft', 'ArrowRight'].includes(event.key)) return
    const i = PESTANAS.findIndex((p) => p.id === activa)
    const siguiente = PESTANAS[(i + (event.key === 'ArrowRight' ? 1 : PESTANAS.length - 1)) % PESTANAS.length]
    setActiva(siguiente.id)
    document.getElementById(`pestana-${siguiente.id}`)?.focus()
  }

  return (
    <div>
      <h1 className="text-[2.25rem] leading-tight font-extrabold tracking-[-0.03em]">Administración</h1>
      <div role="tablist" aria-label="Secciones" onKeyDown={teclas} className="mt-6 flex gap-1 border-b-2 border-gray-200">
        {PESTANAS.map((pestana) => {
          const seleccionada = pestana.id === activa
          return (
            <button
              key={pestana.id}
              id={`pestana-${pestana.id}`}
              type="button"
              role="tab"
              aria-selected={seleccionada}
              aria-controls={`panel-${pestana.id}`}
              tabIndex={seleccionada ? 0 : -1}
              onClick={() => setActiva(pestana.id)}
              className={`-mb-0.5 border-b-[3px] px-4 py-3 text-[15px] transition-colors focus:outline-none focus-visible:ring-3 focus-visible:ring-rio-600 ${
                seleccionada ? 'border-sol-400 font-bold text-gray-900' : 'border-transparent text-gray-600 hover:text-gray-900'
              }`}
            >
              {pestana.label}
            </button>
          )
        })}
      </div>
      <div id={`panel-${activa}`} role="tabpanel" aria-labelledby={`pestana-${activa}`} className="mt-6">
        <Contenido key={activa} />
      </div>
    </div>
  )
}
