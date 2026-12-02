/**
 * Puntuación de 1 a 5 en estrellas (solo lectura). Para los lectores de pantalla se lee
 * "4 de 5 estrellas" (o lo que diga `etiqueta`).
 */
export default function Estrellas({ valor, etiqueta, className = 'h-4 w-4' }) {
  const redondeado = Math.round(valor ?? 0)
  return (
    <span role="img" aria-label={etiqueta ?? `${redondeado} de 5 estrellas`} className="inline-flex gap-0.5">
      {[1, 2, 3, 4, 5].map((n) => (
        <svg
          key={n}
          aria-hidden="true"
          viewBox="0 0 24 24"
          className={`${className} ${n <= redondeado ? 'fill-sol-400 text-sol-500' : 'fill-gray-200 text-gray-300'}`}
          stroke="currentColor"
          strokeWidth="1.2"
          strokeLinejoin="round"
        >
          <path d="m12 3 2.7 5.6 6.1.8-4.5 4.2 1.1 6.1L12 16.8l-5.4 2.9 1.1-6.1-4.5-4.2 6.1-.8L12 3Z" />
        </svg>
      ))}
    </span>
  )
}
