import { useEffect, useState } from 'react'
import { useParams } from 'react-router-dom'
import TarjetaPropiedad from '../components/TarjetaPropiedad'
import ContactoPublicador from '../components/ContactoPublicador'
import BotonFavorito from '../components/BotonFavorito'
import Estrellas from '../components/resenas/Estrellas'
import TarjetaResena from '../components/resenas/TarjetaResena'
import { ErrorConReintento, Vacio } from '../components/EstadoCarga'
import { CargandoPagina } from '../components/ui'
import { useAuth } from '../hooks/useAuth'
import { obtenerPerfilInmobiliaria } from '../services/inmobiliarias'
import { formatearCantidadResenas, formatearMesAnio, formatearPromedio } from '../utils/resenas'

function Logo({ perfil }) {
  const [roto, setRoto] = useState(false)
  if (perfil.logoUrl && !roto) {
    return (
      <img
        src={perfil.logoUrl}
        alt={`Logo de ${perfil.nombre}`}
        onError={() => setRoto(true)}
        className="h-20 w-20 shrink-0 rounded-2xl bg-white object-contain p-1.5 shadow-sm"
      />
    )
  }
  return (
    <span aria-hidden="true" className="flex h-20 w-20 shrink-0 items-center justify-center rounded-2xl bg-sol-200 font-display text-4xl font-bold text-pino-800">
      {perfil.nombre?.trim()?.[0]?.toUpperCase() ?? '?'}
    </span>
  )
}

/** Perfil público de una inmobiliaria: datos, puntuación (de las reseñas de sus propiedades), propiedades y reseñas. */
export default function PerfilInmobiliaria() {
  const { id } = useParams()
  const { estaAutenticado, usuario } = useAuth()
  const [resultado, setResultado] = useState(null) // { clave, perfil, error }
  const [intento, setIntento] = useState(0)
  // Con sesión verificada el perfil trae el contacto: se vuelve a pedir si cambia la sesión
  const clave = `${id}#${intento}#${estaAutenticado}#${usuario?.verificado ?? ''}`

  useEffect(() => {
    let cancelado = false
    obtenerPerfilInmobiliaria(id)
      .then((perfil) => !cancelado && setResultado({ clave, perfil, error: null }))
      .catch((e) => !cancelado && setResultado({ clave, perfil: null, error: e }))
    return () => {
      cancelado = true
    }
  }, [id, clave])

  if (!resultado || resultado.clave !== clave) return <CargandoPagina etiqueta="Cargando inmobiliaria" />

  if (resultado.error) {
    if (resultado.error.status === 404) {
      return <Vacio titulo="No encontramos esta inmobiliaria" texto="Puede que se haya dado de baja." accion="Ver propiedades" to="/" />
    }
    return <ErrorConReintento mensaje={resultado.error.mensaje || 'No se pudo cargar la inmobiliaria'} onReintentar={() => setIntento((n) => n + 1)} />
  }

  const { perfil } = resultado
  const desde = formatearMesAnio(perfil.desde)
  const conResenas = perfil.cantidadResenas > 0

  return (
    <div>
      <header className="flex flex-wrap items-start gap-5">
        <Logo perfil={perfil} />
        <div className="min-w-0 flex-1">
          <div className="flex flex-wrap items-center gap-x-3 gap-y-1">
            <h1 className="text-[2.25rem] leading-tight font-extrabold tracking-[-0.03em] text-gray-900">{perfil.nombre}</h1>
            {perfil.verificada && (
              <span className="inline-flex items-center gap-1 rounded-full bg-rio-100 px-3 py-1 text-sm font-bold text-rio-800">
                <svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.6" strokeLinecap="round" strokeLinejoin="round" className="h-4 w-4">
                  <path d="m5 12.5 4.5 4.5L19 7.5" />
                </svg>
                Verificada
              </span>
            )}
          </div>
          <div className="mt-2 flex flex-wrap items-center gap-x-3 gap-y-1 text-[15px] text-gray-600">
            {conResenas ? (
              <>
                <span className="font-display text-xl font-extrabold text-gray-900 tabular-nums">{formatearPromedio(perfil.promedio)}</span>
                <Estrellas valor={perfil.promedio} etiqueta={`Puntuación: ${formatearPromedio(perfil.promedio)} de 5`} className="h-5 w-5" />
                <span>{formatearCantidadResenas(perfil.cantidadResenas)}</span>
              </>
            ) : (
              <span>Todavía sin reseñas</span>
            )}
            {desde && <span>· En Alkilea desde {desde}</span>}
          </div>
        </div>
        <BotonFavorito tipo="inmobiliaria" id={perfil.id} className="border-2 border-gray-200 shadow-none" />
      </header>

      <div className="mt-8 grid gap-8 lg:grid-cols-[minmax(0,1fr)_320px]">
        <div className="min-w-0">
          <h2 className="text-2xl font-bold tracking-[-0.02em] text-gray-900">
            {perfil.propiedades.length === 1 ? '1 propiedad disponible' : `${perfil.propiedades.length} propiedades disponibles`}
          </h2>
          {perfil.propiedades.length > 0 ? (
            <ul className="mt-5 grid gap-x-6 gap-y-10 sm:grid-cols-2">
              {perfil.propiedades.map((propiedad) => (
                <li key={propiedad.id}>
                  <TarjetaPropiedad propiedad={propiedad} />
                </li>
              ))}
            </ul>
          ) : (
            <p className="mt-3 text-[15px] text-gray-600">Ahora no tiene propiedades disponibles.</p>
          )}

          {conResenas && (
            <section className="mt-12" aria-labelledby="titulo-resenas-inmobiliaria">
              <h2 id="titulo-resenas-inmobiliaria" className="text-2xl font-bold tracking-[-0.02em] text-gray-900">
                Últimas reseñas
              </h2>
              <p className="mt-1 text-sm text-gray-500">
                Las escribieron personas que visitaron sus propiedades. La puntuación es sobre la atención de la inmobiliaria.
              </p>
              <ul className="mt-4 space-y-3">
                {perfil.resenas.map((resena) => (
                  <TarjetaResena key={resena.id} as="li" resena={resena} />
                ))}
              </ul>
            </section>
          )}
        </div>

        <aside className="lg:sticky lg:top-4 lg:self-start">
          <ContactoPublicador contacto={perfil.contacto} />
        </aside>
      </div>
    </div>
  )
}
