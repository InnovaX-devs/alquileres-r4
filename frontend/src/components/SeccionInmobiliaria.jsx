import { Button, Card } from './ui'

const ROLES = { ADMINISTRADOR: 'administrador', AGENTE: 'agente' }

/** Perfil: ofrece registrar una inmobiliaria, o lleva a la propia si ya pertenece a una. */
export default function SeccionInmobiliaria({ usuario }) {
  const rol = ROLES[usuario.rolInmobiliaria]

  return (
    <Card as="section" className="mt-6">
      <h2 className="text-xl font-bold">Inmobiliaria</h2>
      {usuario.inmobiliariaId ? (
        <>
          <p className="mt-2 text-sm text-gray-600">
            Pertenecés a una inmobiliaria{rol ? ` como ${rol}` : ''}: las propiedades que publiques salen a su nombre.
          </p>
          <Button variante="secundario" to={`/inmobiliarias/${usuario.inmobiliariaId}`} className="mt-4">
            Ver el perfil de la inmobiliaria
          </Button>
        </>
      ) : (
        <>
          <p className="mt-2 text-sm text-gray-600">
            ¿Trabajás en una inmobiliaria? Registrala para publicar a su nombre, con su logo y el sello de “Verificada”.
          </p>
          <Button variante="secundario" to="/inmobiliarias/nueva" className="mt-4">
            Registrar mi inmobiliaria
          </Button>
        </>
      )}
    </Card>
  )
}
