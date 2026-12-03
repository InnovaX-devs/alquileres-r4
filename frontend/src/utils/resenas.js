// Helpers de las reseñas después de la visita (#156)

export const TEXTO_MAXIMO = 500

export const OPCIONES_COINCIDENCIA = [
  { valor: 'SI', label: 'Sí' },
  { valor: 'EN_PARTE', label: 'En parte' },
  { valor: 'NO', label: 'No' },
]

// Cómo se muestra en cada reseña si la propiedad era como en las fotos
export const COINCIDENCIA_FOTOS = {
  SI: { label: 'Como en las fotos', clases: 'bg-green-50 text-green-700 border-green-200' },
  EN_PARTE: { label: 'En parte como en las fotos', clases: 'bg-yellow-50 text-yellow-800 border-yellow-200' },
  NO: { label: 'No era como en las fotos', clases: 'bg-red-50 text-red-700 border-red-200' },
}

export const MOTIVOS_DENUNCIA = [
  { valor: 'OFENSIVA', label: 'Es ofensiva' },
  { valor: 'FALSA', label: 'Es falsa' },
  { valor: 'DATOS_PERSONALES', label: 'Tiene datos personales' },
  { valor: 'OTRO', label: 'Otro' },
]

/**
 * Texto que se manda al backend como motivo de la denuncia. "Otro" lleva el detalle que escribió el
 * usuario; en el resto el detalle es opcional y se agrega después del motivo.
 */
export function armarMotivoDenuncia(motivo, detalle = '') {
  const opcion = MOTIVOS_DENUNCIA.find((m) => m.valor === motivo)
  if (!opcion) return null
  const extra = detalle.trim()
  if (motivo === 'OTRO') return extra ? `Otro: ${extra}` : null
  return extra ? `${opcion.label}: ${extra}` : opcion.label
}

/** Se puede contar cómo fue una visita aceptada cuya fecha ya pasó. */
export function puedeResenar(solicitud, ahora = new Date()) {
  if (solicitud?.estado !== 'ACEPTADA' || !solicitud.fechaPropuesta) return false
  const fecha = new Date(solicitud.fechaPropuesta)
  return !Number.isNaN(fecha.getTime()) && fecha < ahora
}

const unDecimal = new Intl.NumberFormat('es-AR', { minimumFractionDigits: 1, maximumFractionDigits: 1 })

/** 4.3 → "4,3" · null → "—" */
export function formatearPromedio(promedio) {
  return promedio === null || promedio === undefined ? '—' : unDecimal.format(promedio)
}

/** 1 → "1 reseña" · 3 → "3 reseñas" */
export function formatearCantidadResenas(cantidad) {
  return `${cantidad} ${cantidad === 1 ? 'reseña' : 'reseñas'}`
}

const MESES = ['enero', 'febrero', 'marzo', 'abril', 'mayo', 'junio', 'julio', 'agosto', 'septiembre', 'octubre', 'noviembre', 'diciembre']

/** "2025-03-14" → "marzo de 2025" (sin pasar por Date, para no correr el día por la zona horaria). */
export function formatearMesAnio(fechaISO) {
  const [anio, mes] = String(fechaISO ?? '').split('-').map(Number)
  if (!anio || !mes || mes < 1 || mes > 12) return null
  return `${MESES[mes - 1]} de ${anio}`
}
