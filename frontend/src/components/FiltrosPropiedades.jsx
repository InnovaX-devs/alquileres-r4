import { useState } from 'react'
import Desplegable from './Desplegable'
import { CLASE_CAMPO, CLASE_ETIQUETA, MONEDAS } from './estilosFiltros'
import { FILTROS_VACIOS, hayFiltrosActivos, validarFiltros } from '../utils/filtros'
import { hoyISO } from '../utils/disponibilidad'

const HABITACIONES = [
  { valor: '', label: 'Todas' },
  { valor: '1', label: '+1' },
  { valor: '2', label: '+2' },
  { valor: '3', label: '+3' },
  { valor: '4', label: '+4' },
]

/**
 * Buscador del inicio (#73, rediseño): calle, precio, moneda y ambientes (habitaciones). Se aplica
 * al tocar "Buscar" (no en cada tecla) y se puede limpiar. Va superpuesto al pie del hero.
 *
 * @param {object}   props.valores   filtros aplicados (los de la URL)
 * @param {Function} props.onAplicar recibe el objeto de filtros nuevo
 */
export default function FiltrosPropiedades({ valores, onAplicar }) {
  const [borrador, setBorrador] = useState(valores)
  const [error, setError] = useState(null)
  // Si los filtros aplicados cambian desde afuera (botón atrás, link), el formulario los refleja
  const [aplicadosPrevios, setAplicadosPrevios] = useState(valores)
  if (aplicadosPrevios !== valores) {
    setAplicadosPrevios(valores)
    setBorrador(valores)
    setError(null)
  }

  const asignar = (clave, valor) => {
    setBorrador((anterior) => ({ ...anterior, [clave]: valor }))
    setError(null)
  }
  const cambiar = (clave) => (event) => asignar(clave, event.target.value)

  const enviar = (event) => {
    event.preventDefault()
    const encontrado = validarFiltros(borrador)
    if (encontrado) {
      setError(encontrado)
      return
    }
    onAplicar({ ...borrador, calle: borrador.calle.trim() })
  }

  const limpiar = () => {
    setBorrador(FILTROS_VACIOS)
    setError(null)
    onAplicar(FILTROS_VACIOS)
  }

  const hayFiltros = hayFiltrosActivos(borrador) || hayFiltrosActivos(valores)
  const precioSinMoneda = (borrador.precioMin !== '' || borrador.precioMax !== '') && borrador.moneda === ''

  return (
    <form
      onSubmit={enviar}
      noValidate
      role="search"
      aria-label="Buscar propiedades"
      className="relative mx-3 -mt-16 flex flex-wrap items-end gap-x-6 gap-y-5 rounded-[22px] bg-white p-5 shadow-[0_24px_48px_-32px_rgba(26,58,62,0.35)] sm:mx-7"
    >
      <div className="flex flex-[2_1_220px] flex-col gap-1.5">
        <label htmlFor="filtro-calle" className={CLASE_ETIQUETA}>
          Calle
        </label>
        <input
          id="filtro-calle"
          type="search"
          placeholder="Sobremonte, Constitución…"
          value={borrador.calle}
          onChange={cambiar('calle')}
          className={CLASE_CAMPO}
        />
      </div>

      <div className="flex flex-[1.3_1_200px] flex-col gap-1.5">
        <p id="filtro-precio" className={CLASE_ETIQUETA}>
          Precio
        </p>
        <div role="group" aria-labelledby="filtro-precio" className="flex gap-3.5">
          <input
            id="filtro-precio-min"
            aria-label="Precio desde"
            type="number"
            inputMode="numeric"
            min="0"
            placeholder="Desde"
            value={borrador.precioMin}
            onChange={cambiar('precioMin')}
            className={CLASE_CAMPO}
          />
          <input
            id="filtro-precio-max"
            aria-label="Precio hasta"
            type="number"
            inputMode="numeric"
            min="0"
            placeholder="Hasta"
            value={borrador.precioMax}
            onChange={cambiar('precioMax')}
            className={CLASE_CAMPO}
          />
        </div>
      </div>

      <Desplegable
        id="filtro-moneda"
        etiqueta="Moneda"
        opciones={MONEDAS}
        valor={borrador.moneda}
        onElegir={(valor) => asignar('moneda', valor)}
      />
      <Desplegable
        id="filtro-habitaciones"
        etiqueta="Ambientes"
        opciones={HABITACIONES}
        valor={borrador.habitacionesMin}
        onElegir={(valor) => asignar('habitacionesMin', valor)}
      />

      {/* "Disponible ahora" (#154): se pide con la fecha de hoy, que el backend toma como "hasta hoy" */}
      <label htmlFor="filtro-disponible-ahora" className="flex h-[46px] cursor-pointer items-center gap-2.5 text-[17px] text-gray-900">
        <input
          id="filtro-disponible-ahora"
          type="checkbox"
          checked={borrador.disponibleAntesDe !== ''}
          onChange={(event) => asignar('disponibleAntesDe', event.target.checked ? hoyISO() : '')}
          className="h-5 w-5 cursor-pointer rounded accent-rio-600 focus:outline-none focus-visible:ring-3 focus-visible:ring-rio-600"
        />
        Disponible ahora
      </label>

      <div className="flex gap-2 max-sm:w-full">
        <button
          type="submit"
          className="inline-flex h-[50px] items-center justify-center gap-2 rounded-[14px] bg-sol-400 px-7 text-base font-bold text-pino-800 transition hover:bg-sol-500 focus:outline-none focus-visible:ring-3 focus-visible:ring-rio-600 focus-visible:ring-offset-2 active:scale-[0.98] max-sm:flex-1"
        >
          <svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.4" strokeLinecap="round" className="h-5 w-5">
            <circle cx="11" cy="11" r="7" />
            <path d="m20 20-3.5-3.5" />
          </svg>
          Buscar
        </button>
      </div>

      {/* Error, aviso y Limpiar van debajo de la tarjeta, fuera de la fila: así nada se mueve al escribir */}
      {(error || precioSinMoneda) && (
        <p
          role={error ? 'alert' : undefined}
          className={`absolute left-5 right-36 top-full mt-3 text-sm ${error ? 'font-bold text-red-700' : 'text-gray-600'}`}
        >
          {error || 'Elegí una moneda para no mezclar precios en pesos y en dólares.'}
        </p>
      )}
      {hayFiltros && (
        <button
          type="button"
          onClick={limpiar}
          className="absolute right-5 top-full mt-2.5 rounded px-1 text-sm font-bold text-gray-600 underline decoration-sol-400 decoration-2 underline-offset-4 hover:text-gray-900 focus:outline-none focus-visible:ring-3 focus-visible:ring-rio-600"
        >
          Limpiar filtros
        </button>
      )}
    </form>
  )
}
