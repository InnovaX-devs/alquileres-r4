import { describe, expect, it } from 'vitest'
import { alternarEnLista, combinarResultados, consultasEstudiantes, destacadosEstudiante, hayFiltrosEstudiantes } from './estudiantes'

describe('sección Estudiantes', () => {
  it('sin tipo elegido hace dos consultas con los demás filtros', () => {
    const consultas = consultasEstudiantes({ precioMax: '300000', tipoAlojamiento: '' })
    expect(consultas).toHaveLength(2)
    expect(consultas[0].filtros.tipoAlojamiento).toBe('RESIDENCIA,HABITACION_COMPARTIDA,PENSION')
    expect(consultas[1]).toMatchObject({ filtros: { tipoAlojamiento: 'DEPARTAMENTO', precioMax: '300000' }, soloHastaUnaHabitacion: true })
  })

  it('con tipo elegido hace una sola, sin límite de habitaciones', () => {
    expect(consultasEstudiantes({ tipoAlojamiento: 'DEPARTAMENTO' })).toEqual([
      { filtros: { tipoAlojamiento: 'DEPARTAMENTO', tipoOperacion: 'ALQUILER' }, soloHastaUnaHabitacion: false },
    ])
  })

  const consultas = consultasEstudiantes({})
  const resultados = [
    [{ id: 3, precio: 200 }, { id: 9, precio: 100 }],
    [{ id: 5, habitaciones: 1, precio: 300 }, { id: 7, habitaciones: 2 }, { id: 8, habitaciones: null }, { id: 9, habitaciones: 1, precio: 100 }],
  ]

  it('solo busca alquileres', () => {
    for (const consulta of consultasEstudiantes({ tipoOperacion: 'VENTA' })) expect(consulta.filtros.tipoOperacion).toBe('ALQUILER')
  })

  it('combina: departamentos de hasta 1 habitación, sin repetidas, más nuevas primero', () => {
    expect(combinarResultados(consultas, resultados).map((p) => p.id)).toEqual([9, 5, 3])
  })

  it('combina respetando el orden por precio', () => {
    expect(combinarResultados(consultas, resultados, 'PRECIO_ASC').map((p) => p.id)).toEqual([9, 3, 5])
    expect(combinarResultados(consultas, resultados, 'PRECIO_DESC').map((p) => p.id)).toEqual([5, 3, 9])
  })

  it('destaca tipo, garantía y servicios', () => {
    expect(destacadosEstudiante({ tipoAlojamiento: 'RESIDENCIA', garantiasAceptadas: ['RECIBO_SUELDO', 'SEGURO_CAUCION'], serviciosIncluidos: true })).toEqual([
      'Residencia',
      'Acepta seguro de caución o recibo de sueldo',
      'Servicios incluidos',
    ])
    expect(destacadosEstudiante({ garantiasAceptadas: ['PROPIETARIA', 'SEGURO_CAUCION', 'RECIBO_SUELDO'] })).toEqual(['Acepta 3 garantías'])
    expect(destacadosEstudiante({ garantiasAceptadas: ['SIN_GARANTIA'], serviciosIncluidos: false })).toEqual(['Sin garantía'])
  })

  it('listas separadas por coma', () => {
    expect(alternarEnLista('RESIDENCIA', 'PENSION')).toBe('RESIDENCIA,PENSION')
    expect(alternarEnLista('RESIDENCIA,PENSION', 'RESIDENCIA')).toBe('PENSION')
    expect(hayFiltrosEstudiantes({ amoblado: 'true' })).toBe(true)
  })
})
