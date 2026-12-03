import { describe, expect, it } from 'vitest'
import { formatearFechaCorta, formatearHistorialAsistencia, puedeCancelar, visitaYaPaso, yaNoSePuedeCancelar } from './visitas'

const ahora = new Date('2026-12-03T12:00:00')
const visita = (estado, fechaPropuesta) => ({ estado, fechaPropuesta })

describe('cancelar visitas', () => {
  it('una pendiente futura se puede cancelar aunque falte poco', () => {
    expect(puedeCancelar(visita('PENDIENTE', '2026-12-03T13:00:00'), ahora)).toBe(true)
  })

  it('una aceptada, hasta 3 horas antes', () => {
    expect(puedeCancelar(visita('ACEPTADA', '2026-12-03T15:00:00'), ahora)).toBe(true)
    expect(puedeCancelar(visita('ACEPTADA', '2026-12-03T14:59:00'), ahora)).toBe(false)
    expect(yaNoSePuedeCancelar(visita('ACEPTADA', '2026-12-03T14:00:00'), ahora)).toBe(true)
  })

  it('no se cancela una que ya pasó, una rechazada ni una cancelada', () => {
    expect(puedeCancelar(visita('ACEPTADA', '2026-12-02T10:00:00'), ahora)).toBe(false)
    expect(puedeCancelar(visita('RECHAZADA', '2026-12-10T10:00:00'), ahora)).toBe(false)
    expect(puedeCancelar(visita('CANCELADA', '2026-12-10T10:00:00'), ahora)).toBe(false)
  })
})

describe('asistencia', () => {
  it('solo se marca en aceptadas que ya pasaron', () => {
    expect(visitaYaPaso(visita('ACEPTADA', '2026-12-02T10:00:00'), ahora)).toBe(true)
    expect(visitaYaPaso(visita('ACEPTADA', '2026-12-04T10:00:00'), ahora)).toBe(false)
    expect(visitaYaPaso(visita('CANCELADA', '2026-12-02T10:00:00'), ahora)).toBe(false)
  })

  it('resume el historial del solicitante', () => {
    expect(formatearHistorialAsistencia({ visitasPresentes: 0, visitasAusentes: 0 })).toBe('Primera visita en Alkilea')
    expect(formatearHistorialAsistencia({ visitasPresentes: 5, visitasAusentes: 1 })).toBe('Fue a 5 de 6 visitas')
    expect(formatearHistorialAsistencia({ visitasPresentes: 0, visitasAusentes: 1 })).toBe('Fue a 0 de 1 visita')
  })

  it('formatea la fecha del bloqueo', () => {
    expect(formatearFechaCorta('2027-01-02T12:00:00')).toBe('02/01/2027')
    expect(formatearFechaCorta(null)).toBeNull()
  })
})
