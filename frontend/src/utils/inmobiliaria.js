// Alta de una inmobiliaria desde la web. Consume POST /inmobiliarias: nombre y email son obligatorios;
// teléfono y logo, opcionales. Quien la crea queda como administrador y la inmobiliaria, sin verificar.

const EMAIL_REGEX = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
const URL_REGEX = /^https?:\/\/\S+$/i

export const INMOBILIARIA_VACIA = { nombre: '', email: '', telefono: '', logoUrl: '' }

// Los mismos máximos que valida el backend (InmobiliariaRequest)
const MAXIMOS = { nombre: 255, email: 255, telefono: 50, logoUrl: 255 }

const texto = (valor) => String(valor ?? '').trim()

/** Errores por campo ({ campo: mensaje }); objeto vacío si está todo bien. */
export function validarInmobiliaria(datos) {
  const errores = {}

  const nombre = texto(datos.nombre)
  if (!nombre) errores.nombre = 'Ingresá el nombre de la inmobiliaria'
  else if (nombre.length > MAXIMOS.nombre) errores.nombre = `Máximo ${MAXIMOS.nombre} caracteres`

  const email = texto(datos.email)
  if (!email) errores.email = 'Ingresá un email de contacto'
  else if (!EMAIL_REGEX.test(email)) errores.email = 'Ingresá un email válido'
  else if (email.length > MAXIMOS.email) errores.email = `Máximo ${MAXIMOS.email} caracteres`

  if (texto(datos.telefono).length > MAXIMOS.telefono) errores.telefono = `Máximo ${MAXIMOS.telefono} caracteres`

  const logoUrl = texto(datos.logoUrl)
  if (logoUrl && !URL_REGEX.test(logoUrl)) errores.logoUrl = 'Ingresá un enlace que empiece con https://'
  else if (logoUrl.length > MAXIMOS.logoUrl) errores.logoUrl = `Máximo ${MAXIMOS.logoUrl} caracteres`

  return errores
}

/** Cuerpo de POST /inmobiliarias: sin espacios sobrantes y con null en lo opcional que quedó vacío. */
export function armarInmobiliariaRequest(datos) {
  return {
    nombre: texto(datos.nombre),
    email: texto(datos.email),
    telefono: texto(datos.telefono) || null,
    logoUrl: texto(datos.logoUrl) || null,
  }
}

/**
 * Los errores de validación del backend llegan como ["campo: mensaje"]: los de un campo del formulario
 * se muestran ahí ({ porCampo }); el resto, juntos arriba ({ otros }).
 */
export function erroresDelBackend(detalles = []) {
  const porCampo = {}
  const otros = []
  for (const detalle of detalles ?? []) {
    const separador = String(detalle).indexOf(': ')
    const campo = separador > 0 ? detalle.slice(0, separador) : null
    if (campo && campo in INMOBILIARIA_VACIA) {
      porCampo[campo] ??= detalle.slice(separador + 2)
    } else {
      otros.push(detalle)
    }
  }
  return { porCampo, otros }
}
