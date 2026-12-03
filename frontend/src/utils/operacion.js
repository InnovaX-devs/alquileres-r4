// Alquiler o venta. Las propiedades publicadas antes de las ventas no tienen tipo: son alquileres.

export const CLAVE_OPERACION = 'tipoOperacion'
export const ALQUILER = 'ALQUILER'
export const VENTA = 'VENTA'

// Para buscar (inicio, alertas)
export const OPERACIONES_BUSQUEDA = [
  { valor: ALQUILER, label: 'Alquilar' },
  { valor: VENTA, label: 'Comprar' },
]

// Para publicar
export const OPERACIONES_PUBLICAR = [
  { valor: ALQUILER, label: 'Alquilar' },
  { valor: VENTA, label: 'Vender' },
]

/** Residencias, pensiones y habitaciones compartidas solo se alquilan (mismo criterio que el back). */
export const TIPOS_SOLO_ALQUILER = ['RESIDENCIA', 'HABITACION_COMPARTIDA', 'PENSION']

export const esVenta = (propiedad) => propiedad?.tipoOperacion === VENTA

/** Valor de la URL → operación válida (sin el parámetro o con uno raro: alquiler). */
export const operacionDesde = (valor) => (valor === VENTA ? VENTA : ALQUILER)

/** El cartel de una que ya no está disponible. */
export const textoNoDisponible = (propiedad) => (esVenta(propiedad) ? 'Vendida' : 'Alquilada')
