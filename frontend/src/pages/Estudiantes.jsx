import { useEffect, useMemo, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import TarjetaPropiedad from '../components/TarjetaPropiedad'
import FiltrosEstudiantes from '../components/FiltrosEstudiantes'
import { ErrorConReintento, Vacio } from '../components/EstadoCarga'
import { Button } from '../components/ui'
import SelectorOrden from '../components/SelectorOrden'
import VerMas from '../components/VerMas'
import { CLAVE_ORDEN, TARJETAS_POR_TANDA, esOrdenValido } from '../utils/orden'
import { useAuth } from '../hooks/useAuth'
import { listarPropiedadesEstudiantes } from '../services/propiedades'
import { CLAVES_FILTROS_ESTUDIANTES, POCAS_PUBLICACIONES, hayFiltrosEstudiantes } from '../utils/estudiantes'

const grilla = 'grid gap-x-6 gap-y-10 sm:grid-cols-2 lg:grid-cols-3'
const TARJETAS_DE_CARGA = 6
const TONOS_CARGA = ['bg-sol-200', 'bg-rio-100', 'bg-gray-200']

function TarjetaCargando({ indice }) {
  return (
    <div aria-hidden="true" className="animate-pulse">
      <div className={`aspect-[5/4] rounded-[18px] ${TONOS_CARGA[indice % TONOS_CARGA.length]}`} />
      <div className="mt-4 space-y-2.5">
        <div className="h-7 w-1/2 rounded-lg bg-gray-200" />
        <div className="h-4 w-3/4 rounded-lg bg-gray-200" />
        <div className="h-6 w-2/3 rounded-full bg-rio-100" />
      </div>
    </div>
  )
}

/** Hay pocas publicaciones: se invita a residencias y dueños a publicar. */
function InvitacionPublicar({ estaAutenticado }) {
  return (
    <section
      aria-labelledby="estudiantes-invitacion"
      className="mt-12 flex flex-wrap items-center justify-between gap-6 rounded-[22px] bg-sol-100 px-6 py-8 sm:px-10"
    >
      <div className="max-w-[52ch]">
        <h2 id="estudiantes-invitacion" className="text-2xl font-bold tracking-[-0.02em] text-pino-800">
          ¿Tenés una residencia o un lugar para estudiantes?
        </h2>
        <p className="mt-2 text-[17px] text-gray-700">
          Todavía hay pocas publicaciones en esta sección. Publicá tu residencia, pensión, habitación o departamento
          y contá qué garantías aceptás y si incluye servicios: es lo primero que miran los estudiantes.
        </p>
      </div>
      <Button to={estaAutenticado ? '/publicar' : '/login'} state={estaAutenticado ? undefined : { from: { pathname: '/publicar' } }}>
        Publicar un alojamiento
      </Button>
    </section>
  )
}

// Sección Estudiantes (#150). Como en el inicio, los filtros viven en la URL
// (?tipoAlojamiento=RESIDENCIA,PENSION&serviciosIncluidos=true): se mantienen al recargar y se pueden compartir.
export default function Estudiantes() {
  const { estaAutenticado } = useAuth()
  const [searchParams, setSearchParams] = useSearchParams()
  const consulta = searchParams.toString()

  const filtros = useMemo(() => {
    const params = new URLSearchParams(consulta)
    return Object.fromEntries(CLAVES_FILTROS_ESTUDIANTES.map((clave) => [clave, params.get(clave) ?? '']))
  }, [consulta])
  const conFiltros = hayFiltrosEstudiantes(filtros)
  const orden = useMemo(() => {
    const valor = new URLSearchParams(consulta).get(CLAVE_ORDEN) ?? ''
    return esOrdenValido(valor) ? valor : ''
  }, [consulta])

  const [resultado, setResultado] = useState(null)
  const [intento, setIntento] = useState(0)
  const clave = `${consulta}#${intento}`

  useEffect(() => {
    let cancelado = false
    listarPropiedadesEstudiantes(filtros, orden)
      .then((datos) => {
        if (!cancelado) setResultado({ clave, propiedades: datos ?? [], error: null })
      })
      .catch((e) => {
        if (!cancelado) setResultado({ clave, propiedades: [], error: e.mensaje || 'No se pudieron cargar los alojamientos' })
      })
    return () => {
      cancelado = true
    }
  }, [filtros, orden, clave])

  const cargando = !resultado || resultado.clave !== clave
  const propiedades = cargando ? [] : resultado.propiedades
  const error = cargando ? null : resultado.error

  const aplicarFiltros = (nuevos) => {
    const params = new URLSearchParams()
    for (const c of CLAVES_FILTROS_ESTUDIANTES) {
      const valor = String(nuevos[c] ?? '').trim()
      if (valor !== '') params.set(c, valor)
    }
    if (orden) params.set(CLAVE_ORDEN, orden)
    setSearchParams(params)
  }

  const cambiarOrden = (valor) => {
    const params = new URLSearchParams(consulta)
    if (valor) params.set(CLAVE_ORDEN, valor)
    else params.delete(CLAVE_ORDEN)
    setSearchParams(params)
  }

  const [tandas, setTandas] = useState({ consulta, cantidad: 1 })
  const cantidadTandas = tandas.consulta === consulta ? tandas.cantidad : 1

  let contenido
  if (cargando) {
    contenido = (
      <div className={grilla} role="status" aria-label="Cargando alojamientos">
        {Array.from({ length: TARJETAS_DE_CARGA }, (_, i) => (
          <TarjetaCargando key={i} indice={i} />
        ))}
      </div>
    )
  } else if (error) {
    contenido = <ErrorConReintento mensaje={error} onReintentar={() => setIntento((n) => n + 1)} />
  } else if (propiedades.length === 0 && conFiltros) {
    contenido = (
      <Vacio
        titulo="No hay alojamientos que coincidan con tu búsqueda"
        texto="Probá con otros filtros o limpialos para ver todos."
        accion="Ver todos los alojamientos"
        onAccion={() => aplicarFiltros({})}
      />
    )
  } else if (propiedades.length > 0) {
    const visibles = propiedades.slice(0, cantidadTandas * TARJETAS_POR_TANDA)
    contenido = (
      <>
        <ul className={grilla}>
          {visibles.map((propiedad) => (
            <li key={propiedad.id}>
              <TarjetaPropiedad propiedad={propiedad} paraEstudiantes />
            </li>
          ))}
        </ul>
        <VerMas
          restantes={propiedades.length - visibles.length}
          onVerMas={() => setTandas({ consulta, cantidad: cantidadTandas + 1 })}
        />
      </>
    )
  }

  const cantidad = !cargando && !error ? propiedades.length : null
  // Sin filtros y con pocas publicaciones (o ninguna), se invita a publicar
  const pocas = cantidad !== null && !conFiltros && cantidad < POCAS_PUBLICACIONES

  return (
    <div>
      {/* Hero propio de la sección, con el buscador superpuesto abajo como en el inicio */}
      <section className="relative -mt-6 overflow-hidden rounded-[28px] bg-rio-600 px-6 pb-[116px] pt-12 sm:px-14 sm:pt-[72px]">
        {/* Decorativo: círculo coral con un birrete de línea */}
        <div
          aria-hidden="true"
          className="absolute right-16 top-1/2 hidden aspect-square w-[300px] max-w-[34%] -translate-y-[58%] items-center justify-center rounded-full bg-sol-400 md:flex"
        >
          <svg viewBox="0 0 100 100" fill="none" className="w-[52%]">
            <path d="M12 42 50 26l38 16-38 16L12 42Z" className="stroke-pino-800" strokeWidth="4" strokeLinejoin="round" />
            <path d="M28 50v16c0 5 10 10 22 10s22-5 22-10V50" className="stroke-pino-800" strokeWidth="4" strokeLinecap="round" />
            <path d="M88 42v20" className="stroke-pino-800" strokeWidth="4" strokeLinecap="round" />
          </svg>
        </div>
        <div className="relative max-w-[620px]">
          <p className="mb-[18px] text-[15px] font-bold text-sol-300">Para estudiantes en Río Cuarto</p>
          <h1 className="text-[clamp(40px,5.6vw,72px)] font-bold leading-[1.02] tracking-[-0.04em] text-white">
            Un lugar para vivir mientras estudiás
          </h1>
          <p className="mt-5 max-w-[44ch] text-[19px] leading-relaxed text-rio-50">
            Residencias, pensiones, habitaciones y departamentos chicos. Filtrá por la garantía que tenés y mirá si los
            servicios ya están incluidos.
          </p>
        </div>
      </section>

      <div className="relative">
        <FiltrosEstudiantes valores={filtros} onAplicar={aplicarFiltros} />
      </div>

      <div className="mb-7 mt-16 flex flex-wrap items-end justify-between gap-x-6 gap-y-3">
        <h2 className="text-[30px] font-bold tracking-[-0.03em]">
          {cantidad === null
            ? 'Alojamientos para estudiantes'
            : `${cantidad} ${cantidad === 1 ? 'alojamiento disponible' : 'alojamientos disponibles'}`}
        </h2>
        {cantidad > 1 && <SelectorOrden valor={orden} onCambiar={cambiarOrden} id="orden-estudiantes" />}
      </div>
      {contenido}
      {pocas && <InvitacionPublicar estaAutenticado={estaAutenticado} />}
    </div>
  )
}
