import { describe, expect, it } from 'vitest'
import { FILTROS_VACIOS, hayFiltrosActivos, validarFiltros } from './filtros'

describe('filtros del inicio', () => {
  it('sin valores no hay filtros activos', () => {
    expect(hayFiltrosActivos(FILTROS_VACIOS)).toBe(false)
    expect(hayFiltrosActivos({ ...FILTROS_VACIOS, calle: '   ' })).toBe(false)
  })

  it('cualquier valor cuenta como filtro', () => {
    expect(hayFiltrosActivos({ ...FILTROS_VACIOS, moneda: 'ARS' })).toBe(true)
  })

  it('valida los precios', () => {
    expect(validarFiltros({ precioMin: '', precioMax: '' })).toBeNull()
    expect(validarFiltros({ precioMin: '100', precioMax: '200' })).toBeNull()
    expect(validarFiltros({ precioMin: '-1', precioMax: '' })).toMatch(/negativos/)
    expect(validarFiltros({ precioMin: '300', precioMax: '200' })).toMatch(/mayor/)
  })
})
