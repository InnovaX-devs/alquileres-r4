import { useCallback, useEffect, useMemo, useState } from 'react'
import { CompararContext } from './compararContextValue'
import { MAXIMO_COMPARAR, guardarSeleccion, leerSeleccion, normalizarId } from '../utils/comparar'

/**
 * Propiedades elegidas para comparar (#152). No hace falta sesión.
 *
 * Se guardan en sessionStorage: sobreviven a un F5 y a navegar, y se olvidan al cerrar la pestaña.
 * Solo se guardan los ids; los datos se piden al abrir /comparar, así no quedan precios viejos.
 */
export function CompararProvider({ children }) {
  const [ids, setIds] = useState(leerSeleccion)

  useEffect(() => {
    guardarSeleccion(ids)
  }, [ids])

  const estaSeleccionada = useCallback((id) => ids.includes(normalizarId(id)), [ids])

  const quitar = useCallback((id) => {
    const numero = normalizarId(id)
    setIds((previo) => previo.filter((x) => x !== numero))
  }, [])

  /** Agrega o saca. Devuelve 'agregada' | 'quitada' | 'lleno' (ya hay MAXIMO_COMPARAR). */
  const alternar = useCallback(
    (id) => {
      const numero = normalizarId(id)
      if (!numero) return 'quitada'
      if (ids.includes(numero)) {
        setIds((previo) => previo.filter((x) => x !== numero))
        return 'quitada'
      }
      if (ids.length >= MAXIMO_COMPARAR) return 'lleno'
      setIds((previo) => (previo.includes(numero) ? previo : [...previo, numero].slice(0, MAXIMO_COMPARAR)))
      return 'agregada'
    },
    [ids],
  )

  const vaciar = useCallback(() => setIds([]), [])

  const valor = useMemo(
    () => ({
      ids,
      cantidad: ids.length,
      lleno: ids.length >= MAXIMO_COMPARAR,
      estaSeleccionada,
      alternar,
      quitar,
      vaciar,
    }),
    [ids, estaSeleccionada, alternar, quitar, vaciar],
  )

  return <CompararContext.Provider value={valor}>{children}</CompararContext.Provider>
}
