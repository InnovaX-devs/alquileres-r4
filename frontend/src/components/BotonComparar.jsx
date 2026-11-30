import { useComparar } from '../hooks/useComparar'
import { useToast } from '../hooks/useToast'
import { MAXIMO_COMPARAR } from '../utils/comparar'
import { clasesBoton } from './ui'

function IconoComparar({ className }) {
  return (
    <svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" className={className}>
      <rect x="3.5" y="4.5" width="7" height="15" rx="1.5" />
      <rect x="13.5" y="4.5" width="7" height="15" rx="1.5" />
    </svg>
  )
}

function IconoTilde({ className }) {
  return (
    <svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.6" strokeLinecap="round" strokeLinejoin="round" className={className}>
      <path d="m5 12.5 4.5 4.5L19 7.5" />
    </svg>
  )
}

/**
 * Botón "Comparar" de una propiedad (#152). Suma o saca la propiedad de la comparación;
 * con MAXIMO_COMPARAR elegidas avisa que hay que sacar una.
 *
 * @param {number} props.id
 * @param {'tarjeta'|'boton'} [props.variante='boton']  tarjeta: pastilla sobre la foto del listado
 * @param {string} [props.className]
 */
export default function BotonComparar({ id, variante = 'boton', className = '' }) {
  const { estaSeleccionada, alternar } = useComparar()
  const toast = useToast()
  const marcada = estaSeleccionada(id)

  const alHacerClick = () => {
    if (alternar(id) === 'lleno') {
      toast.info(`Podés comparar hasta ${MAXIMO_COMPARAR} propiedades. Sacá una para sumar otra.`)
    }
  }

  // "Comparando" es corto para que entre en medio ancho del detalle, al lado de Compartir
  const texto = marcada ? (variante === 'tarjeta' ? 'En comparación' : 'Comparando') : 'Comparar'
  const etiqueta = marcada ? 'Sacar de la comparación' : 'Agregar a la comparación'
  const Icono = marcada ? IconoTilde : IconoComparar

  if (variante === 'tarjeta') {
    return (
      <button
        type="button"
        onClick={alHacerClick}
        aria-pressed={marcada}
        title={etiqueta}
        className={`inline-flex min-h-10 items-center gap-1.5 rounded-full px-3.5 text-sm font-bold transition hover:scale-105 focus:outline-none focus-visible:ring-3 focus-visible:ring-rio-600 active:scale-95 ${
          marcada ? 'bg-pino-800 text-white' : 'bg-white/90 text-gray-900'
        } ${className}`}
      >
        <Icono className="h-4 w-4" />
        {texto}
      </button>
    )
  }

  return (
    <button
      type="button"
      onClick={alHacerClick}
      aria-pressed={marcada}
      title={etiqueta}
      className={clasesBoton({ variante: marcada ? 'oscuro' : 'secundario', className: `whitespace-nowrap ${className}` })}
    >
      <Icono className="h-[18px] w-[18px]" />
      {texto}
    </button>
  )
}
