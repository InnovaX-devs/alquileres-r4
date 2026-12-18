import { useState } from 'react'
import { Button, Card } from './ui'
import { useAuth } from '../hooks/useAuth'
import { useToast } from '../hooks/useToast'
import { activarPublicacion } from '../services/cuenta'

/** Para las cuentas creadas para buscar: ofrece activar la opción de publicar propiedades. */
export default function ActivarPublicacion({ className = '' }) {
  const { recargarUsuario } = useAuth()
  const toast = useToast()
  const [activando, setActivando] = useState(false)

  const activar = async () => {
    setActivando(true)
    try {
      await activarPublicacion()
      await recargarUsuario()
      toast.exito('Listo, ya podés publicar propiedades.')
    } catch (e) {
      toast.error(e)
    } finally {
      setActivando(false)
    }
  }

  return (
    <Card as="section" className={className}>
      <h2 className="text-xl font-bold">Publicar propiedades</h2>
      <p className="mt-2 text-sm text-gray-600">
        Tu cuenta está pensada para buscar. Si querés publicar una propiedad, activá esta opción: después te vamos a
        pedir confirmar tu email y completar tu perfil.
      </p>
      <Button onClick={activar} cargando={activando} className="mt-4">
        Quiero publicar
      </Button>
    </Card>
  )
}
