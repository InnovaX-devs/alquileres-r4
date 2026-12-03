// Orden del listado (GET /propiedades?orden=...). Vive en la URL junto con los filtros, pero no
// cuenta como filtro (no activa "Limpiar filtros" ni las alertas).

export const CLAVE_ORDEN = 'orden'

export const ORDENES = [
  { valor: '', label: 'Más recientes' }, // por defecto (RECIENTES en el back)
  { valor: 'PRECIO_ASC', label: 'Menor precio' },
  { valor: 'PRECIO_DESC', label: 'Mayor precio' },
]

export const esOrdenValido = (valor) => ORDENES.some((orden) => orden.valor === valor)

/** Mismo criterio que OrdenListado del back: sin precio al final; a igual precio, la más nueva primero. */
export function compararPorOrden(orden) {
  const porIdDesc = (a, b) => Number(b.id) - Number(a.id)
  if (orden !== 'PRECIO_ASC' && orden !== 'PRECIO_DESC') return porIdDesc
  const signo = orden === 'PRECIO_ASC' ? 1 : -1
  return (a, b) => {
    const pa = a.precio ?? null
    const pb = b.precio ?? null
    if (pa === null && pb === null) return porIdDesc(a, b)
    if (pa === null) return 1
    if (pb === null) return -1
    return (Number(pa) - Number(pb)) * signo || porIdDesc(a, b)
  }
}

// Se muestran de a tantas tarjetas; "Ver más" agrega otras tantas
export const TARJETAS_POR_TANDA = 24
