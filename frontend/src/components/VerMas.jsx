import { Button } from './ui'

/** Botón al pie del listado: "Ver más (quedan N)". */
export default function VerMas({ restantes, onVerMas }) {
  if (restantes <= 0) return null
  return (
    <div className="mt-10 flex justify-center">
      <Button variante="secundario" onClick={onVerMas}>
        Ver más ({restantes === 1 ? 'queda 1' : `quedan ${restantes}`})
      </Button>
    </div>
  )
}
