import { useState } from 'react'
import Desplegable from './Desplegable'
import { CLASE_CAMPO, CLASE_ETIQUETA, MONEDAS } from './estilosFiltros'
import { GARANTIAS, TIPOS_ALOJAMIENTO } from '../utils/alojamiento'
import { validarFiltros } from '../utils/filtros'
import {
  FILTROS_ESTUDIANTES_VACIOS,
  TEXTO_POR_DEFECTO,
  aLista,
  alternarEnLista,
  hayFiltrosEstudiantes,
} from '../utils/estudiantes'

/** Chips para elegir varias opciones (tipo de alojamiento, garantía). Cada uno usa aria-pressed. */
function Chips({ id, etiqueta, opciones, elegidas, onAlternar, ayuda }) {
  return (
    <div className="flex w-full flex-col gap-2">
      <p id={`${id}-etiqueta`} className={CLASE_ETIQUETA}>
        {etiqueta} <span className="text-gray-400">· podés elegir varias</span>
      </p>
      <div role="group" aria-labelledby={`${id}-etiqueta`} aria-describedby={ayuda ? `${id}-ayuda` : undefined} className="flex flex-wrap gap-2">
        {opciones.map((opcion) => {
          const activo = elegidas.includes(opcion.valor)
          return (
            <button
              key={opcion.valor}
              type="button"
              aria-pressed={activo}
              onClick={() => onAlternar(opcion.valor)}
              className={`inline-flex min-h-10 items-center gap-1.5 rounded-full border-[1.5px] px-4 text-[15px] transition-colors focus:outline-none focus-visible:ring-3 focus-visible:ring-rio-600 ${
                activo
                  ? 'border-pino-800 bg-pino-800 font-bold text-white'
                  : 'border-gray-300 bg-white text-gray-800 hover:border-gray-400'
              }`}
            >
              {activo && (
                <svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.6" strokeLinecap="round" strokeLinejoin="round" className="h-4 w-4">
                  <path d="m5 12.5 4.5 4.5L19 7.5" />
                </svg>
              )}
              {opcion.label}
            </button>
          )
        })}
      </div>
      {ayuda && (
        <p id={`${id}-ayuda`} className="text-sm text-gray-500">
          {ayuda}
        </p>
      )}
    </div>
  )
}

function Casilla({ id, etiqueta, marcada, onCambiar }) {
  return (
    <label htmlFor={id} className="flex h-[46px] cursor-pointer items-center gap-2.5 text-[17px] text-gray-900">
      <input
        id={id}
        type="checkbox"
        checked={marcada}
        onChange={(event) => onCambiar(event.target.checked)}
        className="h-5 w-5 cursor-pointer rounded accent-rio-600 focus:outline-none focus-visible:ring-3 focus-visible:ring-rio-600"
      />
      {etiqueta}
    </label>
  )
}

/**
 * Buscador de la sección Estudiantes (#150): tipo de alojamiento, garantía aceptada, amoblado,
 * servicios incluidos y precio. Igual que el del inicio, se aplica al tocar "Buscar" y va superpuesto
 * al pie del hero.
 *
 * @param {object}   props.valores   filtros aplicados (los de la URL)
 * @param {Function} props.onAplicar recibe el objeto de filtros nuevo
 */
export default function FiltrosEstudiantes({ valores, onAplicar }) {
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

  const enviar = (event) => {
    event.preventDefault()
    const encontrado = validarFiltros(borrador)
    if (encontrado) {
      setError(encontrado)
      return
    }
    onAplicar(borrador)
  }

  const limpiar = () => {
    setBorrador(FILTROS_ESTUDIANTES_VACIOS)
    setError(null)
    onAplicar(FILTROS_ESTUDIANTES_VACIOS)
  }

  const tipos = aLista(borrador.tipoAlojamiento)
  const hayFiltros = hayFiltrosEstudiantes(borrador) || hayFiltrosEstudiantes(valores)
  const precioSinMoneda = (borrador.precioMin !== '' || borrador.precioMax !== '') && borrador.moneda === ''

  return (
    <form
      onSubmit={enviar}
      noValidate
      role="search"
      aria-label="Buscar alojamiento para estudiantes"
      className="relative mx-3 -mt-16 flex flex-wrap items-end gap-x-6 gap-y-5 rounded-[22px] bg-white p-5 shadow-[0_24px_48px_-32px_rgba(26,58,62,0.35)] sm:mx-7"
    >
      <Chips
        id="estudiantes-tipo"
        etiqueta="Tipo de alojamiento"
        opciones={TIPOS_ALOJAMIENTO}
        elegidas={tipos}
        onAlternar={(valor) => asignar('tipoAlojamiento', alternarEnLista(borrador.tipoAlojamiento, valor))}
        ayuda={tipos.length === 0 ? TEXTO_POR_DEFECTO : null}
      />
      <Chips
        id="estudiantes-garantia"
        etiqueta="Garantía que tenés"
        opciones={GARANTIAS}
        elegidas={aLista(borrador.garantia)}
        onAlternar={(valor) => asignar('garantia', alternarEnLista(borrador.garantia, valor))}
      />

      <div className="flex flex-[1.3_1_220px] flex-col gap-1.5">
        <p id="estudiantes-precio" className={CLASE_ETIQUETA}>
          Precio
        </p>
        <div role="group" aria-labelledby="estudiantes-precio" className="flex gap-3.5">
          <input
            id="estudiantes-precio-min"
            aria-label="Precio desde"
            type="number"
            inputMode="numeric"
            min="0"
            placeholder="Desde"
            value={borrador.precioMin}
            onChange={(event) => asignar('precioMin', event.target.value)}
            className={CLASE_CAMPO}
          />
          <input
            id="estudiantes-precio-max"
            aria-label="Precio hasta"
            type="number"
            inputMode="numeric"
            min="0"
            placeholder="Hasta"
            value={borrador.precioMax}
            onChange={(event) => asignar('precioMax', event.target.value)}
            className={CLASE_CAMPO}
          />
        </div>
      </div>

      <Desplegable
        id="estudiantes-moneda"
        etiqueta="Moneda"
        opciones={MONEDAS}
        valor={borrador.moneda}
        onElegir={(valor) => asignar('moneda', valor)}
      />

      <Casilla
        id="estudiantes-amoblado"
        etiqueta="Amoblado"
        marcada={borrador.amoblado === 'true'}
        onCambiar={(marcada) => asignar('amoblado', marcada ? 'true' : '')}
      />
      <Casilla
        id="estudiantes-servicios"
        etiqueta="Servicios incluidos"
        marcada={borrador.serviciosIncluidos === 'true'}
        onCambiar={(marcada) => asignar('serviciosIncluidos', marcada ? 'true' : '')}
      />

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
