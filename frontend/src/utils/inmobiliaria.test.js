import { describe, expect, it } from 'vitest'
import { INMOBILIARIA_VACIA, armarInmobiliariaRequest, erroresDelBackend, validarInmobiliaria } from './inmobiliaria'

const base = { ...INMOBILIARIA_VACIA, nombre: 'Inmobiliaria Centro', email: 'contacto@centro.com' }

describe('alta de inmobiliaria', () => {
  it('con nombre y email no hay errores; teléfono y logo son opcionales', () => {
    expect(validarInmobiliaria(base)).toEqual({})
  })

  it('el nombre y el email son obligatorios', () => {
    const errores = validarInmobiliaria(INMOBILIARIA_VACIA)
    expect(errores.nombre).toBeTruthy()
    expect(errores.email).toBeTruthy()
    expect(validarInmobiliaria({ ...base, nombre: '   ' }).nombre).toBeTruthy()
  })

  it('valida el formato del email', () => {
    expect(validarInmobiliaria({ ...base, email: 'sin-arroba' }).email).toBe('Ingresá un email válido')
  })

  it('el logo tiene que ser un enlace http(s)', () => {
    expect(validarInmobiliaria({ ...base, logoUrl: 'logo.png' }).logoUrl).toBeTruthy()
    expect(validarInmobiliaria({ ...base, logoUrl: 'https://sitio.com/logo.png' })).toEqual({})
  })

  it('respeta los máximos del backend', () => {
    expect(validarInmobiliaria({ ...base, nombre: 'a'.repeat(256) }).nombre).toBeTruthy()
    expect(validarInmobiliaria({ ...base, telefono: '1'.repeat(51) }).telefono).toBeTruthy()
    expect(validarInmobiliaria({ ...base, telefono: '1'.repeat(50) })).toEqual({})
  })

  it('arma el request sin espacios y con null en lo opcional vacío', () => {
    expect(armarInmobiliariaRequest({ nombre: ' Centro ', email: ' a@b.com ', telefono: '  ', logoUrl: '' })).toEqual({
      nombre: 'Centro',
      email: 'a@b.com',
      telefono: null,
      logoUrl: null,
    })
  })

  it('manda el teléfono y el logo cuando están cargados', () => {
    const request = armarInmobiliariaRequest({ ...base, telefono: '0358 4123456', logoUrl: 'https://sitio.com/l.png' })
    expect(request).toMatchObject({ telefono: '0358 4123456', logoUrl: 'https://sitio.com/l.png' })
  })

  it('separa los errores del backend por campo y el resto', () => {
    const { porCampo, otros } = erroresDelBackend(['email: El email no tiene un formato válido', 'algo raro'])
    expect(porCampo).toEqual({ email: 'El email no tiene un formato válido' })
    expect(otros).toEqual(['algo raro'])
  })

  it('sin detalles no hay errores', () => {
    expect(erroresDelBackend(null)).toEqual({ porCampo: {}, otros: [] })
  })
})
