import { describe, expect, it } from 'vitest'
import { armarMotivoDenuncia, formatearCantidadResenas, formatearMesAnio, formatearPromedio, puedeResenar } from './resenas'

describe('reseñas', () => {
  const ahora = new Date('2026-12-03T12:00:00')

  it('se reseña una visita aceptada que ya pasó', () => {
    expect(puedeResenar({ estado: 'ACEPTADA', fechaPropuesta: '2026-12-01T10:00:00' }, ahora)).toBe(true)
    expect(puedeResenar({ estado: 'ACEPTADA', fechaPropuesta: '2026-12-05T10:00:00' }, ahora)).toBe(false)
    expect(puedeResenar({ estado: 'PENDIENTE', fechaPropuesta: '2026-12-01T10:00:00' }, ahora)).toBe(false)
  })

  it('formatea promedio, cantidad y mes', () => {
    expect(formatearPromedio(4.3)).toBe('4,3')
    expect(formatearPromedio(null)).toBe('—')
    expect(formatearCantidadResenas(1)).toBe('1 reseña')
    expect(formatearCantidadResenas(3)).toBe('3 reseñas')
    expect(formatearMesAnio('2025-03-01')).toBe('marzo de 2025')
    expect(formatearMesAnio('')).toBeNull()
  })

  it('arma el motivo de la denuncia', () => {
    expect(armarMotivoDenuncia('OFENSIVA')).toBe('Es ofensiva')
    expect(armarMotivoDenuncia('OTRO', '')).toBeNull()
    expect(armarMotivoDenuncia('OTRO', 'spam')).toBe('Otro: spam')
  })
})
