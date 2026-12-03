import { Link } from 'react-router-dom'
import { formatearMomento } from '../../utils/chat'

/** Lista de conversaciones, con la vista previa del último mensaje y los no leídos. */
export default function ListaConversaciones({ conversaciones, activaId }) {
  return (
    <ul className="divide-y divide-gray-100">
      {conversaciones.map((c) => {
        const activa = String(c.id) === String(activaId)
        return (
          <li key={c.id}>
            <Link
              to={`/mensajes/${c.id}`}
              aria-current={activa ? 'page' : undefined}
              className={`flex gap-3 px-4 py-3 transition-colors focus:outline-none focus-visible:ring-3 focus-visible:ring-inset focus-visible:ring-rio-600 ${
                activa ? 'bg-sol-100' : 'hover:bg-gray-50'
              }`}
            >
              {c.propiedadImagen ? (
                <img src={c.propiedadImagen} alt="" className="h-12 w-12 shrink-0 rounded-xl object-cover" />
              ) : (
                <span aria-hidden="true" className="flex h-12 w-12 shrink-0 items-center justify-center rounded-xl bg-rio-100 font-bold text-rio-800">
                  {c.contraparte?.[0]?.toUpperCase() ?? '?'}
                </span>
              )}
              <span className="min-w-0 flex-1">
                <span className="flex items-baseline justify-between gap-2">
                  <span className={`truncate ${c.noLeidos > 0 ? 'font-bold text-gray-900' : 'text-gray-900'}`}>
                    {c.contraparte}
                    {c.soyPublicador && <span className="font-normal text-gray-500"> · interesado</span>}
                  </span>
                  <span className="shrink-0 text-xs text-gray-500">{formatearMomento(c.ultimoMensajeEn)}</span>
                </span>
                <span className="block truncate text-xs text-gray-500">{c.propiedadTitulo || `Propiedad #${c.propiedadId}`}</span>
                <span className="mt-0.5 flex items-center justify-between gap-2">
                  <span className={`truncate text-sm ${c.noLeidos > 0 ? 'font-bold text-gray-900' : 'text-gray-600'}`}>
                    {c.bloqueada ? 'Conversación bloqueada' : c.ultimoMensaje ?? ''}
                  </span>
                  {c.noLeidos > 0 && (
                    <span className="min-w-5 shrink-0 rounded-full bg-sol-400 px-1.5 text-center text-xs font-bold leading-5 text-pino-800">
                      <span className="sr-only">Sin leer: </span>
                      {c.noLeidos > 9 ? '9+' : c.noLeidos}
                    </span>
                  )}
                </span>
              </span>
            </Link>
          </li>
        )
      })}
    </ul>
  )
}
