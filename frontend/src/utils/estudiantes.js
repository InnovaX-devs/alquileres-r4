// Sección Estudiantes (#150): filtros, listado por defecto y lo que se destaca en las tarjetas.
import { GARANTIAS, SIN_GARANTIA, TIPOS_ALOJAMIENTO } from './alojamiento'
import { compararPorOrden } from './orden'
import { ALQUILER } from './operacion'

// Filtros de la sección (viven en la URL, como en el inicio). tipoAlojamiento y garantia son listas
// separadas por coma, que es como las acepta GET /propiedades (#147).
export const CLAVES_FILTROS_ESTUDIANTES = [
  'tipoAlojamiento',
  'garantia',
  'amoblado',
  'serviciosIncluidos',
  'precioMin',
  'precioMax',
  'moneda',
]

export const FILTROS_ESTUDIANTES_VACIOS = Object.fromEntries(CLAVES_FILTROS_ESTUDIANTES.map((clave) => [clave, '']))

export function hayFiltrosEstudiantes(filtros) {
  return CLAVES_FILTROS_ESTUDIANTES.some((clave) => String(filtros[clave] ?? '').trim() !== '')
}

/** "RESIDENCIA,PENSION" → ['RESIDENCIA', 'PENSION'] (sin vacíos) */
export const aLista = (texto) => String(texto ?? '').split(',').map((v) => v.trim()).filter(Boolean)

/** Agrega o quita un valor de una lista guardada como texto con comas. */
export function alternarEnLista(texto, valor) {
  const lista = aLista(texto)
  return (lista.includes(valor) ? lista.filter((v) => v !== valor) : [...lista, valor]).join(',')
}

// ── Listado por defecto ────────────────────────────────────────────────────

// Sin elegir tipo, la sección muestra estos tipos y además los departamentos chicos
export const TIPOS_POR_DEFECTO = ['RESIDENCIA', 'HABITACION_COMPARTIDA', 'PENSION']
export const DEPARTAMENTO = 'DEPARTAMENTO'
export const HABITACIONES_MAX_DEPARTAMENTO = 1

export const TEXTO_POR_DEFECTO =
  'Sin elegir un tipo, te mostramos residencias, habitaciones compartidas, pensiones y departamentos de hasta 1 habitación.'

/**
 * Consultas a GET /propiedades para estos filtros. El backend no puede pedir "estos tipos O
 * departamentos de hasta 1 habitación" en una sola consulta, así que sin tipo elegido se hacen dos:
 * una con los tipos por defecto y otra con departamentos, que después se filtran por habitaciones.
 * Si se eligió el tipo, es una sola y se respeta tal cual (un departamento elegido no se limita).
 *
 * @returns {{ filtros: object, soloHastaUnaHabitacion: boolean }[]}
 */
export function consultasEstudiantes(filtros) {
  // Estudiantes es solo alquileres: las ventas no entran
  const comunes = { ...filtros, tipoOperacion: ALQUILER }
  if (aLista(filtros.tipoAlojamiento).length > 0) {
    return [{ filtros: comunes, soloHastaUnaHabitacion: false }]
  }
  return [
    { filtros: { ...comunes, tipoAlojamiento: TIPOS_POR_DEFECTO.join(',') }, soloHastaUnaHabitacion: false },
    { filtros: { ...comunes, tipoAlojamiento: DEPARTAMENTO }, soloHastaUnaHabitacion: true },
  ]
}

/** Departamento de hasta 1 habitación. Sin el dato no se sabe el tamaño: no entra. */
export const esDepartamentoChico = ({ habitaciones }) =>
  habitaciones !== null && habitaciones !== undefined && Number(habitaciones) <= HABITACIONES_MAX_DEPARTAMENTO

/**
 * Junta los resultados de las consultas: aplica el límite de habitaciones donde corresponde, saca
 * repetidas y ordena según `orden` (por defecto, de la más nueva a la más vieja), para que el orden
 * no dependa de qué consulta llegó primero.
 *
 * @param {{ soloHastaUnaHabitacion: boolean }[]} consultas
 * @param {object[][]} resultados  uno por consulta, en el mismo orden
 * @param {string} [orden]  '' | 'PRECIO_ASC' | 'PRECIO_DESC'
 */
export function combinarResultados(consultas, resultados, orden = '') {
  const porId = new Map()
  consultas.forEach((consulta, i) => {
    for (const propiedad of resultados[i] ?? []) {
      if (consulta.soloHastaUnaHabitacion && !esDepartamentoChico(propiedad)) continue
      porId.set(propiedad.id, propiedad)
    }
  })
  return [...porId.values()].sort(compararPorOrden(orden))
}

// ── Tarjetas ───────────────────────────────────────────────────────────────

const GARANTIAS_CORTAS = {
  PROPIETARIA: 'garantía propietaria',
  SEGURO_CAUCION: 'seguro de caución',
  RECIBO_SUELDO: 'recibo de sueldo',
}

/**
 * Lo que una tarjeta de la sección destaca para un estudiante (#150): tipo de alojamiento, garantía y
 * servicios incluidos. Lo que no se informó no aparece.
 * Ej: ["Residencia", "Acepta seguro de caución", "Servicios incluidos"]
 */
export function destacadosEstudiante({ tipoAlojamiento, garantiasAceptadas, serviciosIncluidos }) {
  const destacados = [TIPOS_ALOJAMIENTO.find((tipo) => tipo.valor === tipoAlojamiento)?.label]

  const garantias = GARANTIAS.map((g) => g.valor).filter((valor) => (garantiasAceptadas ?? []).includes(valor))
  if (garantias.includes(SIN_GARANTIA)) {
    destacados.push('Sin garantía')
  } else if (garantias.length > 2) {
    destacados.push(`Acepta ${garantias.length} garantías`)
  } else if (garantias.length > 0) {
    destacados.push(`Acepta ${garantias.map((g) => GARANTIAS_CORTAS[g]).join(' o ')}`)
  }

  if (serviciosIncluidos === true) destacados.push('Servicios incluidos')
  return destacados.filter(Boolean)
}

// Si hay menos que esto, se invita a residencias y dueños a publicar
export const POCAS_PUBLICACIONES = 3
