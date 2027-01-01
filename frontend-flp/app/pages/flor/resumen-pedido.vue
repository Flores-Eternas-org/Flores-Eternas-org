<template>
    <div class="w-full">
      <h2 class="text-[#7A4E2D] text-2xl font-radley mb-8 text-center">Resumen de tu ramo personalizado</h2>

    <div class="bg-white rounded-2xl shadow-lg p-8 w-full max-w-lg mx-auto">
      <div class="space-y-4 mb-6">
        <div v-for="(item, idx) in store.floresSeleccionadas" :key="idx"
          class="flex items-center justify-between py-3 border-b border-[#FFEDE3] last:border-0"
        >
          <div class="flex items-center gap-3">
            <Icon :icon="item.tipoFlor.icono || 'mdi:flower-tulip-outline'" class="text-3xl" :style="item.tipoFlor.iconoColor ? { color: item.tipoFlor.iconoColor } : {}" />
            <div>
              <p class="text-[#7A4E2D] font-radley">{{ item.tipoFlor.descripcionFlor }}</p>
              <p class="text-xs text-gray-500">
                {{ item.colorFlor?.descripcionColor || 'Sin color' }} × {{ item.cantidad }}
              </p>
            </div>
          </div>
          <p class="text-[#7A4E2D] font-lora">
            ${{ formatoPrecio(store.precioFlor(item.tipoFlor, item.cantidad)) }}
          </p>
        </div>
      </div>

      <div v-if="store.adiciones.length > 0" class="mb-6">
        <p class="text-gray-500 text-sm mb-2">Adiciones</p>
        <div v-for="adicion in store.adiciones" :key="adicion.id"
          class="flex justify-between text-[#7A4E2D]"
        >
          <span>{{ adicion.nombre }} x{{ adicion.cantidad }}</span>
          <span class="font-lora">${{ formatoPrecio(store.precioAdicion(adicion) * adicion.cantidad) }}</span>
        </div>
      </div>

      <div class="border-t border-[#FFEDE3] pt-4 mb-6">
            <div class="space-y-1 text-sm text-[#7A4E2D] mb-3">
              <div class="flex justify-between">
                <span>Subtotal</span>
                <span>${{ formatoPrecio(totalGeneral) }}</span>
              </div>
              <div v-if="descuentoPorcentaje > 0" class="flex justify-between text-green-700">
                <span>Descuento ({{ descuentoPorcentaje }}%)</span>
                <span>-${{ formatoPrecio(descuentoMonto) }}</span>
              </div>
              <div class="flex justify-between">
                <span>Domicilio</span>
                <span v-if="form.modoEntrega === 'retiro'">Retiro en local</span>
                <span v-else-if="domicilioGratis">Gratis</span>
                <span v-else-if="zonaSeleccionada">${{ formatoPrecio(costoEnvio) }}</span>
                <span v-else class="text-[#7A4E2D]/50">Selecciona tu barrio</span>
              </div>
            </div>
            <div class="flex justify-between text-lg font-lora text-[#7A4E2D]">
              <span>Total</span>
              <span>${{ formatoPrecio(totalFinal) }}</span>
            </div>
            <div class="mt-3">
              <label class="block text-sm text-[#7A4E2D] font-medium mb-2">Tipo de pago</label>
              <div class="flex flex-col sm:flex-row gap-4">
                <label class="flex items-center gap-2 cursor-pointer">
                  <input type="radio" v-model="pagoCompleto" :value="false" class="accent-[#7A4E2D]" />
                  <span class="text-sm text-[#7A4E2D]">Pagar 50% inicial (${{ formatoPrecio(totalFinal * 0.5) }})</span>
                </label>
                <label class="flex items-center gap-2 cursor-pointer">
                  <input type="radio" v-model="pagoCompleto" :value="true" class="accent-[#7A4E2D]" />
                  <span class="text-sm text-[#7A4E2D]">Pagar 100% (${{ formatoPrecio(totalFinal) }})</span>
                </label>
              </div>
            </div>
          </div>

          <div class="space-y-4 mb-6">
            <div>
              <label class="block text-sm text-[#7A4E2D] font-medium mb-1">Nombre completo</label>
              <input v-model="form.nombre" @input="filtrarNombre" type="text" class="w-full border-2 border-[#FFEDE3] rounded-lg px-3 py-2 text-sm text-[#7A4E2D] focus:outline-none focus:border-[#7A4E2D]" placeholder="Tu nombre" />
            </div>
            <div>
              <label class="block text-sm text-[#7A4E2D] font-medium mb-1">Email</label>
              <input v-model="form.email" type="email" class="w-full border-2 border-[#FFEDE3] rounded-lg px-3 py-2 text-sm text-[#7A4E2D] focus:outline-none focus:border-[#7A4E2D]" placeholder="correo@ejemplo.com" />
            </div>
            <div>
              <label class="block text-sm text-[#7A4E2D] font-medium mb-1">Modo de entrega</label>
              <div class="flex flex-col sm:flex-row gap-3">
                <label class="flex items-center gap-2 cursor-pointer">
                  <input type="radio" v-model="form.modoEntrega" value="domicilio" class="accent-[#7A4E2D]" />
                  <span class="text-sm text-[#7A4E2D]">A domicilio</span>
                </label>
                <label class="flex items-center gap-2 cursor-pointer">
                  <input type="radio" v-model="form.modoEntrega" value="retiro" class="accent-[#7A4E2D]" />
                  <span class="text-sm text-[#7A4E2D]">Retiro en local</span>
                </label>
              </div>
            </div>
            <div v-if="form.modoEntrega === 'domicilio'">
              <label class="block text-sm text-[#7A4E2D] font-medium mb-1">Dirección de entrega</label>
              <input v-model="form.direccion" type="text" class="w-full border-2 border-[#FFEDE3] rounded-lg px-3 py-2 text-sm text-[#7A4E2D] focus:outline-none focus:border-[#7A4E2D]" placeholder="Dirección" />
            </div>
            <div>
              <label class="block text-sm text-[#7A4E2D] font-medium mb-1">Teléfono de contacto</label>
              <input v-model="form.telefono" type="tel" class="w-full border-2 border-[#FFEDE3] rounded-lg px-3 py-2 text-sm text-[#7A4E2D] focus:outline-none focus:border-[#7A4E2D]" placeholder="+57 3001234567" />
            </div>
            <template v-if="form.modoEntrega === 'domicilio'">
              <div>
                <label class="block text-sm text-[#7A4E2D] font-medium mb-1">Ciudad</label>
                <input :value="'Palmira, Valle del Cauca'" disabled
                  class="w-full border-2 border-[#FFEDE3] rounded-lg px-3 py-2 text-sm text-[#7A4E2D] bg-gray-50" />
                <p class="text-xs text-[#7A4E2D]/60 mt-1">Por el momento solo entregamos a domicilio en Palmira.</p>
              </div>
              <div>
                <label class="block text-sm text-[#7A4E2D] font-medium mb-1">Barrio</label>
                <select v-model="form.barrio"
                  class="w-full border-2 border-[#FFEDE3] rounded-lg px-3 py-2 text-sm text-[#7A4E2D] focus:outline-none focus:border-[#7A4E2D]">
                  <option value="" disabled>Selecciona tu barrio</option>
                  <option v-for="z in zonas" :key="z.id ?? z.barrio" :value="z.barrio">
                    {{ z.barrio }} — ${{ formatoPrecio(z.precioDomicilio) }}
                  </option>
                </select>
              </div>
            </template>
            <div v-if="form.modoEntrega === 'retiro'">
              <label class="block text-sm text-[#7A4E2D] font-medium mb-1">Local de retiro</label>
              <select v-model="form.localSeleccionadoId"
                class="w-full border-2 border-[#FFEDE3] rounded-lg px-3 py-2 text-sm text-[#7A4E2D] focus:outline-none focus:border-[#7A4E2D]">
                <option value="" disabled>Selecciona un local</option>
                <option v-for="local in locales" :key="local.id" :value="local.id">{{ local.nombreLocal }} — {{ local.direccion }}</option>
              </select>
            </div>
            <div>
              <label class="block text-sm text-[#7A4E2D] font-medium mb-1">Fecha de entrega</label>
              <input v-model="form.fechaEntrega" type="date" :min="minFechaStr" class="w-full border-2 border-[#FFEDE3] rounded-lg px-3 py-2 text-sm text-[#7A4E2D] focus:outline-none focus:border-[#7A4E2D]" />
              <p class="text-xs text-red-600 font-medium mt-1">* La fecha de entrega debe ser al menos 5 días hábiles después de hoy</p>
            </div>
          </div>

          <label class="flex items-start gap-2.5 rounded-lg border-2 border-[#FFEDE3] px-3 py-3 mb-4 cursor-pointer">
            <input v-model="form.aceptaDatos" type="checkbox" class="mt-0.5 accent-[#7A4E2D]" />
            <span class="text-xs text-[#7A4E2D]/80 leading-relaxed">
              Autorizo a Flores Eternas LP el tratamiento de mis datos personales conforme a la
              <NuxtLink to="/legal/politica-de-privacidad" target="_blank" class="underline font-medium">Política de Privacidad y Tratamiento de Datos</NuxtLink>
              y los
              <NuxtLink to="/legal/terminos-y-condiciones" target="_blank" class="underline font-medium">Términos y Condiciones</NuxtLink>.
            </span>
          </label>

          <!-- Modal error -->
          <div v-if="showError" class="fixed inset-0 z-50 flex items-center justify-center bg-black/40" @click.self="showError = false">
            <div class="bg-white rounded-xl p-6 max-w-sm mx-4 shadow-xl">
              <div class="flex items-center gap-3 mb-3">
                <div class="w-10 h-10 rounded-full bg-red-100 flex items-center justify-center flex-shrink-0">
                  <Icon icon="mdi:alert-circle" class="text-xl text-red-500" />
                </div>
                <p class="text-lg font-semibold text-[#7A4E2D]">Error</p>
              </div>
              <p class="text-[#7A4E2D]/80 mb-4 whitespace-pre-line">{{ errorMsg }}</p>
              <button @click="showError = false" class="w-full bg-[#7A4E2D] text-white px-4 py-2.5 rounded-lg text-sm font-medium hover:bg-[#5E3A1F] transition">
                Aceptar
              </button>
            </div>
          </div>

          <div class="flex flex-col sm:flex-row gap-4 justify-center mt-8">
            <button
              @click="router.push('/flor/SeleccionFlor')"
              class="bg-[#FFEDE3] text-[#7A4E2D] font-radley px-6 py-3 rounded-full hover:bg-[#FFDCC8] transition"
            >
              Volver
            </button>
            <button
              @click="pagarAhora"
              :disabled="pagando || !formValido || !ventasActivas"
              class="bg-[#7A4E2D] text-white font-radley px-8 py-3 rounded-full hover:bg-[#5E3A1F] transition flex items-center gap-2 disabled:opacity-50"
            >
              <Icon :icon="ventasActivas ? 'mdi:credit-card-outline' : 'mdi:pause-circle-outline'" class="text-lg" />
              {{ !ventasActivas ? 'Ventas pausadas temporalmente' : pagando ? 'Procesando...' : pagoCompleto ? 'Pagar total' : 'Pagar 50%' }}
            </button>
          </div>
        </div>
    </div>
</template>

<script setup>
definePageMeta({ layout: 'flor' })
import { computed, reactive, ref, onMounted } from 'vue'
import { localService } from '~/services/local.service'
import { promocionService } from '~/services/promocion.service'

function sumarDiasHabiles(desde, dias) {
  const fecha = new Date(desde)
  let agregados = 0
  while (agregados < dias) {
    fecha.setDate(fecha.getDate() + 1)
    const dia = fecha.getDay()
    if (dia !== 0 && dia !== 6) agregados++
  }
  return fecha.toISOString().split('T')[0]
}
const minFechaStr = computed(() => sumarDiasHabiles(new Date(), 5))
import { useRamoPersonalizadoStore } from '~/stores/ramoPersonalizado'
import { apiClient, ApiError } from '~/services/api-client'
import { etiquetaUnidad } from '~/models/inventario.model'
import { formatoPrecio } from '~/utils/formatters'
import { useToast } from '~/composables/useToast'
import { useTiendaEstado } from '~/composables/useTiendaEstado'

const { ventasActivas } = useTiendaEstado()
const store = useRamoPersonalizadoStore()
const router = useRouter()
const toast = useToast()

if (store.floresSeleccionadas.length === 0) {
  router.replace('/flor/SeleccionFlor')
}

/**
 * Datos de envio del pedido. En modo retiro, el cliente solo elige un local
 * y la direccion/ciudad/region del local se inyectan al pagar.
 *
 * @author santiago (sesion 05/08/2026 - retiro en local)
 */
const form = reactive({
  nombre: '',
  email: '',
  direccion: '',
  telefono: '',
  ciudad: 'Palmira',
  region: 'Valle del Cauca',
  fechaEntrega: '',
  modoEntrega: 'domicilio',
  localSeleccionadoId: null,
  barrio: '',
  aceptaDatos: false,
})
const pagoCompleto = ref(false)
const pagando = ref(false)
const errorMsg = ref('')
const showError = ref(false)

const locales = ref([])
const zonas = ref([])
const promociones = ref({ descuento: null, domicilioGratis: null })

onMounted(async () => {
  try {
    locales.value = await localService.listarActivos()
  } catch {
    locales.value = []
  }
  try {
    const [promo, z] = await Promise.all([
      promocionService.vigentes(),
      promocionService.zonasActivas('Palmira'),
    ])
    promociones.value = promo ?? { descuento: null, domicilioGratis: null }
    zonas.value = z ?? []
  } catch {
    zonas.value = []
  }
})

const descuentoPorcentaje = computed(() => Number(promociones.value?.descuento?.porcentaje ?? 0))
const descuentoMonto = computed(() => descuentoPorcentaje.value
  ? Math.round((totalGeneral.value * descuentoPorcentaje.value) / 100)
  : 0)
const domicilioGratis = computed(() => !!promociones.value?.domicilioGratis)
const zonaSeleccionada = computed(() => zonas.value.find(z => z.barrio === form.barrio) ?? null)
const costoEnvio = computed(() => {
  if (form.modoEntrega !== 'domicilio') return 0
  if (domicilioGratis.value) return 0
  return zonaSeleccionada.value?.precioDomicilio ?? 0
})
const totalFinal = computed(() => Math.max(0, totalGeneral.value - descuentoMonto.value + costoEnvio.value))

const formValido = computed(() =>
  form.nombre.trim() && form.email.trim() && form.telefono.trim()
  && form.fechaEntrega && form.aceptaDatos
  && (form.modoEntrega === 'retiro'
    ? !!form.localSeleccionadoId
    : (form.direccion.trim() && !!form.barrio))
)

const subtotalFlores = computed(() =>
  store.floresSeleccionadas.reduce((sum, f) => sum + store.precioFlor(f.tipoFlor, f.cantidad), 0)
)

const totalAdiciones = computed(() =>
  store.adiciones.reduce((acc, a) => acc + store.precioAdicion(a) * a.cantidad, 0)
)

const totalGeneral = computed(() =>
  subtotalFlores.value + totalAdiciones.value
)

const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/
const telefonoRegex = /^[0-9+\s\-()]{7,15}$/
const nombreRegex = /^[a-zA-ZáéíóúÁÉÍÓÚñÑ\s]+$/

/**
 * Normaliza el teléfono agregando el prefijo nacional +57 por defecto cuando
 * el número es local de 10 dígitos (Colombia).
 *
 * @author santiago
 */
function normalizarTelefono(tel) {
  if (!tel) return tel
  const digitos = tel.replace(/\D/g, '')
  if (digitos.startsWith('57') && digitos.length === 12) return '+57 ' + digitos.slice(2)
  if (digitos.length === 10) return '+57 ' + digitos
  return tel.trim()
}

const validarFormulario = () => {
  if (!nombreRegex.test(form.nombre)) {
    toast.error('Nombre solo admite letras y espacios')
    return false
  }
  if (!emailRegex.test(form.email)) {
    toast.error('Email inválido')
    return false
  }
  if (form.modoEntrega === 'retiro') {
    if (!form.localSeleccionadoId) {
      toast.error('Selecciona un local de retiro')
      return false
    }
    if (!telefonoRegex.test(form.telefono)) {
      toast.error('Teléfono no válido')
      return false
    }
    if (!form.fechaEntrega) {
      toast.error('Fecha de entrega obligatoria')
      return false
    }
    if (form.fechaEntrega < minFechaStr.value) {
      toast.error('La fecha de entrega debe ser al menos 5 días hábiles después de hoy')
      return false
    }
    if (!form.aceptaDatos) {
      toast.error('Debes autorizar el tratamiento de tus datos personales')
      return false
    }
    return true
  }
  if (!telefonoRegex.test(form.telefono)) {
    toast.error('Teléfono no válido')
    return false
  }
  if (!form.direccion.trim()) {
    toast.error('Dirección obligatoria')
    return false
  }
  if (!form.barrio || !zonaSeleccionada.value) {
    toast.error('Selecciona un barrio de Palmira para el domicilio')
    return false
  }
  if (!form.aceptaDatos) {
    toast.error('Debes autorizar el tratamiento de tus datos personales')
    return false
  }
  if (!form.fechaEntrega) {
    toast.error('Fecha de entrega obligatoria')
    return false
  }
  if (form.fechaEntrega < minFechaStr.value) {
    toast.error('La fecha de entrega debe ser al menos 5 días hábiles después de hoy')
    return false
  }
  return true
}

const filtrarNombre = (event) => {
  const input = event.target
  input.value = input.value.replace(/[^a-zA-ZáéíóúÁÉÍÓÚñÑ\s]/g, '')
  form.nombre = input.value
}

function formatearConflictos(detalles) {
  return (detalles || []).map(d => {
    const etiqueta = d.recurso === 'INSUMO' ? 'Insumo' : 'Producto'
    const unidad = d.unidadMedida ? ` ${etiquetaUnidad(d.unidadMedida).toLowerCase()}` : ''
    return `${etiqueta} ${d.nombre}: solicitaste ${d.solicitado}${unidad}, disponible ${d.disponible}${unidad}`
  }).join('\n')
}

async function pagarAhora() {
  if (!ventasActivas.value) {
    errorMsg.value = 'Las ventas están pausadas temporalmente. Intenta nuevamente más tarde.'
    showError.value = true
    return
  }
  if (!validarFormulario()) return
  pagando.value = true
  errorMsg.value = ''

  const esRetiro = form.modoEntrega === 'retiro'
  const local = esRetiro
    ? locales.value.find(l => l.id === form.localSeleccionadoId) || null
    : null
  const direccionEntrega = local?.direccion ?? form.direccion
  const ciudad = esRetiro ? local?.ciudad : 'Palmira'
  const region = esRetiro ? local?.region : 'Valle del Cauca'

  const flores = store.floresSeleccionadas.map(f => ({
    tipoFlorId: f.tipoFlor.id,
    colorFlorId: f.colorFlor?.id || null,
    cantidad: f.cantidad,
  }))

  const adiciones = store.adiciones.map(a => ({
    inventarioId: a.id,
    cantidad: a.cantidad,
  }))

  try {
    const validacion = await apiClient.post('/api/catalogo/validar-stock', {
      floresPersonalizadas: flores,
      adicionesPersonalizadas: adiciones,
    })
    if (validacion && validacion.disponible === false) {
      const detalle = formatearConflictos(validacion.conflictos || [])
      errorMsg.value = `Algunos productos ya no están disponibles en la cantidad solicitada.${detalle ? '\n' + detalle : ''}`
      showError.value = true
      return
    }

    const res = await apiClient.post('/api/pagos/wompi/iniciar', {
      nombreCliente: form.nombre,
      emailCliente: form.email,
      direccionEntrega,
      telefono: normalizarTelefono(form.telefono),
      ciudad,
      region,
      fechaEntrega: form.fechaEntrega,
      flores,
      adiciones,
      pagoCompleto: pagoCompleto.value,
      tipoEntrega: esRetiro ? 'RETIRO' : 'DOMICILIO',
      barrioEntrega: esRetiro ? undefined : form.barrio,
      aceptaTratamientoDatos: true,
      responseUrl: window.location.origin + '/pago/resultado',
    })

    store.resetear()

    if (res.signature) {
      const formEl = document.createElement('form')
      formEl.method = 'GET'
      formEl.action = 'https://checkout.wompi.co/p/'
      const campos = [
        ['public-key', res.publicKey],
        ['currency', res.currency],
        ['amount-in-cents', String(res.amountInCents)],
        ['reference', res.reference],
        ['signature:integrity', res.signature],
        ['redirect-url', res.redirectUrl || (window.location.origin + '/pago/resultado')],
        ['customer-data:email', form.email],
        ['customer-data:full-name', form.nombre],
        ['shipping-address:address-line-1', direccionEntrega],
        ['shipping-address:country', 'CO'],
        ['shipping-address:city', ciudad],
        ['shipping-address:region', region],
        ['shipping-address:phone-number', normalizarTelefono(form.telefono)],
      ]
      for (const [name, val] of campos) {
        const input = document.createElement('input')
        input.type = 'hidden'
        input.name = name
        input.value = val
        formEl.appendChild(input)
      }
      document.body.appendChild(formEl)
      formEl.submit()
    } else {
      router.push('/pago/resultado?estado=APROBADO&ref=' + res.pedidoId)
    }
  } catch (e) {
    if (e instanceof ApiError && e.status === 409 && e.codigo === 'STOCK_INSUFICIENTE' && e.detalles?.length) {
      const detalle = formatearConflictos(e.detalles)
      errorMsg.value = `${e.message || 'Algunos insumos ya no están disponibles en la cantidad solicitada.'}${detalle ? '\n' + detalle : ''}`
    } else {
      errorMsg.value = e instanceof Error ? e.message : 'Error al procesar el pago. Intenta nuevamente.'
    }
    showError.value = true
  } finally {
    pagando.value = false
  }
}

</script>
