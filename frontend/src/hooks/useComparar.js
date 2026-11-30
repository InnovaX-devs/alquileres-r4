import { useContext } from 'react'
import { CompararContext } from '../context/compararContextValue'

/**
 * const { ids, cantidad, lleno, estaSeleccionada, alternar, quitar, vaciar } = useComparar()
 * alternar(id) -> 'agregada' | 'quitada' | 'lleno'
 */
export function useComparar() {
  const contexto = useContext(CompararContext)
  if (!contexto) {
    throw new Error('useComparar debe usarse dentro de <CompararProvider>')
  }
  return contexto
}
