<template>
  <div class="max-w-4xl mx-auto pb-16">
    <h2 class="text-[#7A4E2D] text-2xl font-radley mb-8 text-center sm:text-left">Diseña tu ramo personalizado</h2>

    <div v-if="loading" class="flex gap-4 px-2">
      <div v-for="i in 4" :key="i" class="flex-shrink-0 w-36 sm:w-44 h-44 rounded-xl bg-[#FFEDE3] animate-pulse" />
    </div>

    <template v-else>
      <section class="mb-8">
        <h3 class="text-[#7A4E2D] font-radley text-lg mb-3">1. Elige tus flores (máximo 2)</h3>
        <div class="flex gap-4 overflow-x-auto pb-2 scrollbar-hide">
          <button
            v-for="flor in tiposFlor"
            :key="flor.id"
            type="button"
            :disabled="!store.isSelected(flor.id) && store.floresSeleccionadas.length >= 2"
            class="flex-shrink-0 w-36 sm:w-44 rounded-xl shadow-md transition-all duration-200 flex flex-col items-center justify-center gap-2 p-4 text-left disabled:cursor-not-allowed"
            :class="store.isSelected(flor.id) ? 'bg-[#FFDCC8] ring-2 ring-[#7A4E2D]' : 'bg-[#FFEDE3] hover:bg-[#FFE8DD] disabled:opacity-50'"
            @click="store.toggleFlor(flor)"
          >
            <span
              class="w-7 h-7 rounded-full flex items-center justify-center text-sm font-bold"
              :class="store.isSelected(flor.id) ? 'bg-[#7A4E2D] text-white' : 'border-2 border-[#7A4E2D]/30'"
            >{{ store.isSelected(flor.id) ? '✓' : '' }}</span>
            <Icon :icon="flor.icono || 'mdi:flower-tulip-outline'" class="text-3xl" :style="flor.iconoColor ? { color: flor.iconoColor } : {}" />
            <span class="text-[#7A4E2D] text-base font-radley text-center">{{ flor.descripcionFlor }}</span>
            <span class="text-[#7A4E2D] text-[11px] font-lora text-center">{{ resumenTiers(flor) }}</span>
          </button>
        </div>
        <p v-if="store.floresSeleccionadas.length === 0" class="text-red-500 text-sm mt-2 font-radley italic">Selecciona al menos una flor para continuar</p>
        <p v-else-if="store.floresSeleccionadas.length === 2" class="text-amber-600 text-sm mt-2 font-radley italic">Has alcanzado el máximo de 2 tipos de flor</p>
      </section>

      <section v-if="store.floresSeleccionadas.length > 0" class="mb-8">
        <h3 class="text-[#7A4E2D] font-radley text-lg mb-3">2. Elige color y cantidad</h3>
        <div class="space-y-4">
          <div
            v-for="(item, idx) in store.floresSeleccionadas"
            :key="item.tipoFlor.id"
            class="bg-white rounded-xl shadow-sm border border-[#FFEDE3] p-4 flex flex-col sm:flex-row sm:items-end gap-4"
          >
            <div class="flex items-center gap-3 flex-1 min-w-0">
              <Icon :icon="item.tipoFlor.icono || 'mdi:flower-tulip-outline'" class="text-3xl shrink-0" :style="item.tipoFlor.iconoColor ? { color: item.tipoFlor.iconoColor } : {}" />
              <span class="text-[#7A4E2D] font-radley truncate">{{ item.tipoFlor.descripcionFlor }}</span>
            </div>

            <div class="w-full sm:w-44">
              <label class="block text-xs text-[#7A4E2D] font-medium mb-1">Color</label>
              <select
                class="w-full border-2 border-[#FFEDE3] rounded-lg px-3 py-2 text-sm text-[#7A4E2D] bg-white focus:outline-none focus:border-[#7A4E2D]"
                :value="item.colorFlor?.id ?? ''"
                @change="onColorChange(idx, ($event.target as HTMLSelectElement).value)"
              >
                <option value="" disabled>Selecciona un color</option>
                <option v-for="color in colores" :key="color.id" :value="color.id">{{ color.descripcionColor }}</option>
              </select>
            </div>

            <div class="w-full sm:w-60">
              <label class="block text-xs text-[#7A4E2D] font-medium mb-1">Cantidad y precio</label>
              <select
                class="w-full border-2 border-[#FFEDE3] rounded-lg px-3 py-2 text-sm text-[#7A4E2D] bg-white focus:outline-none focus:border-[#7A4E2D]"
                :value="item.cantidad"
                @change="store.setCantidad(idx, Number(($event.target as HTMLSelectElement).value))"
              >
                <option v-for="tier in store.tiersDisponibles(item.tipoFlor)" :key="tier.cantidad" :value="tier.cantidad">
                  {{ tier.cantidad }} {{ item.tipoFlor.descripcionFlor }} — ${{ formatoPrecio(tier.precio) }}
                </option>
              </select>
            </div>

            <button
              type="button"
              class="text-[#A52A2A] hover:text-[#7C1D1B] text-lg p-2 self-start sm:self-auto"
              title="Quitar flor"
              @click="store.toggleFlor(item.tipoFlor)"
            >
              <Icon icon="mdi:close" />
            </button>
          </div>
        </div>
      </section>

      <section class="mb-8">
        <h3 class="text-[#7A4E2D] font-radley text-lg mb-3">3. Adiciones opcionales</h3>
        <p v-if="adiciones.length === 0" class="text-sm text-[#7A4E2D]/60">No hay adiciones disponibles por ahora.</p>
        <div class="grid grid-cols-1 sm:grid-cols-2 gap-3">
          <div
            v-for="item in adiciones"
            :key="item.id"
            class="bg-white rounded-xl shadow-sm border border-[#FFEDE3] p-4 flex flex-col gap-3"
            :class="item.disponibleEfectivo === false ? 'opacity-60' : ''"
          >
            <div class="flex-1">
              <div class="flex items-center justify-between gap-2">
                <p class="text-[#7A4E2D] font-radley">{{ item.nombre }}</p>
                <span class="text-[#7A4E2D] font-lora text-sm shrink-0">${{ formatoPrecio(store.precioAdicion(item)) }}</span>
              </div>
              <p class="text-xs text-gray-500">{{ item.descripcion || '' }}</p>
              <p v-if="item.stockVendible != null" class="text-[11px] text-[#7A4E2D]/60 mt-1">
                Disponible: {{ item.stockVendible }} {{ etiquetaUnidad(item.unidadMedida).toLowerCase() }}
              </p>
              <p v-if="item.disponibleEfectivo === false" class="text-[11px] text-red-500 mt-1">No disponible</p>
            </div>
            <div class="flex items-center justify-end gap-3">
              <button
                type="button"
                class="w-8 h-8 rounded-full bg-[#FFEDE3] text-[#7A4E2D] hover:bg-[#FFDCC8] disabled:opacity-40"
                :disabled="cantidadAdicion(item.id) <= 0"
                @click="store.cambiarCantidadAdicion(item.id, -1)"
              >−</button>
              <span class="text-[#7A4E2D] font-lora w-6 text-center">{{ cantidadAdicion(item.id) }}</span>
              <button
                type="button"
                class="w-8 h-8 rounded-full bg-[#FFEDE3] text-[#7A4E2D] hover:bg-[#FFDCC8] disabled:opacity-40"
                :disabled="item.disponibleEfectivo === false || cantidadAdicion(item.id) >= maxAdicion(item)"
                @click="store.agregarAdicion(item, 1)"
              >+</button>
            </div>
          </div>
        </div>
      </section>

      <section class="bg-white rounded-2xl shadow-lg p-6 flex flex-col sm:flex-row sm:items-center sm:justify-between gap-4">
        <div>
          <p class="text-sm text-gray-500">Total de tu ramo personalizado</p>
          <p class="text-2xl text-[#7A4E2D] font-lora">${{ formatoPrecio(total) }}</p>
        </div>
        <button
          type="button"
          :disabled="!puedeContinuar || !ventasActivas"
          class="px-8 py-3 rounded-full font-serif transition text-lg"
          :class="puedeContinuar && ventasActivas ? 'bg-[#7A4E2D] text-white hover:bg-[#5E3A1F]' : 'bg-gray-200 text-gray-400 cursor-not-allowed'"
          @click="continuar"
        >
          {{ ventasActivas ? 'Continuar al resumen de pago' : 'Ventas pausadas temporalmente' }} →
        </button>
      </section>
      <p v-if="!puedeContinuar" class="text-red-500 text-sm mt-2 text-center font-radley italic">
        Selecciona al menos una flor, su color y cantidad.
      </p>
    </template>
  </div>
</template>

<script setup lang="ts">
definePageMeta({ layout: 'flor' })
import { ref, computed, onMounted } from 'vue'
import { useRamoPersonalizadoStore } from '~/stores/ramoPersonalizado'
import { floresApi } from '~/services/api-client'
import { etiquetaUnidad } from '~/models/inventario.model'
import { useTiendaEstado } from '~/composables/useTiendaEstado'
import { formatoPrecio } from '~/utils/formatters'

const { ventasActivas } = useTiendaEstado()
const store = useRamoPersonalizadoStore()
const router = useRouter()

const tiposFlor = ref<any[]>([])
const colores = ref<any[]>([])
const adiciones = ref<any[]>([])
const loading = ref(true)

onMounted(async () => {
  try {
    const [tipos, cols, adis] = await Promise.all([
      floresApi.getTipos(),
      floresApi.getColores(),
      floresApi.getAdiciones(),
    ])
    tiposFlor.value = tipos ?? []
    colores.value = cols ?? []
    adiciones.value = adis ?? []
  } catch (e) {
    console.error('Error al cargar opciones de personalizado:', e)
  } finally {
    loading.value = false
  }
})

function resumenTiers(flor: any): string {
  const tiers = store.tiersDisponibles(flor)
  if (tiers.length === 0) return 'Sin precios configurados'
  return tiers.map(t => `${t.cantidad} × $${formatoPrecio(t.precio)}`).join(' · ')
}

function onColorChange(idx: number, value: string) {
  const color = colores.value.find(c => String(c.id) === String(value)) ?? null
  store.setColor(idx, color)
}

function cantidadAdicion(id: number): number {
  return store.adiciones.find(a => a.id === id)?.cantidad ?? 0
}

function maxAdicion(item: any): number {
  if (item?.stockVendible == null) return 99
  return Math.max(0, Math.floor(Number(item.stockVendible)))
}

const puedeContinuar = computed(() => {
  if (store.floresSeleccionadas.length === 0) return false
  return store.floresSeleccionadas.every(f => {
    if (!f.colorFlor) return false
    return store.precioFlor(f.tipoFlor, f.cantidad) > 0
  })
})

const total = computed(() => store.calcularTotal())

function continuar() {
  if (!puedeContinuar.value) return
  router.push('/flor/resumen-pedido')
}
</script>

<style scoped>
.scrollbar-hide {
  -ms-overflow-style: none;
  scrollbar-width: none;
}
.scrollbar-hide::-webkit-scrollbar {
  display: none;
}
</style>
