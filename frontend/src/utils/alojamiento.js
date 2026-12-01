// Datos de alojamiento para estudiantes (#147 back, #148 front): opciones del formulario y etiquetas
// del detalle. Los valores son los enums del backend (TipoAlojamiento y Garantia); si cambian allá,
// hay que cambiarlos acá.

export const TIPOS_ALOJAMIENTO = [
  { valor: 'DEPARTAMENTO', label: 'Departamento' },
  { valor: 'CASA', label: 'Casa' },
  { valor: 'HABITACION_COMPARTIDA', label: 'Habitación compartida' },
  { valor: 'RESIDENCIA', label: 'Residencia' },
  { valor: 'PENSION', label: 'Pensión' },
]

export const SIN_GARANTIA = 'SIN_GARANTIA'

// `etiqueta` es como se muestra en el detalle
export const GARANTIAS = [
  { valor: 'PROPIETARIA', label: 'Propietaria', etiqueta: 'Acepta garantía propietaria' },
  { valor: 'SEGURO_CAUCION', label: 'Seguro de caución', etiqueta: 'Acepta seguro de caución' },
  { valor: 'RECIBO_SUELDO', label: 'Recibo de sueldo', etiqueta: 'Acepta recibo de sueldo' },
  { valor: SIN_GARANTIA, label: 'Sin garantía', etiqueta: 'No pide garantía' },
]

/**
 * Garantías después de tocar una: se agrega o se quita. "Sin garantía" no va con las demás (el backend
 * lo rechaza), así que elegirla deja solo esa, y elegir otra la saca.
 */
export function alternarGarantia(elegidas, valor) {
  if (elegidas.includes(valor)) return elegidas.filter((g) => g !== valor)
  if (valor === SIN_GARANTIA) return [SIN_GARANTIA]
  return [...elegidas.filter((g) => g !== SIN_GARANTIA), valor]
}

const labelDe = (opciones, valor) => opciones.find((opcion) => opcion.valor === valor)

/** 1 → "Contrato mínimo 1 mes" · 12 → "Contrato mínimo 12 meses" · sin dato → null */
export function formatearContratoMinimo(meses) {
  if (!meses) return null
  return `Contrato mínimo ${meses} ${meses === 1 ? 'mes' : 'meses'}`
}

/**
 * Etiquetas del detalle con lo que se haya cargado, en este orden: tipo, amoblado, servicios,
 * garantías y contrato mínimo. Lo que no se informó no aparece.
 * Ej: ["Residencia", "Amoblado", "Servicios incluidos", "Acepta seguro de caución", "Contrato mínimo 12 meses"]
 */
export function etiquetasAlojamiento({ tipoAlojamiento, amoblado, serviciosIncluidos, garantiasAceptadas, contratoMinimoMeses }) {
  const etiquetas = [labelDe(TIPOS_ALOJAMIENTO, tipoAlojamiento)?.label]

  if (amoblado === true) etiquetas.push('Amoblado')
  if (amoblado === false) etiquetas.push('Sin amoblar')
  if (serviciosIncluidos === true) etiquetas.push('Servicios incluidos')
  if (serviciosIncluidos === false) etiquetas.push('Servicios aparte')

  // En el orden de GARANTIAS, venga como venga del backend
  const garantias = garantiasAceptadas ?? []
  for (const garantia of GARANTIAS) {
    if (garantias.includes(garantia.valor)) etiquetas.push(garantia.etiqueta)
  }

  etiquetas.push(formatearContratoMinimo(contratoMinimoMeses))
  return etiquetas.filter(Boolean)
}
