import { Card, Input, Select, Textarea } from './ui'
import SelectorUbicacion from './SelectorUbicacion'
import BotonesOpcion from './BotonesOpcion'
import { MONEDAS, OPCIONES_AMOBLADO, OPCIONES_IMPUESTOS, OPCIONES_SERVICIOS } from '../utils/formularioPropiedad'
import { GARANTIAS, TIPOS_ALOJAMIENTO, TIPOS_HABITACION, alternarGarantia, esResidencia } from '../utils/alojamiento'
import { hoyISO } from '../utils/disponibilidad'
import { OPERACIONES_PUBLICAR, TIPOS_SOLO_ALQUILER, VENTA } from '../utils/operacion'

export function Seccion({ titulo, children }) {
  return (
    <Card as="fieldset">
      {/* float + clear: así el legend queda adentro de la tarjeta y no cortando el borde */}
      <legend className="float-left w-full font-display text-xl font-bold tracking-tight text-gray-900">{titulo}</legend>
      <div className="clear-both space-y-4 pt-4">{children}</div>
    </Card>
  )
}

/**
 * Campos del formulario de una propiedad (todo menos las fotos). Lo usan publicar (#76) y editar.
 *
 * @param {object}   props.datos        valores del formulario (ver PROPIEDAD_VACIA)
 * @param {object}   props.errores      { campo: mensaje }
 * @param {Function} props.onCambiar    recibe (campo, valor)
 * @param {{latitud, longitud} | null} props.ubicacion
 * @param {Function} props.onCambiarUbicacion
 * @param {boolean}  [props.ubicacionGuardada]  al editar: la ubicación ya la confirmó quien publicó
 */
export default function CamposPropiedad({ datos, errores, onCambiar, ubicacion, onCambiarUbicacion, ubicacionGuardada = false }) {
  // Props comunes de cada campo
  const campo = (clave) => ({
    id: clave,
    value: datos[clave],
    onChange: (event) => onCambiar(clave, event.target.value),
    error: errores[clave],
  })

  // En una venta no se muestran los datos propios del alquiler (expensas y amoblado sí aplican)
  const venta = datos.tipoOperacion === VENTA
  const tiposAlojamiento = venta ? TIPOS_ALOJAMIENTO.filter((t) => !TIPOS_SOLO_ALQUILER.includes(t.valor)) : TIPOS_ALOJAMIENTO

  const elegirOperacion = (operacion) => {
    onCambiar('tipoOperacion', operacion)
    // Residencias, pensiones y habitaciones compartidas solo se alquilan
    if (operacion === VENTA && TIPOS_SOLO_ALQUILER.includes(datos.tipoAlojamiento)) onCambiar('tipoAlojamiento', '')
  }

  return (
    <>
      <Seccion titulo="¿Qué querés hacer?">
        <BotonesOpcion
          id="tipoOperacion"
          label="Operación"
          opciones={OPERACIONES_PUBLICAR}
          valor={datos.tipoOperacion}
          onCambiar={elegirOperacion}
          error={errores.tipoOperacion}
        />
      </Seccion>

      <Seccion titulo="Datos principales">
        <Input label="Título" placeholder="Ej: Departamento 2 ambientes con balcón" {...campo('titulo')} />
        <Textarea
          label="Descripción"
          opcional
          placeholder="Contá cómo es la propiedad, qué tiene cerca, estado, etc."
          {...campo('descripcion')}
        />
      </Seccion>

      <Seccion titulo="Precio">
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <Input
            label={venta ? 'Precio de venta' : 'Precio mensual'}
            type="number"
            inputMode="decimal"
            min="0"
            step="0.01"
            placeholder="Ej: 350000"
            {...campo('precio')}
          />
          <Select label="Moneda" opciones={MONEDAS} {...campo('moneda')} />
          <Input
            label="Expensas"
            opcional
            type="number"
            inputMode="decimal"
            min="0"
            step="0.01"
            placeholder="En la misma moneda del precio"
            {...campo('expensas')}
          />
          {!venta && (
            <>
              <Select
                label="¿El precio incluye impuestos?"
                opcional
                opciones={OPCIONES_IMPUESTOS}
                {...campo('incluyeImpuestos')}
              />
              <Input
                label="Actualización del precio (meses)"
                opcional
                type="number"
                inputMode="numeric"
                min="1"
                step="1"
                placeholder="Ej: 3"
                {...campo('plazoActualizacionMeses')}
              />
            </>
          )}
        </div>
      </Seccion>

      <Seccion titulo="Ubicación">
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
          <div className="sm:col-span-2">
            <Input label="Calle" autoComplete="address-line1" placeholder="Ej: Sobremonte" {...campo('calle')} />
          </div>
          <Input label="Altura" placeholder="Ej: 1234" {...campo('altura')} />
          <Input label="Piso / depto" opcional placeholder="Ej: 5B" {...campo('piso')} />
        </div>
        <SelectorUbicacion
          calle={datos.calle}
          altura={datos.altura}
          ubicacion={ubicacion}
          onCambiar={onCambiarUbicacion}
          guardada={ubicacionGuardada}
        />
      </Seccion>

      <Seccion titulo="Características">
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <Input
            label="Habitaciones"
            opcional
            type="number"
            inputMode="numeric"
            min="0"
            step="1"
            placeholder="0 = monoambiente"
            {...campo('habitaciones')}
          />
          <Input
            label="Metros cuadrados"
            opcional
            type="number"
            inputMode="numeric"
            min="1"
            step="1"
            placeholder="Ej: 45"
            {...campo('metrosCuadrados')}
          />
          <div>
            <Input
              label="Disponible desde"
              opcional
              type="date"
              min={hoyISO()}
              ayuda="Si ya se puede entrar, dejalo vacío."
              {...campo('disponibleDesde')}
            />
            {datos.disponibleDesde && (
              <button
                type="button"
                onClick={() => onCambiar('disponibleDesde', '')}
                className="mt-1 rounded px-1 text-sm font-bold text-gray-600 underline decoration-sol-400 decoration-2 underline-offset-4 hover:text-gray-900 focus:outline-none focus-visible:ring-3 focus-visible:ring-rio-600"
              >
                Ya disponible
              </button>
            )}
          </div>
        </div>
        {!venta && (
          <Textarea
            label="Requisitos de ingreso"
            opcional
            placeholder="Ej: garantía propietaria, recibo de sueldo, depósito"
            {...campo('requisitosIngreso')}
          />
        )}
      </Seccion>

      {/* Datos para estudiantes (#148). Todos opcionales. */}
      <Seccion titulo={venta ? 'Tipo de propiedad' : 'Tipo de alojamiento'}>
        <BotonesOpcion
          id="tipoAlojamiento"
          label="Tipo"
          opcional
          opciones={tiposAlojamiento}
          valor={datos.tipoAlojamiento}
          // Tocar el que ya está elegido lo deselecciona
          onCambiar={(tipo) => onCambiar('tipoAlojamiento', datos.tipoAlojamiento === tipo ? '' : tipo)}
          error={errores.tipoAlojamiento}
        />
        {/* Solo residencias (#149) */}
        {!venta && esResidencia(datos) && (
          <>
            <div className="sm:w-1/2 sm:pr-2">
              <Input
                label="Plazas disponibles"
                opcional
                type="number"
                inputMode="numeric"
                min="0"
                step="1"
                placeholder="Ej: 4"
                ayuda="Con 0 plazas deja de aparecer en el listado."
                {...campo('plazasDisponibles')}
              />
            </div>
            <BotonesOpcion
              id="tipoHabitacion"
              label="Habitaciones"
              opcional
              opciones={TIPOS_HABITACION}
              valor={datos.tipoHabitacion}
              onCambiar={(tipo) => onCambiar('tipoHabitacion', datos.tipoHabitacion === tipo ? '' : tipo)}
              error={errores.tipoHabitacion}
            />
            <Textarea
              label="Qué incluye"
              opcional
              placeholder="Ej: desayuno y cena, limpieza, wifi"
              {...campo('incluye')}
            />
            <Textarea
              label="Reglas de convivencia"
              opcional
              placeholder="Ej: horarios, visitas, mascotas"
              {...campo('reglas')}
            />
          </>
        )}
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
          <Select label="¿Está amoblada?" opcional opciones={OPCIONES_AMOBLADO} {...campo('amoblado')} />
          {!venta && (
            <Select
              label="¿El precio incluye servicios?"
              opcional
              opciones={OPCIONES_SERVICIOS}
              ayuda="Luz, agua, gas, internet."
              {...campo('serviciosIncluidos')}
            />
          )}
        </div>
        {!venta && (
          <>
            <BotonesOpcion
              id="garantiasAceptadas"
              label="Garantías que aceptás"
              opcional
              multiple
              opciones={GARANTIAS}
              valor={datos.garantiasAceptadas}
              onCambiar={(garantia) => onCambiar('garantiasAceptadas', alternarGarantia(datos.garantiasAceptadas, garantia))}
              error={errores.garantiasAceptadas}
            />
            <div className="sm:w-1/2 sm:pr-2">
              <Input
                label="Contrato mínimo (meses)"
                opcional
                type="number"
                inputMode="numeric"
                min="1"
                step="1"
                placeholder="Ej: 12"
                {...campo('contratoMinimoMeses')}
              />
            </div>
          </>
        )}
      </Seccion>
    </>
  )
}
