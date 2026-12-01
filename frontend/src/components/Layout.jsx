import { Outlet } from 'react-router-dom'
import Navbar from './Navbar'
import Footer from './Footer'
import SesionExpirada from './SesionExpirada'
import BarraComparar from './BarraComparar'
import { useBarraCompararVisible } from '../hooks/useBarraCompararVisible'

export default function Layout() {
  // Con la barra de comparar (#152) se deja lugar abajo para que no tape el final de la página
  const conBarra = useBarraCompararVisible()
  return (
    // overflow-x-clip: nada provoca scroll horizontal en celulares
    <div className="flex min-h-screen flex-col overflow-x-clip">
      <SesionExpirada />
      <Navbar />
      <main className="flex-1 max-w-6xl w-full mx-auto px-4 py-8">
        <Outlet />
      </main>
      <Footer />
      {conBarra && <div aria-hidden="true" className="h-24 shrink-0" />}
      <BarraComparar />
    </div>
  )
}