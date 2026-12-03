// Comparar propiedades (#152): selección guardada en el navegador y formato de las filas de la tabla.

import { esVenta } from './operacion'

export const MAXIMO_COMPARAR = 3

// sessionStorage: dura lo que dura la visita (la pestaña abierta) y no se mezcla entre pestañas
const CLAVE = 'alkilea.comparar'

function idValido(id) {
  const numero = Number(id)
  return Number.isInteger(numero) && numero > 0 ? numero : null
}

/** ids guardados, sin repetidos ni basura, como mucho MAXIMO_COMPARAR. Si no hay storage → []. */
export function leerSeleccion() {
  try {
    const guardado = JSON.parse(sessionStorage.getItem(CLAVE))
    if (!Array.isArray(guardado)) return []
    const ids = guardado.map(idValido).filter(Boolean)
    return [...new Set(ids)].slice(0, MAXIMO_COMPARAR)
  } catch {
    return []
  }
}

export function guardarSeleccion(ids) {
  try {
    if (ids.length > 0) sessionStorage.setItem(CLAVE, JSON.stringify(ids))
    else sessionStorage.removeItem(CLAVE)
  } catch {
    // Navegación privada o storage lleno: la selección vive solo en memoria
  }
}

export { idValido as normalizarId }

// Valores del back (#147). Hasta que estén, el detalle no los trae y la tabla muestra "Sin dato".
const TIPOS_ALOJAMIENTO = {
  DEPARTAMENTO: 'Departamento',
  CASA: 'Casa',
  HABITACION_COMPARTIDA: 'Habitación compartida',
  RESIDENCIA: 'Residencia',
  PENSION: 'Pensión',
}

const GARANTIAS = {
  PROPIETARIA: 'Garantía propietaria',
  SEGURO_CAUCION: 'Seguro de caución',
  RECIBO_SUELDO: 'Recibo de sueldo',
  SIN_GARANTIA: 'Sin garantía',
}

/** 'HABITACION_COMPARTIDA' → "Habitación compartida" · sin dato → null */
export function formatearTipoAlojamiento(tipo) {
  if (!tipo) return null
  return TIPOS_ALOJAMIENTO[tipo] ?? tipo
}

/** ['PROPIETARIA', 'SEGURO_CAUCION'] → ['Garantía propietaria', 'Seguro de caución'] · vacío → null */
export function formatearGarantias(garantias) {
  if (!Array.isArray(garantias) || garantias.length === 0) return null
  const orden = Object.keys(GARANTIAS)
  return [...garantias]
    .sort((a, b) => orden.indexOf(a) - orden.indexOf(b))
    .map((g) => GARANTIAS[g] ?? g)
}

/** 12 → "Cada 12 meses" · 1 → "Cada mes" · sin dato → null */
export function formatearAumentos(meses) {
  if (!meses) return null
  return meses === 1 ? 'Cada mes' : `Cada ${meses} meses`
}

/**
 * Lo que se paga por mes: alquiler + expensas.
 * → { monto, sinExpensasInformadas } · sin precio, o si es una venta → null
 */
export function costoTotal(propiedad) {
  const { precio, expensas } = propiedad
  if (esVenta(propiedad)) return null
  if (precio === null || precio === undefined || Number.isNaN(Number(precio))) return null
  const sinExpensasInformadas = expensas === null || expensas === undefined
  return { monto: Number(precio) + (sinExpensasInformadas ? 0 : Number(expensas)), sinExpensasInformadas }
}

/** true si hay precios en más de una moneda (el costo total no se puede comparar entre sí). */
export function mezclaMonedas(propiedades) {
  return new Set(propiedades.map((p) => p.moneda).filter(Boolean)).size > 1
}

/**
 * id de la propiedad con el menor costo total, si se puede decir: al menos 2, misma moneda,
 * todas con expensas informadas y sin empate. Si no → null.
 */
export function idMasBarata(propiedades) {
  if (propiedades.length < 2 || mezclaMonedas(propiedades)) return null
  const costos = propiedades.map((p) => ({ id: p.id, costo: costoTotal(p) }))
  if (costos.some(({ costo }) => !costo || costo.sinExpensasInformadas)) return null
  const minimo = Math.min(...costos.map(({ costo }) => costo.monto))
  const masBaratas = costos.filter(({ costo }) => costo.monto === minimo)
  return masBaratas.length === 1 ? masBaratas[0].id : null
}
