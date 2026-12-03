// Helpers de las solicitudes de visita (#79, #80, #81)

export const ESTADOS_VISITA = {
  PENDIENTE: { label: 'Pendiente', clases: 'bg-yellow-50 text-yellow-800 border-yellow-200' },
  ACEPTADA: { label: 'Aceptada', clases: 'bg-green-50 text-green-700 border-green-200' },
  RECHAZADA: { label: 'Rechazada', clases: 'bg-red-50 text-red-700 border-red-200' },
  // La canceló quien la pidió (el back lo manda como estado aunque se guarde aparte)
  CANCELADA: { label: 'Cancelada', clases: 'bg-gray-100 text-gray-600 border-gray-300' },
}

// Mismas reglas que VisitaService del back
export const HORAS_PARA_CANCELAR = 3

/** Quien la pidió la puede cancelar: pendiente y futura, o aceptada con 3 horas o más de anticipación. */
export function puedeCancelar(solicitud, ahora = new Date()) {
  const fecha = new Date(solicitud?.fechaPropuesta)
  if (Number.isNaN(fecha.getTime()) || fecha <= ahora) return false
  if (solicitud.estado === 'PENDIENTE') return true
  if (solicitud.estado !== 'ACEPTADA') return false
  return fecha.getTime() - ahora.getTime() >= HORAS_PARA_CANCELAR * 60 * 60 * 1000
}

/** Aceptada, todavía no pasó, pero faltan menos de 3 horas: ya no se puede cancelar. */
export function yaNoSePuedeCancelar(solicitud, ahora = new Date()) {
  const fecha = new Date(solicitud?.fechaPropuesta)
  return solicitud?.estado === 'ACEPTADA' && fecha > ahora && !puedeCancelar(solicitud, ahora)
}

/** Aceptada y ya pasó: es una visita en la que tenía que estar. */
export function visitaYaPaso(solicitud, ahora = new Date()) {
  const fecha = new Date(solicitud?.fechaPropuesta)
  return solicitud?.estado === 'ACEPTADA' && !Number.isNaN(fecha.getTime()) && fecha < ahora
}

/**
 * Historial del solicitante para quien recibe el pedido.
 * 0 de 0 → "Primera visita" · 5 de 6 → "Fue a 5 de 6 visitas"
 */
export function formatearHistorialAsistencia({ visitasPresentes = 0, visitasAusentes = 0 } = {}) {
  const total = visitasPresentes + visitasAusentes
  if (total === 0) return 'Primera visita en Alkilea'
  return `Fue a ${visitasPresentes} de ${total} ${total === 1 ? 'visita' : 'visitas'}`
}

/** "2026-12-31T10:00:00" → "31/12/2026" (para avisos de bloqueo) */
export function formatearFechaCorta(valor) {
  const [anio, mes, dia] = String(valor ?? '').slice(0, 10).split('-')
  return anio && mes && dia ? `${dia}/${mes}/${anio}` : null
}

// Hora en formato 24 h (15:00 y no 3:00 p. m.)
const formatoFecha = new Intl.DateTimeFormat('es-AR', { dateStyle: 'medium', timeStyle: 'short', hourCycle: 'h23' })

/**
 * El backend manda fechas LocalDateTime sin zona ('2026-11-25T15:00:00'): se interpretan como hora local.
 * '2026-11-25T15:00:00' → "25 nov 2026, 15:00"
 */
export function formatearFechaHora(valor) {
  if (!valor) return '—'
  const fecha = new Date(valor)
  return Number.isNaN(fecha.getTime()) ? '—' : formatoFecha.format(fecha)
}

const dosDigitos = (n) => String(n).padStart(2, '0')

/** Fecha en el formato del <input type="datetime-local">: 'YYYY-MM-DDTHH:mm' (hora local). */
export function aInputFechaHora(fecha) {
  return `${fecha.getFullYear()}-${dosDigitos(fecha.getMonth() + 1)}-${dosDigitos(fecha.getDate())}T${dosDigitos(
    fecha.getHours(),
  )}:${dosDigitos(fecha.getMinutes())}`
}

/** Mensaje de error de la fecha propuesta, o null si es válida (tiene que ser futura). */
export function validarFechaPropuesta(valor, ahora = new Date()) {
  if (!valor) return 'Elegí una fecha y hora para la visita'
  const fecha = new Date(valor)
  if (Number.isNaN(fecha.getTime())) return 'La fecha no es válida'
  if (fecha <= ahora) return 'La fecha tiene que ser futura'
  return null
}
