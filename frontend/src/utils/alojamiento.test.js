import { describe, expect, it } from 'vitest'
import { alternarGarantia, etiquetasAlojamiento, formatearContratoMinimo, formatearPlazas, sinPlazas } from './alojamiento'

describe('alojamiento', () => {
  it('"Sin garantía" no se combina con otras', () => {
    expect(alternarGarantia(['PROPIETARIA'], 'SIN_GARANTIA')).toEqual(['SIN_GARANTIA'])
    expect(alternarGarantia(['SIN_GARANTIA'], 'PROPIETARIA')).toEqual(['PROPIETARIA'])
    expect(alternarGarantia(['PROPIETARIA', 'RECIBO_SUELDO'], 'PROPIETARIA')).toEqual(['RECIBO_SUELDO'])
  })

  it('formatea contrato mínimo y plazas', () => {
    expect(formatearContratoMinimo(1)).toBe('Contrato mínimo 1 mes')
    expect(formatearContratoMinimo(12)).toBe('Contrato mínimo 12 meses')
    expect(formatearContratoMinimo(null)).toBeNull()
    expect(formatearPlazas(0)).toBe('Sin plazas por ahora')
    expect(formatearPlazas(1)).toBe('1 plaza disponible')
    expect(formatearPlazas(null)).toBeNull()
  })

  it('una residencia con 0 plazas está completa; sin el dato, no', () => {
    expect(sinPlazas({ tipoAlojamiento: 'RESIDENCIA', plazasDisponibles: 0 })).toBe(true)
    expect(sinPlazas({ tipoAlojamiento: 'RESIDENCIA', plazasDisponibles: null })).toBe(false)
    expect(sinPlazas({ tipoAlojamiento: 'PENSION', plazasDisponibles: 0 })).toBe(false)
  })

  it('arma las etiquetas del detalle en orden y sin lo que falta', () => {
    expect(
      etiquetasAlojamiento({
        tipoAlojamiento: 'PENSION',
        amoblado: true,
        serviciosIncluidos: null,
        garantiasAceptadas: ['RECIBO_SUELDO', 'SEGURO_CAUCION'],
        contratoMinimoMeses: 12,
      }),
    ).toEqual(['Pensión', 'Amoblado', 'Acepta seguro de caución', 'Acepta recibo de sueldo', 'Contrato mínimo 12 meses'])
    expect(etiquetasAlojamiento({})).toEqual([])
  })
})
