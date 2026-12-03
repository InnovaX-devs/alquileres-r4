import { describe, expect, it } from 'vitest'
import { disponibleYa, esFechaValida, formatearDisponibilidad, hoyISO } from './disponibilidad'

describe('disponibilidad', () => {
  it('hoyISO arma la fecha en hora local', () => {
    expect(hoyISO(new Date(2026, 0, 5))).toBe('2026-01-05')
  })

  it('rechaza fechas que no existen', () => {
    expect(esFechaValida('2026-02-28')).toBe(true)
    expect(esFechaValida('2026-02-30')).toBe(false)
    expect(esFechaValida('mañana')).toBe(false)
  })

  it('sin fecha o con fecha pasada está disponible ya', () => {
    expect(disponibleYa(null, '2026-03-10')).toBe(true)
    expect(disponibleYa('2026-03-10', '2026-03-10')).toBe(true)
    expect(disponibleYa('2026-03-11', '2026-03-10')).toBe(false)
  })

  it('formatea la fecha futura, con el año solo si no es el actual', () => {
    expect(formatearDisponibilidad(null, '2026-03-10')).toBe('Disponible ya')
    expect(formatearDisponibilidad('2026-04-01', '2026-03-10')).toBe('Disponible desde el 1 de abril')
    expect(formatearDisponibilidad('2027-04-01', '2026-03-10')).toBe('Disponible desde el 1 de abril de 2027')
  })
})
