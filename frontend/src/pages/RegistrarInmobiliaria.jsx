import { useState } from 'react'
import { Aviso, Button, Card, Input } from '../components/ui'
import { useAuth } from '../hooks/useAuth'
import { crearInmobiliaria } from '../services/inmobiliarias'
import {
  INMOBILIARIA_VACIA,
  armarInmobiliariaRequest,
  erroresDelBackend,
  validarInmobiliaria,
} from '../utils/inmobiliaria'

const CAMPOS = Object.keys(INMOBILIARIA_VACIA)

function enfocarPrimerError(errores) {
  const campo = CAMPOS.find((clave) => errores[clave])
  if (campo) document.getElementById(campo)?.focus()
}

function InmobiliariaCreada({ inmobiliaria }) {
  return (
    <Card role="status" className="text-center">
      <div className="mx-auto flex h-12 w-12 items-center justify-center rounded-full bg-green-100 text-green-600">
        <svg aria-hidden="true" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" className="h-6 w-6">
          <path strokeLinecap="round" strokeLinejoin="round" d="m5 13 4 4L19 7" />
        </svg>
      </div>
      <h2 className="mt-4 text-2xl font-bold text-gray-900">¡{inmobiliaria.nombre} ya está registrada!</h2>
      <p className="mt-2 text-sm text-gray-600">
        Ya podés publicar propiedades a nombre de la inmobiliaria. Vamos a revisar los datos para darle el sello de
        “Verificada”.
      </p>
      <div className="mt-6 flex flex-wrap justify-center gap-2">
        <Button variante="secundario" to={`/inmobiliarias/${inmobiliaria.id}`}>
          Ver el perfil
        </Button>
        <Button to="/publicar">Publicar una propiedad</Button>
      </div>
    </Card>
  )
}

function YaTieneInmobiliaria({ id }) {
  return (
    <Card className="text-center">
      <h2 className="text-2xl font-bold text-gray-900">Ya estás en una inmobiliaria</h2>
      <p className="mt-2 text-sm text-gray-600">
        Tu cuenta ya pertenece a una inmobiliaria, así que no se puede registrar otra. Las propiedades que publiques
        salen a su nombre.
      </p>
      <div className="mt-6 flex flex-wrap justify-center gap-2">
        <Button variante="secundario" to={`/inmobiliarias/${id}`}>
          Ver el perfil
        </Button>
        <Button to="/publicar">Publicar una propiedad</Button>
      </div>
    </Card>
  )
}

/**
 * Alta de una inmobiliaria. Consume POST /inmobiliarias: quien la registra queda como su administrador
 * y la inmobiliaria como "sin verificar" hasta que la revise el equipo (panel de admin).
 */
export default function RegistrarInmobiliaria() {
  const { usuario, recargarUsuario } = useAuth()

  const [datos, setDatos] = useState(INMOBILIARIA_VACIA)
  const [errores, setErrores] = useState({})
  const [errorGeneral, setErrorGeneral] = useState(null)
  const [enviando, setEnviando] = useState(false)
  const [creada, setCreada] = useState(null)

  const cambiar = (campo) => (event) => {
    setDatos((anteriores) => ({ ...anteriores, [campo]: event.target.value }))
    setErrores((anteriores) => ({ ...anteriores, [campo]: undefined }))
    setErrorGeneral(null)
  }

  const campo = (clave) => ({ id: clave, value: datos[clave], onChange: cambiar(clave), error: errores[clave] })

  const enviar = async (event) => {
    event.preventDefault()
    const encontrados = validarInmobiliaria(datos)
    setErrores(encontrados)
    setErrorGeneral(null)
    if (Object.keys(encontrados).length > 0) {
      enfocarPrimerError(encontrados)
      return
    }

    setEnviando(true)
    try {
      const inmobiliaria = await crearInmobiliaria(armarInmobiliariaRequest(datos))
      setCreada(inmobiliaria)
      // Para que el resto de la app sepa que ya pertenece a una inmobiliaria; si falla no pasa nada: se ve al recargar
      recargarUsuario().catch(() => {})
    } catch (e) {
      // 401: el cliente HTTP ya cierra la sesión y manda al login (SesionExpirada.jsx)
      const { porCampo, otros } = erroresDelBackend(e.detalles)
      setErrores(porCampo)
      enfocarPrimerError(porCampo)
      if (otros.length > 0) setErrorGeneral(otros.join('. '))
      else if (Object.keys(porCampo).length === 0) setErrorGeneral(e.mensaje || 'No se pudo registrar la inmobiliaria')
    } finally {
      setEnviando(false)
    }
  }

  let contenido
  if (creada) {
    contenido = <InmobiliariaCreada inmobiliaria={creada} />
  } else if (usuario?.inmobiliariaId) {
    contenido = <YaTieneInmobiliaria id={usuario.inmobiliariaId} />
  } else {
    contenido = (
      <Card as="form" onSubmit={enviar} noValidate className="space-y-4">
        <fieldset disabled={enviando} className="space-y-4">
          <Input label="Nombre de la inmobiliaria" autoComplete="organization" {...campo('nombre')} />
          <Input
            label="Email de contacto"
            type="email"
            autoComplete="off"
            ayuda="Es el de la inmobiliaria; puede ser distinto del de tu cuenta."
            {...campo('email')}
          />
          <Input label="Teléfono" opcional type="tel" autoComplete="off" {...campo('telefono')} />
          <Input
            label="Logo"
            opcional
            type="url"
            inputMode="url"
            autoComplete="off"
            placeholder="https://"
            ayuda="El enlace a la imagen de tu logo."
            {...campo('logoUrl')}
          />
        </fieldset>
        {errorGeneral && <Aviso tipo="error">{errorGeneral}</Aviso>}
        <Button type="submit" cargando={enviando} anchoCompleto>
          Registrar inmobiliaria
        </Button>
      </Card>
    )
  }

  return (
    <div className="mx-auto max-w-xl">
      <h1 className="text-[2.25rem] leading-tight font-extrabold tracking-[-0.03em]">Registrar mi inmobiliaria</h1>
      <p className="mt-1 text-sm text-gray-600">
        Con el perfil de tu inmobiliaria publicás propiedades a su nombre, con tu logo, tus reseñas y el sello de
        “Verificada” cuando la revisemos.
      </p>
      <div className="mt-6">{contenido}</div>
    </div>
  )
}
