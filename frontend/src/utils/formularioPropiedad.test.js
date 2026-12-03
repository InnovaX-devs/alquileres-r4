import { describe, expect, it } from 'vitest'
import { PROPIEDAD_VACIA, armarPropiedadRequest, datosDesdePropiedad, erroresDelBackend, validarPropiedad } from './formularioPropiedad'

const base = { ...PROPIEDAD_VACIA, titulo: 'Depto', precio: '100000', moneda: 'ARS', calle: 'Sobremonte', altura: '845' }

describe('formulario de publicar', () => {
  it('con lo obligatorio completo no hay errores', () => {
    expect(Object.values(validarPropiedad(base)).filter(Boolean)).toEqual([])
  })

  it('valida el contrato mínimo y las garantías', () => {
    expect(validarPropiedad({ ...base, contratoMinimoMeses: '0' }).contratoMinimoMeses).toBeTruthy()
    expect(validarPropiedad({ ...base, garantiasAceptadas: ['SIN_GARANTIA', 'PROPIETARIA'] }).garantiasAceptadas).toBeTruthy()
  })

  it('los datos de alojamiento vacíos se mandan como null', () => {
    const request = armarPropiedadRequest(base)
    expect(request).toMatchObject({ tipoAlojamiento: null, amoblado: null, serviciosIncluidos: null, contratoMinimoMeses: null })
    expect(request.garantiasAceptadas).toEqual([])
  })

  it('ida y vuelta: lo que se manda se vuelve a cargar igual al editar', () => {
    const datos = { ...base, tipoAlojamiento: 'PENSION', amoblado: 'si', serviciosIncluidos: 'no', garantiasAceptadas: ['SEGURO_CAUCION'], contratoMinimoMeses: '12' }
    const request = armarPropiedadRequest(datos)
    expect(request).toMatchObject({ amoblado: true, serviciosIncluidos: false, contratoMinimoMeses: 12 })
    const vuelta = datosDesdePropiedad({ ...request, incluyeImpuestos: null })
    expect(vuelta).toMatchObject({ tipoAlojamiento: 'PENSION', amoblado: 'si', serviciosIncluidos: 'no', garantiasAceptadas: ['SEGURO_CAUCION'], contratoMinimoMeses: '12' })
  })

  it('reparte los errores del back por campo', () => {
    const { porCampo, otros } = erroresDelBackend(['garantiasValidas: no combina', 'contratoMinimoMeses: mínimo 1', 'algo raro'])
    expect(porCampo).toMatchObject({ garantiasAceptadas: 'no combina', contratoMinimoMeses: 'mínimo 1' })
    expect(otros).toHaveLength(1)
  })
})
