import { describe, expect, it } from 'vitest'
import { compararPorOrden, esOrdenValido } from './orden'

const lista = [
  { id: 1, precio: 300 },
  { id: 2, precio: 150 },
  { id: 3, precio: null },
  { id: 4, precio: 150 },
]
const ordenar = (orden) => [...lista].sort(compararPorOrden(orden)).map((p) => p.id)

describe('orden del listado', () => {
  it('por defecto, las más nuevas primero', () => {
    expect(ordenar('')).toEqual([4, 3, 2, 1])
  })

  it('por precio, sin precio al final y a igual precio la más nueva primero (igual que el back)', () => {
    expect(ordenar('PRECIO_ASC')).toEqual([4, 2, 1, 3])
    expect(ordenar('PRECIO_DESC')).toEqual([1, 4, 2, 3])
  })

  it('solo acepta los órdenes conocidos', () => {
    expect(esOrdenValido('PRECIO_ASC')).toBe(true)
    expect(esOrdenValido('')).toBe(true)
    expect(esOrdenValido('ALFABETICO')).toBe(false)
  })
})
