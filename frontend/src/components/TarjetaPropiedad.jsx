import { useState } from 'react'
import { Link } from 'react-router-dom'
import BotonCompartir from './BotonCompartir'
import BotonComparar from './BotonComparar'
import BotonFavorito from './BotonFavorito'
import { TEXTO_SIN_PLAZAS, sinPlazas } from '../utils/alojamiento'
import { destacadosEstudiante } from '../utils/estudiantes'
import { disponibleYa, formatearDisponibilidad } from '../utils/disponibilidad'
import { formatearBajaPrecio, formatearHabitaciones, formatearPrecio, formatearUbicacion } from '../utils/propiedad'
import { esVenta, textoNoDisponible } from '../utils/operacion'

// Fondo de la foto mientras carga o si no hay: alterna coral, verde agua y arena
const TONOS_FOTO = ['bg-sol-200', 'bg-rio-100', 'bg-gray-200']

function SinFoto() {
  return (
    <div className="flex h-full w-full flex-col items-center justify-center gap-1 text-pino-800/60">
      <svg aria-hidden="true" viewBox="0 0 100 100" fill="none" className="h-14 w-14">
        <path d="M22 80V45L50 22l28 23v35" stroke="currentColor" strokeWidth="4" strokeLinecap="round" strokeLinejoin="round" />
      </svg>
      <span className="text-xs">Sin fotos</span>
    </div>
  )
}

/**
 * "Marta · dueño directo" o el nombre de la inmobiliaria. El de la inmobiliaria viene siempre en el
 * listado (inmobiliariaNombre); el de un particular, solo si el listado trae el contacto.
 */
function Publicador({ contacto, inmobiliariaNombre, tono }) {
  const nombre = (inmobiliariaNombre ?? contacto?.nombre)?.trim()
  if (!nombre) return null
  const texto = inmobiliariaNombre || contacto?.tipo === 'INMOBILIARIA' ? nombre : `${nombre} · dueño directo`
  return (
    <p className="mt-3.5 flex items-center gap-2 text-sm text-gray-600">
      <span
        aria-hidden="true"
        className={`inline-flex h-[26px] w-[26px] shrink-0 items-center justify-center rounded-full text-xs font-bold text-pino-800 ${tono}`}
      >
        {nombre[0].toUpperCase()}
      </span>
      <span className="line-clamp-1">{texto}</span>
    </p>
  )
}

/**
 * Tarjeta del listado público (#72): foto, precio con expensas, título y ubicación, detalle y
 * quién publica. Sin caja: la foto redondeada y el texto debajo.
 * Toda la tarjeta es un link al detalle de la propiedad; encima van el corazón de favorito (#82) y
 * el botón de compartir por WhatsApp (#151). Abajo a la izquierda de la foto, "Comparar" (#152).
 *
 * @param {object} props.propiedad  un elemento de GET /propiedades
 * @param {boolean} [props.conFavorito=true]  false en Mis propiedades (#78): no se guardan las propias
 * @param {boolean} [props.conComparar=true]  false en Mis propiedades: no tiene sentido comparar las propias
 * @param {boolean} [props.resaltada]  su pin está resaltado en el mapa del listado (#141)
 * @param {Function} [props.onResaltar]  recibe el id al pasar el mouse o enfocar la tarjeta, y null al salir
 * @param {boolean} [props.paraEstudiantes]  en la sección Estudiantes (#150): destaca tipo de alojamiento,
 *                                           garantía y "servicios incluidos"
 *
 * Si `propiedad.estado` es ALQUILADA, o es una residencia sin plazas (#149), lleva un cartel (se ve en
 * Mis propiedades y en Favoritos).
 */
export default function TarjetaPropiedad({
  propiedad,
  conFavorito = true,
  conComparar = true,
  resaltada = false,
  onResaltar,
  paraEstudiantes = false,
}) {
  const { id, titulo, precio, moneda, expensas, habitaciones, metrosCuadrados, imagenes, estado, disponibleDesde } = propiedad
  const alquilada = estado === 'ALQUILADA'
  const completa = !alquilada && sinPlazas(propiedad)
  // "Alquilada" o "Vendida"; las ventas disponibles llevan "En venta" para no confundirlas con alquileres
  const cartel = alquilada ? textoNoDisponible(propiedad) : completa ? TEXTO_SIN_PLAZAS : esVenta(propiedad) ? 'En venta' : null
  const foto = imagenes?.[0]
  const [fotoRota, setFotoRota] = useState(false)

  const baja = alquilada ? null : formatearBajaPrecio(propiedad)
  const ubicacion = formatearUbicacion(propiedad)
  const detalle = [formatearHabitaciones(habitaciones), metrosCuadrados && `${metrosCuadrados} m²`]
    .filter(Boolean)
    .join(' · ')
  const tono = TONOS_FOTO[(Number(id) || 0) % TONOS_FOTO.length]
  const destacados = paraEstudiantes ? destacadosEstudiante(propiedad) : []

  return (
    <div
      className="relative h-full"
      onMouseEnter={onResaltar ? () => onResaltar(id) : undefined}
      onMouseLeave={onResaltar ? () => onResaltar(null) : undefined}
      onFocus={onResaltar ? () => onResaltar(id) : undefined}
      onBlur={onResaltar ? () => onResaltar(null) : undefined}
    >
      <Link
        to={`/propiedades/${id}`}
        className="group block h-full rounded-[18px] focus:outline-none focus-visible:ring-3 focus-visible:ring-rio-600 focus-visible:ring-offset-4 focus-visible:ring-offset-gray-100"
      >
        <div
          className={`relative aspect-[5/4] overflow-hidden rounded-[18px] transition ${tono} ${
            resaltada ? 'ring-2 ring-sol-400 ring-offset-2 ring-offset-gray-100' : ''
          }`}
        >
          {foto && !fotoRota ? (
            <img
              src={foto}
              alt={titulo ? `Foto de ${titulo}` : `Foto de la propiedad en ${ubicacion}`}
              loading="lazy"
              onError={() => setFotoRota(true)}
              className={`h-full w-full object-cover transition duration-500 group-hover:scale-[1.04] ${alquilada ? 'grayscale-[60%]' : ''}`}
            />
          ) : (
            <SinFoto />
          )}
          {cartel && (
            <span className="absolute left-3 top-3 rounded-lg bg-pino-900/85 px-2.5 py-1 text-sm font-bold text-white">
              {cartel}
            </span>
          )}
        </div>

        <p className="mt-4 font-display text-2xl font-bold leading-tight tracking-[-0.03em] text-gray-900 tabular-nums">
          {formatearPrecio(precio, moneda)}{' '}
          {expensas > 0 && (
            <span className="font-sans text-[15px] font-normal tracking-normal text-gray-600">
              + {formatearPrecio(expensas, moneda)} de expensas
            </span>
          )}
          {expensas === 0 && <span className="font-sans text-[15px] font-normal tracking-normal text-gray-600">sin expensas</span>}
        </p>

        {/* Bajó de precio en los últimos 7 días (#153) */}
        {baja && (
          <p className="mt-1.5 w-fit rounded-md bg-rio-100 px-2 py-0.5 text-sm font-bold text-rio-800 tabular-nums">{baja}</p>
        )}

        <div className="mt-1.5 line-clamp-2 text-base text-gray-900">
          {titulo && (
            <>
              <h2 className="inline font-sans text-base font-normal tracking-normal">{titulo}</h2>,{' '}
            </>
          )}
          <span>{ubicacion}</span>
        </div>

        {detalle && <p className="mt-0.5 text-[15px] text-gray-600">{detalle}</p>}

        {destacados.length > 0 && (
          <ul aria-label="Para estudiantes" className="mt-2.5 flex flex-wrap gap-1.5">
            {destacados.map((texto) => (
              <li key={texto} className="rounded-full bg-rio-100 px-2.5 py-0.5 text-sm font-bold text-rio-800">
                {texto}
              </li>
            ))}
          </ul>
        )}

        {/* Desde cuándo se puede entrar (#154); las alquiladas y las que no tienen plazas ya tienen su cartel */}
        {!cartel && (
          <p className={`mt-0.5 text-[15px] ${disponibleYa(disponibleDesde) ? 'text-gray-600' : 'font-bold text-gray-900'}`}>
            {formatearDisponibilidad(disponibleDesde)}
          </p>
        )}

        <Publicador contacto={propiedad.contacto} inmobiliariaNombre={propiedad.inmobiliariaNombre} tono={tono} />
      </Link>
      <BotonCompartir
        propiedad={propiedad}
        variante="icono"
        className={`absolute top-2.5 ${conFavorito ? 'right-[3.75rem]' : 'right-2.5'}`}
      />
      {conFavorito && <BotonFavorito tipo="propiedad" id={id} className="absolute right-2.5 top-2.5" />}
      {/* Misma caja que la foto, para ubicar el botón en su esquina de abajo (las alquiladas no se comparan) */}
      {conComparar && !alquilada && (
        <div className="pointer-events-none absolute inset-x-0 top-0 aspect-[5/4]">
          <BotonComparar id={id} variante="tarjeta" className="pointer-events-auto absolute bottom-2.5 left-2.5" />
        </div>
      )}
    </div>
  )
}
