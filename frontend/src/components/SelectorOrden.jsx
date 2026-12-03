import Desplegable from './Desplegable'
import { ORDENES } from '../utils/orden'

/** "Ordenar por: Más recientes / Menor precio / Mayor precio". */
export default function SelectorOrden({ valor, onCambiar, id = 'orden-listado' }) {
  return (
    <div className="w-[200px] max-sm:w-full">
      <Desplegable id={id} etiqueta="Ordenar por" opciones={ORDENES} valor={valor} onElegir={onCambiar} />
    </div>
  )
}
