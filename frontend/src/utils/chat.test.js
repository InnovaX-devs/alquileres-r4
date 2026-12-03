import { describe, expect, it } from 'vitest'
import { agregarMensajes, formatearMomento, ultimoId } from './chat'

describe('chat', () => {
  it('agrega mensajes nuevos sin repetir y en orden', () => {
    const actuales = [{ id: 1 }, { id: 2 }]
    expect(agregarMensajes(actuales, [{ id: 2 }, { id: 4 }, { id: 3 }]).map((m) => m.id)).toEqual([1, 2, 3, 4])
    expect(agregarMensajes(actuales, [])).toBe(actuales)
    expect(agregarMensajes(actuales, [{ id: 1 }])).toBe(actuales)
  })

  it('último id', () => {
    expect(ultimoId([])).toBe(0)
    expect(ultimoId([{ id: 3 }, { id: 9 }])).toBe(9)
  })

  it('hoy muestra la hora; otro día, también la fecha', () => {
    const ahora = new Date('2026-12-03T18:00:00')
    expect(formatearMomento('2026-12-03T15:04:00', ahora)).toBe('15:04')
    expect(formatearMomento('2026-12-02T09:05:00', ahora)).toMatch(/^2 dic.*09:05$/)
    expect(formatearMomento('no es fecha', ahora)).toBe('')
  })
})
