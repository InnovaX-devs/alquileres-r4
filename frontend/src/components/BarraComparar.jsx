import { useEffect } from 'react'
import { useComparar } from '../hooks/useComparar'
import { useBarraCompararVisible } from '../hooks/useBarraCompararVisible'
import { MAXIMO_COMPARAR } from '../utils/comparar'
import { Button } from './ui'

// Alto que ocupa la barra: Layout lo deja libre abajo y los toasts aparecen por encima
const ESPACIO = '6rem'

/**
 * Barra fija abajo con cuántas propiedades hay para comparar y el botón "Ver comparación" (#152).
 */
export default function BarraComparar() {
  const { cantidad, vaciar } = useComparar()
  const visible = useBarraCompararVisible()

  // Los toasts (ToastProvider) leen esta variable para no taparla
  useEffect(() => {
    if (!visible) return
    document.documentElement.style.setProperty('--espacio-barra-inferior', ESPACIO)
    return () => document.documentElement.style.removeProperty('--espacio-barra-inferior')
  }, [visible])

  if (!visible) return null

  const faltan = cantidad < 2

  return (
    <div className="fixed inset-x-0 bottom-0 z-40 px-3 pb-[max(0.75rem,env(safe-area-inset-bottom))]">
      <section
        aria-label="Propiedades para comparar"
        className="animate-aparecer mx-auto flex max-w-3xl items-center gap-3 rounded-2xl bg-pino-800 py-2.5 pl-4 pr-2.5 text-white shadow-xl shadow-pino-900/25"
      >
        <div className="min-w-0 flex-1">
          <p className="flex items-center gap-2 font-bold" aria-live="polite">
            <span className="flex gap-1" aria-hidden="true">
              {Array.from({ length: MAXIMO_COMPARAR }, (_, i) => (
                <span key={i} className={`h-2.5 w-2.5 rounded-full ${i < cantidad ? 'bg-sol-400' : 'bg-white/25'}`} />
              ))}
            </span>
            <span className="whitespace-nowrap">
              {cantidad} de {MAXIMO_COMPARAR}
              <span className="hidden sm:inline"> para comparar</span>
            </span>
          </p>
          <p className="hidden truncate text-sm text-white/75 sm:block">
            {faltan ? 'Elegí otra para verlas lado a lado' : 'Listas para ver lado a lado'}
          </p>
        </div>
        <button
          type="button"
          onClick={vaciar}
          className="min-h-11 shrink-0 rounded-xl px-2.5 text-sm font-bold text-white/85 hover:bg-white/10 hover:text-white focus:outline-none focus-visible:ring-3 focus-visible:ring-sol-400"
        >
          Vaciar
        </button>
        <Button to="/comparar" className="shrink-0 px-4 focus-visible:ring-offset-pino-800">
          Ver comparación
        </Button>
      </section>
    </div>
  )
}
