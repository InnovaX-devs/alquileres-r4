// Chat: formato de fechas y armado de la lista de mensajes

export const LARGO_MAXIMO_MENSAJE = 1000
// Cada cuánto se buscan mensajes nuevos con la conversación abierta, y el contador de la barra
export const INTERVALO_MENSAJES_MS = 5000
export const INTERVALO_NO_LEIDOS_MS = 30000

const hora = new Intl.DateTimeFormat('es-AR', { hour: '2-digit', minute: '2-digit', hourCycle: 'h23' })
const diaMes = new Intl.DateTimeFormat('es-AR', { day: 'numeric', month: 'short' })

const mismoDia = (a, b) => a.getFullYear() === b.getFullYear() && a.getMonth() === b.getMonth() && a.getDate() === b.getDate()

/** Hoy → "15:04" · otro día → "2 dic, 15:04" */
export function formatearMomento(valor, ahora = new Date()) {
  const fecha = new Date(valor)
  if (Number.isNaN(fecha.getTime())) return ''
  return mismoDia(fecha, ahora) ? hora.format(fecha) : `${diaMes.format(fecha)}, ${hora.format(fecha)}`
}

/** Agrega mensajes nuevos sin repetir (el que envié puede volver también en la consulta periódica). */
export function agregarMensajes(actuales, nuevos) {
  if (!nuevos?.length) return actuales
  const ids = new Set(actuales.map((m) => m.id))
  const agregar = nuevos.filter((m) => !ids.has(m.id))
  if (agregar.length === 0) return actuales
  return [...actuales, ...agregar].sort((a, b) => a.id - b.id)
}

export const ultimoId = (mensajes) => (mensajes.length ? mensajes[mensajes.length - 1].id : 0)
