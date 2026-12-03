import { useEffect, useRef, useState } from 'react'
import { Link } from 'react-router-dom'
import { useComparar } from '../hooks/useComparar'
import { useToast } from '../hooks/useToast'
import { obtenerPropiedad } from '../services/propiedades'
import { Vacio } from '../components/EstadoCarga'
import { Aviso, Button } from '../components/ui'
import { formatearHabitaciones, formatearImpuestos, formatearPrecio, formatearUbicacion } from '../utils/propiedad'
import {
  MAXIMO_COMPARAR,
  costoTotal,
  formatearAumentos,
  formatearGarantias,
  formatearTipoAlojamiento,
  idMasBarata,
  mezclaMonedas,
} from '../utils/comparar'
import { esVenta, textoNoDisponible } from '../utils/operacion'

function SinDato() {
  return <span className="text-gray-500">Sin dato</span>
}

function Expensas({ propiedad: { expensas, moneda } }) {
  if (expensas === null || expensas === undefined) return <SinDato />
  if (Number(expensas) === 0) return 'Sin expensas'
  return <span className="tabular-nums">{formatearPrecio(expensas, moneda)}</span>
}

function CostoTotal({ propiedad, masBarata }) {
  const costo = costoTotal(propiedad)
  if (!costo) return <SinDato />
  const impuestos = propiedad.incluyeImpuestos === false ? formatearImpuestos(false) : null
  return (
    <>
      <span className="font-display text-xl font-bold tracking-[-0.02em] text-gray-900 tabular-nums">
        {formatearPrecio(costo.monto, propiedad.moneda)}
      </span>
      {masBarata && (
        <span className="mt-1 block w-fit rounded-md bg-rio-100 px-2 py-0.5 text-xs font-bold text-rio-800">
          La más barata
        </span>
      )}
      {costo.sinExpensasInformadas && <span className="mt-0.5 block text-sm text-gray-600">Sin contar expensas</span>}
      {impuestos && <span className="mt-0.5 block text-sm text-gray-600">{impuestos}</span>}
    </>
  )
}

function Garantias({ propiedad }) {
  const garantias = formatearGarantias(propiedad.garantiasAceptadas)
  if (!garantias) return <SinDato />
  return (
    <ul className="space-y-0.5">
      {garantias.map((g) => (
        <li key={g}>{g}</li>
      ))}
    </ul>
  )
}

function Ubicacion({ propiedad }) {
  const ubicacion = formatearUbicacion(propiedad)
  if (!propiedad.calle?.trim()) return <SinDato />
  return ubicacion
}

const conDato = (valor) => valor ?? <SinDato />

// Filas de la tabla, en el orden del issue
const FILAS = [
  {
    etiqueta: 'Precio',
    valor: (p) => (
      <span className="tabular-nums">
        {formatearPrecio(p.precio, p.moneda)}{' '}
        <span className="text-sm font-normal text-gray-600">{esVenta(p) ? 'venta' : 'por mes'}</span>
      </span>
    ),
  },
  { etiqueta: 'Expensas', valor: (p) => <Expensas propiedad={p} /> },
  { etiqueta: 'Costo total por mes', valor: (p, { masBarataId }) => <CostoTotal propiedad={p} masBarata={p.id === masBarataId} /> },
  { etiqueta: 'Habitaciones', valor: (p) => conDato(formatearHabitaciones(p.habitaciones)) },
  { etiqueta: 'Superficie', valor: (p) => (p.metrosCuadrados ? `${p.metrosCuadrados} m²` : <SinDato />) },
  { etiqueta: 'Tipo de alojamiento', valor: (p) => conDato(formatearTipoAlojamiento(p.tipoAlojamiento)) },
  { etiqueta: 'Garantías', valor: (p) => <Garantias propiedad={p} /> },
  { etiqueta: 'Aumentos', valor: (p) => conDato(formatearAumentos(p.plazoActualizacionMeses)) },
  { etiqueta: 'Ubicación', valor: (p) => <Ubicacion propiedad={p} /> },
]

// Columna de etiquetas: queda fija a la izquierda al deslizar en el celular
const CLASE_ETIQUETA =
  'sticky left-0 z-10 w-28 bg-gray-100 py-3.5 pr-3 text-left align-top text-sm font-bold text-gray-600 sm:w-44 sm:text-[15px]'
// En el celular cada propiedad ocupa casi todo el ancho libre (se asoma la siguiente, para invitar a deslizar)
const CLASE_COLUMNA = 'min-w-[calc(100vw-10.5rem)] snap-start px-3 sm:min-w-56'
const CLASE_CELDA = `${CLASE_COLUMNA} border-t border-gray-200 py-3.5 align-top text-[15px] text-gray-900`

function BotonQuitar({ nombre, onQuitar }) {
  return (
    <button
      type="button"
      onClick={onQuitar}
      aria-label={`Sacar ${nombre} de la comparación`}
      className="inline-flex min-h-10 items-center gap-1 rounded-lg px-2 text-sm font-bold text-red-700 hover:bg-red-50 focus:outline-none focus-visible:ring-3 focus-visible:ring-rio-600"
    >
      <svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" className="h-4 w-4">
        <path d="M6 6l12 12M18 6 6 18" />
      </svg>
      Sacar
    </button>
  )
}

function Foto({ propiedad }) {
  const [rota, setRota] = useState(false)
  const foto = propiedad.imagenes?.[0]
  return (
    <div className="aspect-[4/3] overflow-hidden rounded-xl bg-rio-100">
      {foto && !rota && (
        <img
          src={foto}
          alt=""
          onError={() => setRota(true)}
          className={`h-full w-full object-cover ${propiedad.estado === 'ALQUILADA' ? 'grayscale-[60%]' : ''}`}
        />
      )}
    </div>
  )
}

/** Encabezado de una columna: foto, título con link al detalle y botón para sacarla. */
function Encabezado({ entrada, onQuitar, onReintentar }) {
  if (!entrada || entrada.estado === 'cargando') {
    return (
      <div role="status" aria-label="Cargando propiedad" className="animate-pulse">
        <div className="aspect-[4/3] rounded-xl bg-gray-200" />
        <div className="mt-3 h-5 w-3/4 rounded bg-gray-200" />
      </div>
    )
  }
  if (entrada.estado === 'error') {
    return (
      <div className="flex aspect-[4/3] flex-col items-center justify-center gap-2 rounded-xl border-2 border-dashed border-gray-300 p-3 text-center">
        <p className="text-sm text-red-700">No se pudo cargar</p>
        <Button tamanio="sm" variante="secundario" onClick={onReintentar}>
          Reintentar
        </Button>
        <BotonQuitar nombre="esta propiedad" onQuitar={onQuitar} />
      </div>
    )
  }

  const { propiedad } = entrada
  const nombre = propiedad.titulo?.trim() || formatearUbicacion(propiedad)
  return (
    <>
      <Link
        to={`/propiedades/${propiedad.id}`}
        className="group block rounded-xl focus:outline-none focus-visible:ring-3 focus-visible:ring-rio-600 focus-visible:ring-offset-2"
      >
        <Foto propiedad={propiedad} />
        <span className="mt-2.5 line-clamp-2 text-left text-base font-bold text-gray-900 group-hover:underline">{nombre}</span>
      </Link>
      {propiedad.estado === 'ALQUILADA' && (
        <span className="mt-1.5 inline-block rounded-md bg-pino-900/85 px-2 py-0.5 text-xs font-bold text-white">
          {textoNoDisponible(propiedad)}
        </span>
      )}
      <div className="mt-1 -ml-2">
        <BotonQuitar nombre={nombre} onQuitar={onQuitar} />
      </div>
    </>
  )
}

/**
 * Pide al back los datos de las propiedades elegidas (GET /propiedades/{id}, una por una) y los
 * guarda por id: al sacar una no se vuelven a pedir las demás. Las que ya no existen se sacan solas.
 * → { [id]: { estado: 'cargando' | 'ok' | 'error', propiedad? } }
 */
function useDatosPropiedades(ids, onNoEncontrada) {
  const [datos, setDatos] = useState({})
  const pedidas = useRef(new Set())
  const avisar = useRef(onNoEncontrada)
  useEffect(() => {
    avisar.current = onNoEncontrada
  })

  useEffect(() => {
    for (const id of ids) {
      if (datos[id] || pedidas.current.has(id)) continue
      pedidas.current.add(id)
      obtenerPropiedad(id)
        .then((propiedad) => setDatos((previo) => ({ ...previo, [id]: { estado: 'ok', propiedad } })))
        .catch((e) => {
          if (e.status === 404 || e.status === 400) avisar.current(id)
          else setDatos((previo) => ({ ...previo, [id]: { estado: 'error' } }))
        })
        .finally(() => pedidas.current.delete(id))
    }
  }, [ids, datos])

  const reintentar = (id) =>
    setDatos((previo) => {
      const { [id]: _descartado, ...resto } = previo
      return resto
    })

  return { datos, reintentar }
}

// Comparar propiedades lado a lado (#152)
export default function Comparar() {
  const { ids, quitar, vaciar } = useComparar()
  const toast = useToast()
  const { datos, reintentar } = useDatosPropiedades(ids, (id) => {
    quitar(id)
    toast.info('Una de las propiedades ya no está publicada y se sacó de la comparación.')
  })

  const cargadas = ids.map((id) => datos[id]).filter((e) => e?.estado === 'ok').map((e) => e.propiedad)
  const masBarataId = idMasBarata(cargadas)
  const monedasMezcladas = mezclaMonedas(cargadas)

  if (ids.length === 0) {
    return (
      <>
        <h1 className="text-[2.25rem] leading-tight font-extrabold tracking-[-0.03em] text-gray-900">Comparar propiedades</h1>
        <div className="mt-6">
          <Vacio
            titulo="No elegiste propiedades para comparar"
            texto={`Tocá "Comparar" en hasta ${MAXIMO_COMPARAR} propiedades para verlas lado a lado.`}
            accion="Ver propiedades"
            to="/"
          />
        </div>
      </>
    )
  }

  return (
    <>
      <div className="flex flex-wrap items-end justify-between gap-3">
        <div>
          <h1 className="text-[2.25rem] leading-tight font-extrabold tracking-[-0.03em] text-gray-900">Comparar propiedades</h1>
          <p className="mt-1 text-gray-600">
            {ids.length} de {MAXIMO_COMPARAR} elegidas
          </p>
        </div>
        <div className="flex gap-2">
          {ids.length < MAXIMO_COMPARAR && (
            <Button to="/" variante="secundario" tamanio="sm">
              Sumar otra
            </Button>
          )}
          <Button variante="fantasma" tamanio="sm" onClick={vaciar}>
            Vaciar comparación
          </Button>
        </div>
      </div>

      {ids.length === 1 && (
        <Aviso className="mt-4">
          Elegí al menos una propiedad más para compararlas.{' '}
          <Link to="/" className="font-bold text-rio-700 underline hover:text-pino-800">
            Ver propiedades
          </Link>
        </Aviso>
      )}
      {monedasMezcladas && (
        <Aviso tipo="advertencia" className="mt-4">
          Hay precios en pesos y en dólares: fijate la moneda al comparar el costo total.
        </Aviso>
      )}

      {ids.length > 1 && (
        <p className="mt-5 flex items-center gap-1.5 text-sm text-gray-600 sm:hidden" aria-hidden="true">
          Deslizá para ver las demás
          <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.2" strokeLinecap="round" strokeLinejoin="round" className="h-4 w-4">
            <path d="M5 12h14m-5-5 5 5-5 5" />
          </svg>
        </p>
      )}

      {/* scroll-pl: al deslizar, cada columna se acomoda justo después de la de etiquetas */}
      <div className="-mx-4 mt-3 snap-x snap-mandatory scroll-pl-[7rem] overflow-x-auto px-4 pb-2 sm:mt-6 sm:scroll-pl-[11rem]">
        <table className="w-full border-separate border-spacing-0 sm:table-fixed">
          <caption className="sr-only">Comparación de propiedades</caption>
          <thead>
            <tr>
              <td className={`${CLASE_ETIQUETA} align-bottom`} />
              {ids.map((id) => (
                <th key={id} scope="col" className={`${CLASE_COLUMNA} pb-3 text-left align-top font-normal`}>
                  <Encabezado entrada={datos[id]} onQuitar={() => quitar(id)} onReintentar={() => reintentar(id)} />
                </th>
              ))}
            </tr>
          </thead>
          <tbody>
            {FILAS.map((fila) => (
              <tr key={fila.etiqueta}>
                <th scope="row" className={`${CLASE_ETIQUETA} border-t border-gray-200`}>
                  {fila.etiqueta}
                </th>
                {ids.map((id) => {
                  const entrada = datos[id]
                  return (
                    <td key={id} className={CLASE_CELDA}>
                      {entrada?.estado === 'ok' ? (
                        fila.valor(entrada.propiedad, { masBarataId })
                      ) : entrada?.estado === 'error' ? (
                        <span className="text-gray-500">—</span>
                      ) : (
                        <span className="block h-4 w-2/3 animate-pulse rounded bg-gray-200" />
                      )}
                    </td>
                  )
                })}
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </>
  )
}
