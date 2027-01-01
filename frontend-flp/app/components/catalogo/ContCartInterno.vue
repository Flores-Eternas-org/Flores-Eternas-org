<template>
  <div v-if="store.modoCheckout === 'confirm'" class="flex-1 overflow-y-auto px-5 py-6">
    <div class="flex flex-col items-center text-center gap-4 py-8">
      <div class="w-16 h-16 rounded-full bg-green-100 flex items-center justify-center">
        <Icon icon="mdi:check-circle-outline" class="text-3xl text-green-600" />
      </div>
      <p class="text-text-primary font-medium text-lg">{{ store.respuestaPedido?.mensaje }}</p>
      <div class="w-full text-left space-y-2 text-sm text-text-primary/80 mt-4 bg-bg-card rounded-xl p-4">
        <p>Total: ${{ formatoPrecio(store.respuestaPedido?.total ?? 0) }} COP</p>
        <p>Pagado: ${{ formatoPrecio(store.respuestaPedido?.montoPagado ?? 0) }} COP</p>
        <p v-if="(store.respuestaPedido?.montoPendiente ?? 0) > 0">Pendiente: ${{ formatoPrecio(store.respuestaPedido?.montoPendiente ?? 0) }} COP</p>
        <p>Entrega: {{ store.respuestaPedido?.fechaEntrega }}</p>
      </div>
    </div>
    <button class="w-full mt-6 bg-btn-primary text-btn-primary-text px-4 py-3 rounded-full text-sm font-medium hover:opacity-90 transition-opacity" @click="$emit('cerrarYLimpiar')">
      Seguir comprando
    </button>
  </div>

  <template v-else-if="store.items.length === 0 && store.personalizados.length === 0">
    <div class="flex-1 flex flex-col items-center justify-center text-text-primary/50 gap-3 px-5">
      <Icon icon="mdi:cart-outline" class="text-5xl" />
      <p class="text-sm">Tu carrito está vacío</p>
    </div>
  </template>

  <template v-else-if="store.modoCheckout === 'cart'">
    <div class="flex-1 overflow-y-auto px-5 py-4 space-y-4">
      <div
        v-if="cantidadConflictos > 0"
        class="rounded-xl border border-red-200 bg-red-50 px-3 py-2.5 text-xs text-red-700 flex items-start gap-2"
      >
        <Icon icon="mdi:alert-circle-outline" class="text-base flex-shrink-0 mt-0.5" />
        <span>Algunos productos cambiaron de disponibilidad. Ajusta o elimina los ítems marcados para continuar.</span>
      </div>

      <!-- Items predefinidos -->
      <template v-for="item in store.items" :key="item.lineaId">
        <div
          class="flex gap-3 items-center rounded-lg transition-colors"
          :class="store.stockConflictos[String(item.ramo.id)] ? 'bg-red-50 border border-red-200 px-2 py-2' : ''"
        >
          <div class="w-16 h-16 rounded-lg bg-bg-card flex items-center justify-center overflow-hidden flex-shrink-0">
            <img v-if="item.ramo.foto" :src="item.ramo.foto" :alt="item.ramo.nombre" class="w-full h-full object-cover" />
            <Icon v-else icon="mdi:flower-tulip-outline" class="text-2xl text-text-primary/30" />
          </div>
          <div class="flex-1 min-w-0">
            <p class="text-sm font-medium text-text-primary truncate">{{ item.ramo.nombre }}</p>
            <p v-if="item.colorRamo" class="text-xs text-text-primary/60">Color: {{ item.colorRamo }}</p>
            <p v-for="adicion in item.adiciones" :key="adicion.inventarioId" class="text-xs text-text-primary/60">
              + {{ adicion.cantidad }}x {{ adicion.nombre }} (${{ formatoPrecio(adicion.precioVenta) }})
            </p>
            <p class="text-xs text-text-primary/60">${{ formatoPrecio(store.precioItem(item)) }} COP c/u</p>
          </div>
          <div class="flex items-center gap-2">
            <button class="w-7 h-7 rounded-full border border-gray-200 flex items-center justify-center text-text-primary/60 hover:border-gray-400 transition-colors" @click="store.cambiarCantidad(item.lineaId, -1)">
              <Icon icon="mdi:minus" class="text-sm" />
            </button>
            <span class="w-6 text-center text-sm font-medium">{{ item.cantidad }}</span>
            <button
              class="w-7 h-7 rounded-full border border-gray-200 flex items-center justify-center text-text-primary/60 hover:border-gray-400 transition-colors disabled:opacity-40 disabled:cursor-not-allowed"
              :disabled="item.ramo.stockVendible != null && item.cantidad >= item.ramo.stockVendible"
              @click="store.cambiarCantidad(item.lineaId, 1)"
            >
              <Icon icon="mdi:plus" class="text-sm" />
            </button>
          </div>
          <button class="text-text-primary/40 hover:text-red-500 transition-colors p-1" @click="store.eliminarItem(item.lineaId)">
            <Icon icon="mdi:delete-outline" class="text-lg" />
          </button>
        </div>
        <p
          v-if="store.stockConflictos[String(item.ramo.id)]"
          class="text-xs text-red-600 flex items-center gap-1 -mt-2 px-2"
        >
          <Icon icon="mdi:alert-circle-outline" class="text-sm" />
          Solicitaste {{ store.stockConflictos[String(item.ramo.id)].solicitado }}, disponible: {{ store.stockConflictos[String(item.ramo.id)].disponible }}.
        </p>
      </template>

      <!-- Items personalizados -->
      <div v-for="p in store.personalizados" :key="p.id" class="flex gap-3 items-center bg-bg-card/50 rounded-lg p-2">
        <div class="w-16 h-16 rounded-lg bg-gradient-to-br from-purple-200 to-pink-200 flex items-center justify-center flex-shrink-0">
          <Icon icon="mdi:flower-tulip" class="text-2xl text-purple-600" />
        </div>
        <div class="flex-1 min-w-0">
          <p class="text-sm font-medium text-text-primary truncate">{{ p.nombre }}</p>
          <p class="text-xs text-text-primary/60">{{ p.flores.length }} flor(es){{ p.adiciones.length > 0 ? ` + ${p.adiciones.length} adición(es)` : '' }}</p>
          <p class="text-xs text-text-primary/70 font-medium">${{ formatoPrecio(p.precio) }} COP</p>
        </div>
        <button class="text-text-primary/40 hover:text-red-500 transition-colors p-1" @click="store.eliminarPersonalizado(p.id)">
          <Icon icon="mdi:delete-outline" class="text-lg" />
        </button>
      </div>
    </div>
    <div class="border-t border-border-soft px-5 py-4 space-y-3">
      <div class="flex justify-between text-sm font-medium text-text-primary">
        <span>Subtotal</span>
        <span>${{ formatoPrecio(store.subtotal) }} COP</span>
      </div>
      <div v-if="store.descuentoPorcentaje > 0" class="flex justify-between text-sm text-green-700 font-medium">
        <span>Descuento ({{ store.descuentoPorcentaje }}%)</span>
        <span>-${{ formatoPrecio(store.descuentoMonto) }} COP</span>
      </div>
      <p class="text-xs text-text-primary/50">El costo de domicilio o retiro se calcula en el siguiente paso.</p>
      <button
        class="w-full bg-btn-primary text-btn-primary-text px-4 py-3 rounded-full text-sm font-medium hover:opacity-90 transition-opacity disabled:opacity-50"
        :disabled="revalidando || !ventasActivas"
        @click="continuarACheckout"
      >
        {{ !ventasActivas ? 'Ventas pausadas temporalmente' : revalidando ? 'Verificando disponibilidad...' : 'Continuar' }}
      </button>
    </div>
  </template>

  <template v-else>
    <div class="flex-1 overflow-y-auto px-5 py-4 space-y-5">
      <div
        v-if="cantidadConflictos > 0"
        class="rounded-xl border border-red-200 bg-red-50 px-3 py-2.5 text-xs text-red-700 space-y-2"
      >
        <div class="flex items-start gap-2">
          <Icon icon="mdi:alert-circle-outline" class="text-base flex-shrink-0 mt-0.5" />
          <span>Algunos productos ya no están disponibles en la cantidad solicitada.</span>
        </div>
        <ul class="space-y-1 pl-6 list-disc">
          <li v-for="(conf, id) in store.stockConflictos" :key="id">
            <span v-if="conf.recurso === 'INSUMO'" class="font-medium">Insumo </span>
            {{ conf.nombre || 'Producto' }}: solicitado {{ conf.solicitado }}<span v-if="conf.unidadMedida"> {{ unidadCorta(conf.unidadMedida) }}</span>, disponible {{ conf.disponible }}<span v-if="conf.unidadMedida"> {{ unidadCorta(conf.unidadMedida) }}</span>
          </li>
        </ul>
        <button
          type="button"
          class="text-xs font-medium text-red-700 underline hover:opacity-80"
          @click="store.modoCheckout = 'cart'"
        >
          Revisar carrito
        </button>
      </div>

      <!-- Resumen -->
      <div class="bg-gradient-to-r from-bg-card/60 to-transparent rounded-xl px-4 py-3 border border-border-soft/50">
        <p class="font-semibold text-text-primary text-base">Resumen del pedido</p>
        <p class="text-text-primary/70 text-sm mt-0.5">{{ store.totalItems }} producto(s)</p>
        <div class="mt-2 space-y-1 text-sm text-text-primary/80">
          <div class="flex justify-between">
            <span>Subtotal</span>
            <span>${{ formatoPrecio(store.subtotal) }} COP</span>
          </div>
          <div v-if="store.descuentoPorcentaje > 0" class="flex justify-between text-green-700">
            <span>Descuento ({{ store.descuentoPorcentaje }}%)</span>
            <span>-${{ formatoPrecio(store.descuentoMonto) }} COP</span>
          </div>
          <div class="flex justify-between">
            <span>Domicilio</span>
            <span v-if="store.checkoutForm.modoEntrega === 'retiro'">Retiro en local</span>
            <span v-else-if="store.promociones.domicilioGratis">Gratis</span>
            <span v-else-if="store.zonaSeleccionada">${{ formatoPrecio(store.costoEnvio) }} COP</span>
            <span v-else class="text-text-primary/50">Selecciona tu barrio</span>
          </div>
          <div class="flex justify-between font-semibold text-text-primary text-base pt-1 border-t border-border-soft/60">
            <span>Total</span>
            <span>${{ formatoPrecio(store.totalFinal) }} COP</span>
          </div>
        </div>
      </div>

      <!-- Formulario -->
      <div class="space-y-4">
        <!-- Modo de entrega -->
        <div>
          <p class="text-sm font-medium text-text-primary/80 block mb-1.5 flex items-center gap-1.5">
            <Icon icon="mdi:truck-outline" class="text-base text-text-primary/60" />
            Modo de entrega
          </p>
          <div class="grid grid-cols-2 gap-2">
            <label
              class="flex items-center gap-2 px-3 py-2.5 border-2 rounded-xl cursor-pointer transition-all"
              :class="store.checkoutForm.modoEntrega === 'domicilio' ? 'border-btn-primary bg-btn-primary/5' : 'border-gray-200 bg-white'"
            >
              <input type="radio" v-model="store.checkoutForm.modoEntrega" value="domicilio" class="accent-btn-primary" />
              <span class="text-sm text-text-primary">A domicilio</span>
            </label>
            <label
              class="flex items-center gap-2 px-3 py-2.5 border-2 rounded-xl cursor-pointer transition-all"
              :class="store.checkoutForm.modoEntrega === 'retiro' ? 'border-btn-primary bg-btn-primary/5' : 'border-gray-200 bg-white'"
            >
              <input type="radio" v-model="store.checkoutForm.modoEntrega" value="retiro" class="accent-btn-primary" />
              <span class="text-sm text-text-primary">Retiro en local</span>
            </label>
          </div>
        </div>

        <div v-for="field in campos" :key="field.key">
          <label :for="'field-' + field.key" class="text-sm font-medium text-text-primary/80 block mb-1.5 flex items-center gap-1.5">
            <Icon :icon="field.icon" class="text-base text-text-primary/60" />
            {{ field.label }}
            <span v-if="field.obligatorio" class="text-red-400 text-xs">*</span>
          </label>
          <select
            v-if="field.key === 'region'"
            :id="'field-' + field.key"
            v-model="store.checkoutForm[field.key]"
            class="w-full px-4 py-3 border-2 rounded-xl text-[15px] transition-all duration-200 bg-white outline-none"
            :class="fieldClase(field.key)"
            @blur="validarCampo(field.key)"
            @change="onRegionChange"
            @focus="fieldFocus = field.key"
          >
            <option value="">Seleccione un departamento</option>
            <option
              v-for="dep in departamentos"
              :key="dep"
              :value="dep"
            >{{ dep }}</option>
          </select>
          <select
            v-else-if="field.key === 'ciudad'"
            :id="'field-' + field.key"
            v-model="store.checkoutForm[field.key]"
            :disabled="!store.checkoutForm.region"
            class="w-full px-4 py-3 border-2 rounded-xl text-[15px] transition-all duration-200 bg-white outline-none"
            :class="[fieldClase(field.key), !store.checkoutForm.region ? 'opacity-60 cursor-not-allowed' : '']"
            @blur="validarCampo(field.key)"
            @change="limpiarError(field.key)"
            @focus="fieldFocus = field.key"
          >
            <option value="">
              {{ store.checkoutForm.region ? 'Seleccione su ciudad' : 'Primero seleccione un departamento' }}
            </option>
            <option
              v-for="ciudad in ciudadesDisponibles"
              :key="ciudad"
              :value="ciudad"
            >{{ ciudad }}</option>
          </select>
          <select
            v-else-if="field.key === 'barrio'"
            :id="'field-' + field.key"
            v-model="store.checkoutForm.barrio"
            class="w-full px-4 py-3 border-2 rounded-xl text-[15px] transition-all duration-200 bg-white outline-none"
            :class="fieldClase(field.key)"
            @blur="validarCampo(field.key)"
            @change="limpiarError(field.key)"
            @focus="fieldFocus = field.key"
          >
            <option value="">Seleccione su barrio (Palmira)</option>
            <option v-for="z in store.zonasEnvio" :key="z.id ?? z.barrio" :value="z.barrio">
              {{ z.barrio }} — ${{ formatoPrecio(z.precioDomicilio) }}
            </option>
          </select>
          <select
            v-else-if="field.key === 'local'"
            :id="'field-' + field.key"
            v-model="store.checkoutForm.localSeleccionadoId"
            class="w-full px-4 py-3 border-2 rounded-xl text-[15px] transition-all duration-200 bg-white outline-none"
            :class="fieldClase(field.key)"
            @blur="validarCampo(field.key)"
            @change="limpiarError(field.key)"
            @focus="fieldFocus = field.key"
          >
            <option :value="null">Seleccione un local de retiro</option>
            <option
              v-for="local in locales"
              :key="local.id"
              :value="local.id"
            >{{ local.nombreLocal }} — {{ local.direccion }}</option>
          </select>
          <input
            v-else
            :id="'field-' + field.key"
            v-model="store.checkoutForm[field.key]"
            :type="field.type"
            :placeholder="field.placeholder"
            :min="field.key === 'fechaEntrega' ? hoyStr : undefined"
            class="w-full px-4 py-3 border-2 rounded-xl text-[15px] transition-all duration-200 bg-white outline-none"
            :class="fieldClase(field.key)"
            @blur="validarCampo(field.key)"
            @input="limpiarError(field.key)"
            @focus="fieldFocus = field.key"
          />
          <p v-if="fieldErrors[field.key]" class="text-xs text-red-500 mt-1 flex items-center gap-1">
            <Icon icon="mdi:alert-circle-outline" class="text-sm" />
            {{ fieldErrors[field.key] }}
          </p>
        </div>

        <!-- Autorización de tratamiento de datos -->
        <label class="flex items-start gap-2.5 rounded-xl border border-border-soft bg-bg-card/40 px-3 py-3 cursor-pointer">
          <input v-model="store.checkoutForm.aceptaDatos" type="checkbox" class="mt-0.5 accent-btn-primary" @change="delete fieldErrors.aceptaDatos" />
          <span class="text-xs text-text-primary/80 leading-relaxed">
            Autorizo a Flores Eternas LP el tratamiento de mis datos personales conforme a la
            <NuxtLink to="/legal/politica-de-privacidad" target="_blank" class="underline font-medium text-text-primary">Política de Privacidad y Tratamiento de Datos</NuxtLink>
            y la
            <NuxtLink to="/legal/terminos-y-condiciones" target="_blank" class="underline font-medium text-text-primary">Política de Tratamiento de Datos Personales</NuxtLink>
            (Términos y Condiciones).
          </span>
        </label>
        <p v-if="fieldErrors.aceptaDatos" class="text-xs text-red-500 -mt-2 flex items-center gap-1">
          <Icon icon="mdi:alert-circle-outline" class="text-sm" />
          {{ fieldErrors.aceptaDatos }}
        </p>

        <!-- Modal error -->
        <div v-if="showError" class="fixed inset-0 z-50 flex items-center justify-center bg-black/40" @click.self="cerrarError">
          <div class="bg-white rounded-xl p-6 max-w-sm mx-4 shadow-xl">
            <div class="flex items-center gap-3 mb-3">
              <div class="w-10 h-10 rounded-full bg-red-100 flex items-center justify-center flex-shrink-0">
                <Icon icon="mdi:alert-circle" class="text-xl text-red-500" />
              </div>
              <p class="text-lg font-semibold text-text-primary">Error</p>
            </div>
            <p class="text-text-primary/80 mb-4">{{ store.errorMsg }}</p>
            <button @click="cerrarError" class="w-full bg-btn-primary text-btn-primary-text px-4 py-2.5 rounded-lg text-sm font-medium hover:opacity-90 transition">
              Aceptar
            </button>
          </div>
        </div>
      </div>
    </div>

    <!-- Botones -->
    <div class="border-t border-border-soft px-5 py-4 space-y-2.5 bg-gradient-to-t from-bg-page/50 to-transparent">
      <button
        class="w-full bg-btn-primary text-btn-primary-text px-4 py-3.5 rounded-xl text-[15px] font-semibold hover:opacity-90 transition-all duration-200 disabled:opacity-50 disabled:cursor-not-allowed shadow-sm hover:shadow-md active:scale-[0.98]"
        :disabled="store.cargando || !ventasActivas"
        @click="handleSubmit"
      >
        <div class="flex items-center justify-center gap-2">
          <Icon v-if="store.cargando" icon="mdi:loading" class="text-lg animate-spin" />
          <Icon v-else-if="!ventasActivas" icon="mdi:pause-circle-outline" class="text-lg" />
          <Icon v-else icon="mdi:check-circle-outline" class="text-lg" />
          <span>{{ !ventasActivas ? 'Ventas pausadas temporalmente' : store.cargando ? 'Procesando...' : 'Realizar Pedido' }}</span>
        </div>
      </button>
      <button class="w-full text-sm text-text-primary/50 hover:text-text-primary transition-colors py-1.5 flex items-center justify-center gap-1" @click="store.modoCheckout = 'cart'">
        <Icon icon="mdi:arrow-left" class="text-base" />
        Volver al carrito
      </button>
    </div>
  </template>
</template>

<script setup lang="ts">
import { computed, ref, watch, onMounted } from 'vue'
import { useCartStore } from '../../stores/cart.store'
import { getDepartamentos, getCiudades } from '../../utils/colombia'
import { localService } from '../../services/local.service'
import type { Local } from '../../models/local.model'
import { formatoPrecio } from '~/utils/formatters'
import { useTiendaEstado } from '~/composables/useTiendaEstado'

const store = useCartStore()
const { ventasActivas } = useTiendaEstado()

const emit = defineEmits<{
  realizarPedido: []
  cerrarYLimpiar: []
}>()

const hoyStr = computed(() => new Date().toISOString().split('T')[0])
const revalidando = ref(false)
const cantidadConflictos = computed(() => Object.keys(store.stockConflictos).length)
const fieldFocus = ref<string | null>(null)
const fieldErrors = ref<Record<string, string>>({})
const showError = ref(false)

const departamentos = getDepartamentos()
const locales = ref<Local[]>([])

const ciudadesDisponibles = computed(() => {
  if (!store.checkoutForm.region) return []
  return getCiudades(store.checkoutForm.region)
})

onMounted(async () => {
  try {
    locales.value = await localService.listarActivos()
  } catch {
    locales.value = []
  }
  if (!store.promocionesCargadas) {
    store.cargarPromociones()
  }
})

watch(() => store.checkoutForm.modoEntrega, (modo) => {
  if (modo === 'domicilio') {
    store.checkoutForm.region = 'Valle del Cauca'
    store.checkoutForm.ciudad = 'Palmira'
  } else {
    store.checkoutForm.barrio = ''
    delete fieldErrors.value.barrio
  }
}, { immediate: true })

function onRegionChange() {
  limpiarError('region')
  store.checkoutForm.ciudad = ''
  limpiarError('ciudad')
  fieldErrors.value['ciudad'] = ''
}

function cerrarError() {
  showError.value = false
  store.errorMsg = ''
}

watch(() => store.errorMsg, (val) => {
  if (val && !Object.keys(fieldErrors.value).length) {
    showError.value = true
  }
})

type CampoKey = 'nombre' | 'email' | 'cedula' | 'telefono' | 'direccion' | 'fechaEntrega' | 'ciudad' | 'region' | 'local' | 'barrio'

const camposBase: { key: CampoKey; label: string; icon: string; type: string; placeholder: string; obligatorio: boolean }[] = [
  { key: 'nombre', label: 'Nombre completo', icon: 'mdi:account-outline', type: 'text', placeholder: '¿Quién recibe el ramo?', obligatorio: true },
  { key: 'email', label: 'Correo electrónico', icon: 'mdi:email-outline', type: 'email', placeholder: 'correo@ejemplo.com', obligatorio: true },
  { key: 'cedula', label: 'Cédula', icon: 'mdi:card-account-details-outline', type: 'text', placeholder: 'Número de cédula', obligatorio: false },
  { key: 'telefono', label: 'Teléfono', icon: 'mdi:phone-outline', type: 'tel', placeholder: '300 123 4567', obligatorio: true },
  { key: 'region', label: 'Departamento', icon: 'mdi:map', type: 'text', placeholder: 'Cundinamarca', obligatorio: true },
  { key: 'ciudad', label: 'Ciudad', icon: 'mdi:city', type: 'text', placeholder: 'Bogotá', obligatorio: true },
  { key: 'direccion', label: 'Dirección de entrega', icon: 'mdi:map-marker-outline', type: 'text', placeholder: 'Calle 123 #45-67', obligatorio: true },
  { key: 'fechaEntrega', label: 'Fecha de entrega', icon: 'mdi:calendar-outline', type: 'date', placeholder: '', obligatorio: true },
]

/**
 * En modo retiro se ocultan departamento, ciudad y direccion y en su lugar
 * se pide elegir un local de retiro.
 *
 * @author santiago (sesion 05/08/2026 - retiro en local)
 */
const campos = computed(() => {
  const base = camposBase.filter(c => c.key !== 'cedula' || store.tienePersonalizados)
  if (store.checkoutForm.modoEntrega === 'retiro') {
    const ocultos: CampoKey[] = ['region', 'ciudad', 'direccion']
    return [
      ...base.filter(c => !ocultos.includes(c.key)),
      { key: 'local' as CampoKey, label: 'Punto de retiro', icon: 'mdi:storefront-outline', type: 'text', placeholder: '', obligatorio: true },
    ]
  }
  const sinUbicacion = base.filter(c => c.key !== 'region' && c.key !== 'ciudad')
  const indiceDireccion = sinUbicacion.findIndex(c => c.key === 'direccion')
  const barrioCampo = { key: 'barrio' as CampoKey, label: 'Barrio (Palmira)', icon: 'mdi:map-marker-radius-outline', type: 'text', placeholder: '', obligatorio: true }
  const resultado = [...sinUbicacion]
  resultado.splice(indiceDireccion >= 0 ? indiceDireccion + 1 : resultado.length, 0, barrioCampo)
  return resultado
})

function fieldClase(key: string): string {
  const base = 'border-gray-200 focus:border-btn-primary focus:ring-2 focus:ring-btn-primary/30 '
  if (fieldErrors.value[key]) return base + 'border-red-300 focus:border-red-400 focus:ring-red-200'
  if (fieldFocus.value === key) return base + 'border-btn-primary'
  return base
}

function validarCampo(key: string) {
  let val = String(store.checkoutForm[key as CampoKey] ?? '').trim()
  const label = key === 'local' ? 'Punto de retiro'
    : key === 'barrio' ? 'Barrio'
    : camposBase.find(c => c.key === key)?.label ?? key
  if (key === 'local') {
    val = store.checkoutForm.localSeleccionadoId ? String(store.checkoutForm.localSeleccionadoId) : ''
  }
  if (key === 'barrio') {
    val = store.checkoutForm.barrio || ''
    if (val && !store.zonasEnvio.some(z => z.barrio === val)) {
      fieldErrors.value[key] = 'Selecciona un barrio cubierto en Palmira.'
      return false
    }
  }
  if (!val) {
    fieldErrors.value[key] = `${label} es obligatorio.`
    return false
  }
  if (key === 'email' && !/^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(val)) {
    fieldErrors.value[key] = 'Correo electrónico no válido.'
    return false
  }
  if (key === 'telefono' && !/^[0-9+\s\-()]{7,15}$/.test(val)) {
    fieldErrors.value[key] = 'Teléfono no válido.'
    return false
  }
  if (key === 'cedula' && !/^[0-9]{4,15}$/.test(val)) {
    fieldErrors.value[key] = 'Cédula no válida (solo números).'
    return false
  }
  delete fieldErrors.value[key]
  return true
}

function limpiarError(key: string) {
  if (fieldErrors.value[key]) {
    delete fieldErrors.value[key]
  }
}

function validarTodo(): boolean {
  let ok = true
  for (const c of campos.value) {
    if (!validarCampo(c.key)) ok = false
  }
  if (store.tienePersonalizados) {
    for (const extra of ['cedula', 'telefono', 'ciudad', 'region'] as CampoKey[]) {
      if (store.checkoutForm.modoEntrega === 'retiro' && (extra === 'ciudad' || extra === 'region')) {
        continue
      }
      if (!validarCampo(extra)) ok = false
    }
  }
  if (!store.checkoutForm.aceptaDatos) {
    fieldErrors.value.aceptaDatos = 'Debes autorizar el tratamiento de tus datos personales para continuar.'
    ok = false
  } else {
    delete fieldErrors.value.aceptaDatos
  }
  return ok
}

/**
 * Revalida el stock contra el backend antes de pasar al formulario de checkout.
 * @author santiago
 */
async function continuarACheckout() {
  revalidando.value = true
  try {
    const ok = await store.revalidarStock()
    if (!ok) return
    store.modoCheckout = 'checkout'
  } finally {
    revalidando.value = false
  }
}

function handleSubmit() {
  if (!validarTodo()) return
  emit('realizarPedido')
}

function unidadCorta(unidad: string): string {
  const mapa: Record<string, string> = {
    UNIDAD: 'und',
    PLIEGO: 'pliegos',
    HOJA: 'hojas',
    METRO: 'm',
    CENTIMETRO: 'cm',
    GRAMO: 'g',
    KILOGRAMO: 'kg',
  }
  return mapa[unidad] ?? unidad.toLowerCase()
}
</script>
