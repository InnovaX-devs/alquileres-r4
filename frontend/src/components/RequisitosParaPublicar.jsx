import BotonReenviarConfirmacion from './BotonReenviarConfirmacion'
import { Button, Card } from './ui'
import { datosFaltantesParaVerificar, unirConY } from '../utils/perfil'

/** Publicar exige una cuenta verificada: email confirmado y perfil completo. Explica qué falta. */
export default function RequisitosParaPublicar({ usuario }) {
  const faltantes = datosFaltantesParaVerificar(usuario)
  const sinConfirmar = !usuario?.emailVerificado

  return (
    <div className="mx-auto max-w-xl">
      <h1 className="text-[2.25rem] leading-tight font-extrabold tracking-[-0.03em]">Publicar propiedad</h1>
      <Card className="mt-6">
        <h2 className="text-xl font-bold text-gray-900">Primero verificá tu cuenta</h2>
        <p className="mt-2 text-sm text-gray-600">
          Para publicar necesitamos confirmar tu email y tener tus datos completos. Así quienes buscan saben que del otro
          lado hay una persona real.
        </p>
        <ul className="mt-4 space-y-4 text-sm text-gray-800">
          {sinConfirmar && (
            <li>
              Confirmá tu email{usuario?.email ? <strong> ({usuario.email})</strong> : null}: te mandamos un enlace al
              registrarte.
              <BotonReenviarConfirmacion email={usuario?.email} variante="secundario" className="mt-2" />
            </li>
          )}
          {faltantes.length > 0 && (
            <li>
              Completá tu perfil. Te falta: <strong>{unirConY(faltantes)}</strong>.
            </li>
          )}
        </ul>
        <Button to="/perfil" className="mt-6">
          Ir a mi perfil
        </Button>
      </Card>
    </div>
  )
}
