import { useEffect, useRef, useState } from 'react'
import { CLASE_ETIQUETA } from './estilosFiltros'

/**
 * Desplegable propio con etiqueta arriba (moneda, ambientes). También lo usa el buscador de Estudiantes (#150): el <select> nativo abre una lista del
 * sistema que no sigue el diseño. Patrón "select-only combobox" de ARIA: botón + lista de opciones.
 * Teclado: flechas, Inicio/Fin, Enter o Espacio para elegir, Escape o Tab para cerrar.
 */
export default function Desplegable({ id, etiqueta, opciones, valor, onElegir }) {
  const [abierto, setAbierto] = useState(false)
  const [activo, setActivo] = useState(0)
  const contenedor = useRef(null)
  const boton = useRef(null)
  const lista = useRef(null)

  const indiceElegido = Math.max(0, opciones.findIndex((opcion) => opcion.valor === valor))
  const elegida = opciones[indiceElegido]

  const abrir = () => {
    setActivo(indiceElegido)
    setAbierto(true)
  }
  const cerrar = (devolverFoco = true) => {
    setAbierto(false)
    if (devolverFoco) boton.current?.focus()
  }
  const elegir = (indice) => {
    onElegir(opciones[indice].valor)
    cerrar()
  }

  // Al abrir, el foco pasa a la lista (la opción activa se anuncia con aria-activedescendant)
  useEffect(() => {
    if (abierto) lista.current?.focus()
  }, [abierto])

  // Se cierra al tocar afuera
  useEffect(() => {
    if (!abierto) return
    const alTocar = (event) => {
      if (!contenedor.current?.contains(event.target)) setAbierto(false)
    }
    document.addEventListener('pointerdown', alTocar)
    return () => document.removeEventListener('pointerdown', alTocar)
  }, [abierto])

  const teclaEnBoton = (event) => {
    if (['ArrowDown', 'ArrowUp', 'Enter', ' '].includes(event.key)) {
      event.preventDefault()
      abrir()
    }
  }

  const teclaEnLista = (event) => {
    const ultimo = opciones.length - 1
    const acciones = {
      ArrowDown: () => setActivo((i) => Math.min(ultimo, i + 1)),
      ArrowUp: () => setActivo((i) => Math.max(0, i - 1)),
      Home: () => setActivo(0),
      End: () => setActivo(ultimo),
      Enter: () => elegir(activo),
      ' ': () => elegir(activo),
      Escape: () => cerrar(),
    }
    if (event.key === 'Tab') {
      cerrar(false)
      return
    }
    if (acciones[event.key]) {
      event.preventDefault()
      acciones[event.key]()
    }
  }

  const idEtiqueta = `${id}-etiqueta`
  const idLista = `${id}-lista`

  return (
    <div ref={contenedor} className="relative flex flex-[0_1_150px] flex-col gap-1.5 max-sm:flex-1">
      <span id={idEtiqueta} className={CLASE_ETIQUETA}>
        {etiqueta}
      </span>
      <button
        ref={boton}
        id={id}
        type="button"
        role="combobox"
        aria-haspopup="listbox"
        aria-expanded={abierto}
        aria-controls={idLista}
        aria-labelledby={`${idEtiqueta} ${id}`}
        onClick={() => (abierto ? cerrar() : abrir())}
        onKeyDown={teclaEnBoton}
        className={`flex h-[46px] w-full items-center justify-between gap-2 border-0 border-b-[1.5px] bg-transparent px-0.5 text-left text-[17px] text-gray-900 transition-colors focus:outline-none ${
          abierto ? 'border-rio-600' : 'border-gray-300 hover:border-gray-400 focus-visible:border-rio-600'
        }`}
      >
        <span className="truncate">{elegida.label}</span>
        <svg
          aria-hidden="true"
          viewBox="0 0 24 24"
          fill="none"
          stroke="currentColor"
          strokeWidth="2"
          strokeLinecap="round"
          strokeLinejoin="round"
          className={`h-[18px] w-[18px] shrink-0 text-gray-600 transition-transform duration-200 ${abierto ? 'rotate-180' : ''}`}
        >
          <path d="m6 9 6 6 6-6" />
        </svg>
      </button>

      {abierto && (
        <ul
          ref={lista}
          id={idLista}
          role="listbox"
          tabIndex={-1}
          aria-labelledby={idEtiqueta}
          aria-activedescendant={`${id}-opcion-${activo}`}
          onKeyDown={teclaEnLista}
          className="absolute left-0 top-full z-30 mt-2 w-max min-w-full max-w-[16rem] animate-aparecer rounded-2xl border border-gray-300 bg-white p-1.5 shadow-[0_18px_40px_-16px_rgba(26,58,62,0.35)] focus:outline-none"
        >
          {opciones.map((opcion, indice) => {
            const seleccionada = indice === indiceElegido
            const resaltada = indice === activo
            return (
              <li
                key={opcion.valor || 'todas'}
                id={`${id}-opcion-${indice}`}
                role="option"
                aria-selected={seleccionada}
                onPointerEnter={() => setActivo(indice)}
                onClick={() => elegir(indice)}
                className={`flex cursor-pointer items-center justify-between gap-4 rounded-xl px-3 py-2.5 text-[15px] text-gray-900 transition-colors ${
                  seleccionada ? `font-bold ${resaltada ? 'bg-sol-200' : 'bg-sol-100'}` : resaltada ? 'bg-gray-100' : ''
                }`}
              >
                <span>{opcion.label}</span>
                <svg
                  aria-hidden="true"
                  viewBox="0 0 24 24"
                  fill="none"
                  stroke="currentColor"
                  strokeWidth="2.4"
                  strokeLinecap="round"
                  strokeLinejoin="round"
                  className={`h-4 w-4 shrink-0 text-pino-800 ${seleccionada ? '' : 'invisible'}`}
                >
                  <path d="m5 12 5 5 9-10" />
                </svg>
              </li>
            )
          })}
        </ul>
      )}
    </div>
  )
}
