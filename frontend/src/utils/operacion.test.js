import { describe, expect, it, vi } from 'vitest'
import { esVenta, operacionDesde, textoNoDisponible } from './operacion'
import { PROPIEDAD_VACIA, armarPropiedadRequest, datosDesdePropiedad, erroresDelBackend, validarPropiedad } from './formularioPropiedad'
import { textoParaCompartir } from './compartir'
import { costoTotal } from './comparar'
import { alertaDesdeParametros, armarAlertaRequest, describirAlerta } from './alertas'

// compartir.js lee la URL del back del .env
vi.mock('../config/env', () => ({ API_URL: 'http://api.test' }))

const base = { ...PROPIEDAD_VACIA, titulo: 'Casa', precio: '90000', moneda: 'USD', calle: 'Sobremonte', altura: '100' }

describe('ventas', () => {
  it('sin tipo es alquiler', () => {
    expect(esVenta({})).toBe(false)
    expect(textoNoDisponible({})).toBe('Alquilada')
    expect(textoNoDisponible({ tipoOperacion: 'VENTA' })).toBe('Vendida')
    expect(operacionDesde(null)).toBe('ALQUILER')
    expect(operacionDesde('PERMUTA')).toBe('ALQUILER')
    expect(operacionDesde('VENTA')).toBe('VENTA')
  })

  it('una venta no manda los datos del alquiler', () => {
    const request = armarPropiedadRequest({
      ...base,
      tipoOperacion: 'VENTA',
      incluyeImpuestos: 'si',
      plazoActualizacionMeses: '3',
      requisitosIngreso: 'Recibo',
      serviciosIncluidos: 'si',
      garantiasAceptadas: ['PROPIETARIA'],
      contratoMinimoMeses: '12',
      amoblado: 'si',
      expensas: '5000',
    })
    expect(request).toMatchObject({
      tipoOperacion: 'VENTA',
      incluyeImpuestos: null,
      plazoActualizacionMeses: null,
      requisitosIngreso: null,
      serviciosIncluidos: null,
      garantiasAceptadas: [],
      contratoMinimoMeses: null,
      amoblado: true,
      expensas: 5000,
    })
  })

  it('el formulario nuevo publica en alquiler', () => {
    expect(armarPropiedadRequest(base).tipoOperacion).toBe('ALQUILER')
    expect(datosDesdePropiedad({ titulo: 'x' }).tipoOperacion).toBe('ALQUILER')
    expect(datosDesdePropiedad({ titulo: 'x', tipoOperacion: 'VENTA' }).tipoOperacion).toBe('VENTA')
  })

  it('residencias solo en alquiler', () => {
    expect(validarPropiedad({ ...base, tipoOperacion: 'VENTA', tipoAlojamiento: 'RESIDENCIA' }).tipoAlojamiento).toBeTruthy()
    expect(validarPropiedad({ ...base, tipoOperacion: 'VENTA', tipoAlojamiento: 'CASA' }).tipoAlojamiento).toBeUndefined()
    expect(validarPropiedad({ ...base, tipoAlojamiento: 'RESIDENCIA' }).tipoAlojamiento).toBeUndefined()
    const { porCampo } = erroresDelBackend(['tipoAlojamientoValidoParaLaOperacion: Solo en alquiler'])
    expect(porCampo.tipoAlojamiento).toBe('Solo en alquiler')
  })

  it('en una venta no valida los campos ocultos', () => {
    expect(validarPropiedad({ ...base, tipoOperacion: 'VENTA', contratoMinimoMeses: '0' })).toEqual({})
  })

  it('compartir y comparar sin "por mes"', () => {
    expect(textoParaCompartir({ titulo: 'Casa', precio: 90000, moneda: 'USD', tipoOperacion: 'VENTA' })).not.toContain('por mes')
    expect(textoParaCompartir({ titulo: 'Depto', precio: 300000, moneda: 'ARS' })).toContain('por mes')
    expect(costoTotal({ precio: 90000, expensas: 0, tipoOperacion: 'VENTA' })).toBeNull()
    expect(costoTotal({ precio: 100, expensas: 10 }).monto).toBe(110)
  })

  it('las alertas llevan la operación', () => {
    const datos = alertaDesdeParametros(new URLSearchParams('tipoOperacion=VENTA&precioMax=100000&moneda=USD'))
    expect(armarAlertaRequest(datos).tipoOperacion).toBe('VENTA')
    expect(armarAlertaRequest(alertaDesdeParametros(new URLSearchParams(''))).tipoOperacion).toBe('ALQUILER')
    expect(describirAlerta({ tipoOperacion: 'VENTA', calle: 'Colón' })).toEqual(['Para comprar', 'En calle Colón'])
    expect(describirAlerta({ tipoOperacion: 'ALQUILER' })[0]).toBe('Para alquilar')
  })
})
