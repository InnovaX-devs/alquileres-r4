/**
 * Grupo de botones para elegir entre pocas opciones a la vista, en vez de un <select> (#148).
 * Cada botón usa aria-pressed. Con `multiple` se eligen varias; sin `multiple`, una sola, y tocar
 * la elegida la deselecciona (los campos donde se usa son opcionales).
 *
 * El contenedor lleva el `id` del campo y se puede enfocar (tabIndex -1): así enfocarPrimerError
 * lo encuentra igual que a los inputs.
 *
 * @param {string}   props.id
 * @param {node}     props.label
 * @param {boolean}  [props.opcional]
 * @param {{ valor: string, label: string }[]} props.opciones
 * @param {string | string[]} props.valor   string (una) o array (multiple)
 * @param {Function} props.onCambiar        recibe el valor tocado
 * @param {boolean}  [props.multiple]
 * @param {string}   [props.error]
 * @param {node}     [props.ayuda]
 */
export default function BotonesOpcion({ id, label, opcional, opciones, valor, onCambiar, multiple = false, error, ayuda }) {
  const elegido = (opcion) => (multiple ? (valor ?? []).includes(opcion) : valor === opcion)
  const descripcion = [error && `${id}-error`, ayuda && `${id}-ayuda`].filter(Boolean).join(' ') || undefined

  return (
    <div>
      <p id={`${id}-label`} className="block text-sm font-bold text-gray-700">
        {label} {opcional && <span className="font-normal text-gray-400">(opcional)</span>}
        {multiple && <span className="font-normal text-gray-500"> · podés elegir varias</span>}
      </p>
      <div
        id={id}
        role="group"
        tabIndex={-1}
        aria-labelledby={`${id}-label`}
        aria-describedby={descripcion}
        className="mt-1.5 flex flex-wrap gap-2 rounded-xl focus:outline-none"
      >
        {opciones.map((opcion) => {
          const activo = elegido(opcion.valor)
          return (
            <button
              key={opcion.valor}
              type="button"
              aria-pressed={activo}
              onClick={() => onCambiar(opcion.valor)}
              className={
                'inline-flex min-h-11 items-center gap-1.5 rounded-xl border-2 px-4 py-2 text-[15px] font-bold transition ' +
                'focus:outline-none focus-visible:ring-3 focus-visible:ring-rio-600 focus-visible:ring-offset-2 ' +
                'disabled:cursor-not-allowed disabled:opacity-60 ' +
                (activo
                  ? 'border-rio-600 bg-rio-50 text-rio-800'
                  : `bg-white text-gray-800 hover:border-gray-300 ${error ? 'border-red-400' : 'border-gray-200'}`)
              }
            >
              {activo && (
                <svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.6" strokeLinecap="round" strokeLinejoin="round" className="h-4 w-4 shrink-0">
                  <path d="m5 12.5 4.5 4.5L19 7.5" />
                </svg>
              )}
              {opcion.label}
            </button>
          )
        })}
      </div>
      {(error || ayuda) && (
        <div className="mt-1 text-sm">
          {error && (
            <p id={`${id}-error`} className="text-red-600">
              {error}
            </p>
          )}
          {ayuda && (
            <p id={`${id}-ayuda`} className="text-xs text-gray-500">
              {ayuda}
            </p>
          )}
        </div>
      )}
    </div>
  )
}
