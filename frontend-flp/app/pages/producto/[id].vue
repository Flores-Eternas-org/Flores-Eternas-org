<template>
  <div class="max-w-6xl mx-auto px-4 sm:px-6 lg:px-8 pb-16">
    <NuxtLink
      to="/"
      class="inline-flex items-center gap-2 text-sm text-text-primary/70 hover:text-text-primary transition-colors mb-6"
    >
      <Icon icon="mdi:arrow-left" class="text-base" />
      Volver al catálogo
    </NuxtLink>

    <div
      v-if="cargando"
      class="bg-white rounded-3xl shadow-sm border border-border-soft flex items-center justify-center py-24"
    >
      <Icon icon="mdi:loading" class="text-4xl text-btn-primary animate-spin" />
    </div>

    <div
      v-else-if="error"
      class="bg-white rounded-3xl shadow-sm border border-border-soft flex flex-col items-center justify-center py-20 px-6 text-center gap-3"
    >
      <Icon icon="mdi:flower-tulip-outline" class="text-5xl text-text-primary/30" />
      <p class="text-sm text-text-primary/70">{{ error }}</p>
      <NuxtLink to="/" class="text-sm font-medium text-vino hover:underline">Ir al catálogo</NuxtLink>
    </div>

    <div
      v-else-if="producto"
      class="bg-white rounded-3xl shadow-sm border border-border-soft overflow-hidden flex flex-col lg:flex-row"
    >
      <div class="relative w-full lg:w-1/2 bg-bg-card flex items-center justify-center min-h-[320px] lg:min-h-[600px]">
        <img
          v-if="producto.fotoRamo && !imgError"
          :src="producto.fotoRamo"
          :alt="producto.nombreRamo"
          class="w-full h-full max-h-[640px] object-cover"
          @error="imgError = true"
        />
        <div v-else class="flex flex-col items-center justify-center py-20 text-text-primary/30">
          <Icon icon="mdi:flower-tulip-outline" class="text-7xl" />
          <p class="text-sm mt-2">Sin imagen</p>
        </div>
        <div
          v-if="!disponibleEfectivo"
          class="absolute top-4 left-4 bg-red-100 text-red-700 text-xs font-medium px-3 py-1 rounded-full"
        >
          Agotado
        </div>
      </div>

      <div class="w-full lg:w-1/2 flex flex-col">
        <div class="flex-1 p-6 sm:p-8 lg:p-10 space-y-5">
          <p
            v-if="producto.categoria"
            class="text-xs uppercase tracking-wider text-text-primary/50 font-medium"
          >
            {{ producto.categoria.descripcionCategoriaRamo }}
          </p>

          <h1 class="font-lora text-3xl md:text-4xl text-text-primary font-medium leading-tight">
            {{ producto.nombreRamo }}
          </h1>

          <div>
            <p class="text-2xl md:text-3xl font-bold text-text-primary flex items-baseline gap-2 flex-wrap">
              <span :class="descuentoPct > 0 ? 'text-green-700' : ''">${{ formatoPrecio(precioFinal) }}</span>
              <span class="text-sm font-normal text-text-primary/50">COP</span>
              <span v-if="descuentoPct > 0" class="text-base font-normal text-text-primary/40 line-through">${{ formatoPrecio(precioUnitario) }}</span>
              <span v-if="descuentoPct > 0" class="text-xs font-medium px-2 py-0.5 rounded-full bg-green-100 text-green-700">-{{ descuentoPct }}%</span>
            </p>
            <p v-if="adicionesSeleccionadasLista.length > 0" class="text-xs text-text-primary/50 mt-1">
              Incluye adiciones seleccionadas
            </p>
          </div>

          <div v-if="producto.descripcionRamo" class="text-[15px] text-text-primary/70 leading-relaxed">
            {{ producto.descripcionRamo }}
          </div>

          <div v-if="producto.detallesRamo && producto.detallesRamo.length > 0">
            <p class="text-sm font-medium text-text-primary mb-2 flex items-center gap-1.5">
              <Icon icon="mdi:flower-outline" class="text-base text-text-primary/50" />
              Composición
            </p>
            <div class="flex flex-wrap gap-2">
              <span
                v-for="det in producto.detallesRamo"
                :key="det.id"
                class="inline-flex items-center gap-1.5 bg-bg-card/60 px-3 py-1.5 rounded-full text-xs text-text-primary/70"
              >
                <span class="w-2.5 h-2.5 rounded-full" :class="colorDotClass(det.colorFlor?.descripcionColor)" />
                {{ det.cantidad }}x {{ det.tipoFlor?.descripcionFlor }}
              </span>
            </div>
          </div>

          <div v-if="producto.colores && producto.colores.length > 0">
            <p class="text-sm font-medium text-text-primary mb-2 flex items-center gap-1.5">
              <Icon icon="mdi:palette-outline" class="text-base text-text-primary/50" />
              Color del ramo
              <span class="text-xs font-normal text-red-400">*</span>
            </p>
            <div class="flex flex-wrap gap-2">
              <button
                v-for="color in producto.colores"
                :key="color.id"
                type="button"
                class="inline-flex items-center gap-1.5 px-3 py-1.5 rounded-full text-xs border transition-colors"
                :class="colorSeleccionadoId === color.id
                  ? 'border-btn-primary bg-btn-primary/10 text-text-primary font-medium'
                  : 'border-border-soft text-text-primary/70 hover:border-btn-primary/60'"
                @click="colorSeleccionadoId = color.id"
              >
                <span class="w-2.5 h-2.5 rounded-full" :class="colorDotClass(color.descripcionColor)" />
                {{ color.descripcionColor }}
              </button>
            </div>
          </div>

          <div v-if="producto.adiciones && producto.adiciones.length > 0">
            <p class="text-sm font-medium text-text-primary mb-2 flex items-center gap-1.5">
              <Icon icon="mdi:plus-circle-outline" class="text-base text-text-primary/50" />
              Adiciones opcionales
            </p>
            <div class="space-y-2">
              <div
                v-for="adicion in producto.adiciones"
                :key="adicion.inventarioId"
                class="flex items-center justify-between gap-3 rounded-lg border border-border-soft/70 px-3 py-2"
              >
                <div class="min-w-0">
                  <p class="text-sm text-text-primary truncate">{{ adicion.nombre }}</p>
                  <p class="text-xs text-text-primary/60">
                    ${{ formatoPrecio(adicion.precioVenta) }} COP
                    <span v-if="adicion.disponibleEfectivo === false" class="text-red-500"> · No disponible</span>
                  </p>
                </div>
                <div class="flex items-center gap-2 flex-shrink-0">
                  <button
                    type="button"
                    class="w-7 h-7 rounded-full border border-gray-200 flex items-center justify-center text-text-primary/60 hover:border-gray-400 disabled:opacity-40"
                    :disabled="adicion.disponibleEfectivo === false || cantidadAdicion(adicion.inventarioId) <= 0"
                    @click="cambiarAdicion(adicion, -1)"
                  >
                    <Icon icon="mdi:minus" class="text-sm" />
                  </button>
                  <span class="w-6 text-center text-sm font-medium">{{ cantidadAdicion(adicion.inventarioId) }}</span>
                  <button
                    type="button"
                    class="w-7 h-7 rounded-full border border-gray-200 flex items-center justify-center text-text-primary/60 hover:border-gray-400 disabled:opacity-40"
                    :disabled="adicion.disponibleEfectivo === false || cantidadAdicion(adicion.inventarioId) >= maxAdicion(adicion)"
                    @click="cambiarAdicion(adicion, 1)"
                  >
                    <Icon icon="mdi:plus" class="text-sm" />
                  </button>
                </div>
              </div>
            </div>
          </div>

          <p v-if="producto.stock != null" class="text-xs text-text-primary/40">
            {{ disponibleEfectivo
              ? `${producto.stockVendible ?? Math.max(0, producto.stock - (producto.stockReservado ?? 0))} unidades disponibles`
              : 'Sin stock' }}
          </p>
        </div>

        <div class="border-t border-border-soft/60 px-6 sm:px-8 lg:px-10 py-5">
          <p v-if="requiereColor && colorSeleccionadoId == null" class="text-xs text-amber-600 mb-2 text-center">
            Selecciona un color para continuar
          </p>
          <button
            class="w-full flex items-center justify-center gap-2 bg-btn-primary text-btn-primary-text px-5 py-3.5 rounded-xl text-[15px] font-semibold hover:opacity-90 transition-all duration-200 disabled:opacity-40 disabled:cursor-not-allowed shadow-sm hover:shadow-md active:scale-[0.98]"
            :disabled="!puedeAgregar"
            @click="agregarAlCarrito"
          >
            <Icon :icon="!ventasActivas ? 'mdi:pause-circle-outline' : disponibleEfectivo ? 'mdi:cart-outline' : 'mdi:package-variant-closed'" class="text-lg" />
            {{ !ventasActivas ? 'Ventas pausadas temporalmente' : disponibleEfectivo ? 'Añadir al carrito' : 'Agotado' }}
          </button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, onMounted } from 'vue'
import { ramoService } from '~/services/ramo.service'
import { useCartStore } from '~/stores/cart.store'
import { useToast } from '~/composables/useToast'
import { useTiendaEstado } from '~/composables/useTiendaEstado'
import { formatoPrecio } from '~/utils/formatters'
import type { RamoAdicion, RamoResponse } from '~/models/ramo.model'

definePageMeta({ layout: 'catalogo' })

const route = useRoute()
const store = useCartStore()
const toast = useToast()
const { ventasActivas } = useTiendaEstado()

const cargando = ref(true)
const error = ref('')
const producto = ref<RamoResponse | null>(null)
const imgError = ref(false)
const colorSeleccionadoId = ref<number | null>(null)
const adicionesSeleccionadas = ref<Record<number, number>>({})

const disponibleEfectivo = computed(() => {
  if (!producto.value) return false
  return producto.value.disponibleEfectivo ?? producto.value.disponible
})

const requiereColor = computed(() => (producto.value?.colores?.length ?? 0) > 0)

const adicionesSeleccionadasLista = computed(() => {
  if (!producto.value?.adiciones) return []
  return producto.value.adiciones
    .map(a => ({
      inventarioId: a.inventarioId,
      nombre: a.nombre,
      precioVenta: a.precioVenta,
      cantidad: adicionesSeleccionadas.value[a.inventarioId] ?? 0,
    }))
    .filter(a => a.cantidad > 0)
})

const precioUnitario = computed(() => {
  const base = producto.value?.precioRamo ?? 0
  return base + adicionesSeleccionadasLista.value.reduce((sum, a) => sum + a.precioVenta * a.cantidad, 0)
})

const descuentoPct = computed(() => Number(store.promociones?.descuento?.porcentaje ?? 0))
const precioFinal = computed(() => descuentoPct.value > 0
  ? Math.round(precioUnitario.value * (1 - descuentoPct.value / 100))
  : precioUnitario.value)

const puedeAgregar = computed(() =>
  ventasActivas.value && disponibleEfectivo.value && (!requiereColor.value || colorSeleccionadoId.value != null)
)

onMounted(async () => {
  if (!store.promocionesCargadas) store.cargarPromociones()
  const id = Number(route.params.id)
  if (!Number.isFinite(id)) {
    error.value = 'Producto no válido.'
    cargando.value = false
    return
  }
  try {
    producto.value = await ramoService.obtener(id)
    useHead({ title: `${producto.value.nombreRamo} | Flores Eternas LP` })
  } catch {
    error.value = 'No encontramos este producto o no está disponible.'
  } finally {
    cargando.value = false
  }
})

function cantidadAdicion(inventarioId: number): number {
  return adicionesSeleccionadas.value[inventarioId] ?? 0
}

function maxAdicion(adicion: RamoAdicion): number {
  if (adicion.stockVendible != null && adicion.stockVendible > 0) {
    return Math.max(1, Math.floor(adicion.stockVendible))
  }
  return 99
}

function cambiarAdicion(adicion: RamoAdicion, delta: number) {
  if (adicion.disponibleEfectivo === false) return
  const actual = cantidadAdicion(adicion.inventarioId)
  const nueva = Math.min(maxAdicion(adicion), Math.max(0, actual + delta))
  if (nueva <= 0) {
    delete adicionesSeleccionadas.value[adicion.inventarioId]
  } else {
    adicionesSeleccionadas.value[adicion.inventarioId] = nueva
  }
}

function agregarAlCarrito() {
  if (!producto.value || !puedeAgregar.value) return
  if (!ventasActivas.value) return
  const color = producto.value.colores?.find(c => c.id === colorSeleccionadoId.value) ?? null
  store.agregarItem({
    id: producto.value.id,
    nombre: producto.value.nombreRamo,
    foto: producto.value.fotoRamo,
    precio: producto.value.precioRamo,
    stockVendible: producto.value.stockVendible,
    disponibleEfectivo: disponibleEfectivo.value,
  }, {
    colorId: color?.id ?? null,
    colorRamo: color?.descripcionColor ?? null,
    adiciones: adicionesSeleccionadasLista.value,
  })
  toast.success('Producto añadido al carrito')
}

const colorPalette: Record<string, string> = {
  rojo: 'bg-red-400',
  azul: 'bg-blue-400',
  verde: 'bg-green-400',
  amarillo: 'bg-yellow-400',
  blanco: 'bg-gray-100 border border-gray-300',
  rosado: 'bg-pink-400',
  morado: 'bg-purple-400',
  naranja: 'bg-orange-400',
  cafe: 'bg-amber-700',
  negro: 'bg-gray-800',
}

function colorDotClass(color?: string): string {
  if (!color) return 'bg-gray-300'
  const c = color.toLowerCase()
  for (const [key, cls] of Object.entries(colorPalette)) {
    if (c.includes(key)) return cls
  }
  return 'bg-gray-300'
}
</script>
