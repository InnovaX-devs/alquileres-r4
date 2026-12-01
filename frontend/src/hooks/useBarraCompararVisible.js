import { useLocation } from 'react-router-dom'
import { useComparar } from './useComparar'

/** true si la barra de comparar (#152) se muestra: hay algo elegido y no estamos en /comparar. */
export function useBarraCompararVisible() {
  const { cantidad } = useComparar()
  const { pathname } = useLocation()
  return cantidad > 0 && pathname !== '/comparar'
}
