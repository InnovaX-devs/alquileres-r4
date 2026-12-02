import { useEffect, useState } from 'react'
import { listarResenasPropiedad } from '../../services/resenas'
import { formatearCantidadResenas, formatearPromedio } from '../../utils/resenas'
import Estrellas from './Estrellas'
import TarjetaResena from './TarjetaResena'

/**
 * Sección "Reseñas" del detalle de la propiedad (#156): promedio, cantidad y la lista, cada una con la
 * respuesta del publicador. Sin reseñas (o si no se pudieron cargar) no se muestra.
 */
export default function SeccionResenas({ propiedadId }) {
  const [datos, setDatos] = useState(null) // { propiedadId, promedio, cantidad, resenas }

  useEffect(() => {
    let cancelado = false
    listarResenasPropiedad(propiedadId)
      .then((respuesta) => {
        if (!cancelado) setDatos({ propiedadId, ...respuesta })
      })
      .catch(() => {
        // Las reseñas son un complemento del detalle: si fallan, la sección no aparece
        if (!cancelado) setDatos(null)
      })
    return () => {
      cancelado = true
    }
  }, [propiedadId])

  if (!datos || datos.propiedadId !== propiedadId || !(datos.cantidad > 0)) return null

  return (
    <section className="mt-10" aria-labelledby="titulo-resenas">
      <h2 id="titulo-resenas" className="text-2xl font-bold text-gray-900">
        Reseñas
      </h2>
      <div className="mt-2 flex flex-wrap items-center gap-x-3 gap-y-1">
        <span className="font-display text-3xl font-extrabold text-gray-900 tabular-nums">
          {formatearPromedio(datos.promedio)}
        </span>
        <Estrellas valor={datos.promedio} etiqueta={`Promedio: ${formatearPromedio(datos.promedio)} de 5`} className="h-5 w-5" />
        <span className="text-[15px] text-gray-600">{formatearCantidadResenas(datos.cantidad)}</span>
      </div>
      <p className="mt-1 text-sm text-gray-500">Las escribieron personas que visitaron la propiedad. La puntuación es sobre la atención de quien publica.</p>
      <ul className="mt-4 space-y-3">
        {datos.resenas.map((resena) => (
          <TarjetaResena key={resena.id} as="li" resena={resena} />
        ))}
      </ul>
    </section>
  )
}
