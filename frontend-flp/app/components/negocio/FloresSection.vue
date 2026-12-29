<template>
  <div>
    <h2 class="text-lg font-serif text-text-primary mb-4">Flores disponibles para ramos personalizados</h2>

    <div class="grid grid-cols-1 sm:grid-cols-3 gap-3">
      <div>
        <label class="block text-sm text-text-primary font-medium mb-1">Nombre de la flor</label>
        <input
          v-model="store.florFormDescripcion"
          type="text"
          maxlength="100"
          :class="campoInvalido('nombre')"
          placeholder="Ej. Rosa"
        />
      </div>
      <div class="sm:col-span-2">
        <label class="block text-sm text-text-primary font-medium mb-1">Icono</label>
        <button
          type="button"
          class="text-xs text-text-primary/60 hover:text-text-primary mb-1"
          :class="!store.florFormIcono ? 'font-semibold text-btn-primary' : ''"
          @click="store.florFormIcono = null"
        >
          Sin icono
        </button>
        <div class="grid grid-cols-8 sm:grid-cols-10 gap-1">
          <button
            v-for="ico in iconosDisponibles"
            :key="ico"
            type="button"
            class="w-8 h-8 rounded-lg flex items-center justify-center transition-all"
            :class="store.florFormIcono === ico ? 'ring-2 ring-btn-primary bg-btn-primary/10' : 'hover:bg-bg-input border border-border-soft'"
            @click="store.florFormIcono = ico"
          >
            <Icon :icon="ico" class="text-lg" :style="iconoStyleVivo" />
          </button>
        </div>
      </div>
    </div>

    <div class="flex items-end gap-3 mt-3">
      <div>
        <label class="block text-sm text-text-primary font-medium mb-1">Color del icono</label>
        <button
          type="button"
          class="text-xs text-text-primary/60 hover:text-text-primary mb-1"
          :class="!store.florFormIconoColor ? 'font-semibold text-btn-primary' : ''"
          @click="store.florFormIconoColor = null"
        >
          Por defecto
        </button>
        <div class="flex flex-wrap gap-1.5 max-w-md">
          <button
            v-for="c in coloresPastel"
            :key="c"
            type="button"
            class="w-6 h-6 rounded-full transition-all"
            :style="{ backgroundColor: c }"
            :class="store.florFormIconoColor === c ? 'ring-2 ring-btn-primary ring-offset-1' : 'hover:scale-110'"
            @click="store.florFormIconoColor = c"
          />
        </div>
      </div>
      <div v-if="store.florFormIcono" class="flex items-center gap-2 pb-1">
        <Icon :icon="store.florFormIcono" class="text-3xl" :style="iconoStyleVivo" />
        <span class="text-xs text-text-primary/50">Vista previa</span>
      </div>
    </div>

    <div class="mt-4 p-4 rounded-xl bg-bg-card/60 border border-border-soft/60">
      <p class="text-sm font-medium text-text-primary">Precios por cantidad</p>
      <p class="text-xs text-text-primary/60 mb-3">
        Cada precio es el total fijo para esa cantidad. El cliente solo podrá elegir las cantidades registradas aquí.
      </p>
      <div v-for="(tier, idx) in store.florFormPrecios" :key="idx" class="flex items-end gap-2 mb-2">
        <div class="w-32">
          <label class="block text-xs text-text-primary/70 mb-1">Cantidad</label>
          <input
            v-model.number="tier.cantidad"
            type="number"
            min="1"
            step="1"
            class="w-full rounded-lg border border-border-soft bg-bg-input px-2 py-2 text-sm text-text-primary focus:outline-none focus:ring-2 focus:ring-btn-primary"
          />
        </div>
        <div class="w-44">
          <label class="block text-xs text-text-primary/70 mb-1">Precio (COP)</label>
          <input
            v-model.number="tier.precio"
            type="number"
            min="0"
            step="1"
            class="w-full rounded-lg border border-border-soft bg-bg-input px-2 py-2 text-sm text-text-primary focus:outline-none focus:ring-2 focus:ring-btn-primary"
          />
        </div>
        <button
          type="button"
          class="mb-0.5 px-2 py-2 text-[#A52A2A] hover:text-[#7C1D1B] text-lg leading-none"
          title="Eliminar cantidad"
          @click="store.florFormPrecios.splice(idx, 1)"
        >
          <Icon icon="mdi:close" />
        </button>
      </div>
      <button
        type="button"
        class="text-sm text-btn-primary-text underline hover:opacity-80"
        @click="store.florFormPrecios.push({ cantidad: null, precio: null })"
      >
        + Añadir cantidad
      </button>
    </div>

    <div class="flex gap-2 mt-4">
      <button
        type="button"
        @click="validarYGuardarFlor"
        :disabled="store.florLoading"
        class="px-6 py-2 rounded-lg text-sm font-medium transition-colors"
        :class="store.florLoading ? 'opacity-50 cursor-not-allowed bg-gray-300' : 'bg-btn-primary text-btn-primary-text hover:opacity-90'"
      >
        {{ store.florLoading ? 'Guardando...' : store.esEdicionFlor ? 'Guardar' : 'Añadir' }}
      </button>
      <button
        v-if="store.esEdicionFlor"
        type="button"
        @click="cancelarEdicionFlor"
        class="px-6 py-2 rounded-lg text-sm font-medium bg-gray-200 text-gray-600 hover:bg-gray-300"
      >
        Cancelar
      </button>
    </div>

    <ul v-if="erroresVisibles.length > 0" class="space-y-1 mt-2">
      <li v-for="err in erroresVisibles" :key="err" class="text-red-600 text-sm">• {{ err }}</li>
    </ul>
    <p v-if="store.florError && erroresVisibles.length === 0" class="text-red-600 text-sm mt-2">{{ store.florError }}</p>

    <hr class="my-6 border-border-soft" />

    <div class="mb-4">
      <input
        v-model="florSearch"
        type="text"
        placeholder="Buscar flor..."
        class="w-full sm:max-w-xs rounded-lg border border-border-soft bg-bg-input px-3 py-2 text-sm text-text-primary focus:outline-none focus:ring-2 focus:ring-btn-primary"
      />
    </div>

    <div class="bg-bg-card rounded-xl overflow-hidden">
      <div v-if="filteredFlores.length > 0" class="flex flex-col gap-2 p-3">
        <div
          v-for="flor in filteredFlores"
          :key="flor.id"
          class="bg-white border border-border-soft rounded-xl px-3 py-2 shadow-sm flex items-center gap-3"
          :class="store.florEditandoId === flor.id ? 'bg-btn-primary/50' : ''"
        >
          <Icon :icon="flor.icono || 'mdi:flower-tulip-outline'" class="text-2xl flex-shrink-0" :style="{ color: flor.iconoColor || undefined }" />
          <div class="flex-1 min-w-0">
            <p class="text-sm font-medium text-text-primary truncate">{{ flor.descripcionFlor }}</p>
            <p class="text-xs text-text-primary/60 truncate">
              {{ preciosResumen(flor) }}
            </p>
          </div>
          <span class="flex gap-1 flex-shrink-0">
            <button type="button" @click="store.editarFlor(flor)" class="px-2 py-1 text-sm text-text-primary hover:opacity-80" title="Editar">
              <Icon icon="mdi:pencil-outline" class="text-lg" />
            </button>
            <button type="button" @click="confirmarEliminar(flor)" class="px-2 py-1 text-sm text-[#A52A2A] hover:text-[#7C1D1B]" title="Eliminar">
              <Icon icon="mdi:delete-outline" class="text-lg" />
            </button>
          </span>
        </div>
      </div>
      <p v-else class="text-sm text-text-primary text-center py-8">
        {{ store.flores.length === 0 ? 'No hay flores añadidas aún.' : 'No se encontraron flores.' }}
      </p>
    </div>

    <div
      v-if="modalEliminar"
      class="fixed inset-0 z-50 flex items-center justify-center bg-black/40"
      @click.self="modalEliminar = null"
    >
      <div class="bg-white rounded-xl p-6 max-w-sm mx-4 shadow-xl">
        <template v-if="ramosConFlor.length > 0">
          <div class="flex items-center gap-2 mb-3">
            <Icon icon="mdi:alert-circle-outline" class="text-xl text-amber-500" />
            <p class="font-medium text-text-primary">No se puede eliminar</p>
          </div>
          <p class="text-text-primary mb-4">
            La flor <strong>{{ modalEliminar.descripcionFlor }}</strong> está siendo usada en
            <strong>{{ ramosConFlor.length }} ramo{{ ramosConFlor.length !== 1 ? 's' : '' }}</strong>.
            Elimina o edita esos ramos primero.
          </p>
          <button type="button" @click="modalEliminar = null" class="px-4 py-2 rounded-lg text-sm bg-btn-primary text-btn-primary-text hover:opacity-90">
            Entendido
          </button>
        </template>
        <template v-else>
          <p class="text-text-primary mb-4">
            ¿Estás seguro de que deseas eliminar la flor <strong>{{ modalEliminar.descripcionFlor }}</strong>?
          </p>
          <div class="flex justify-end gap-2">
            <button type="button" @click="modalEliminar = null" class="px-4 py-2 rounded-lg text-sm bg-gray-200 text-gray-600 hover:bg-gray-300">Cancelar</button>
            <button type="button" @click="ejecutarEliminar" class="px-4 py-2 rounded-lg text-sm bg-red-500 text-white hover:bg-red-600">Eliminar</button>
          </div>
        </template>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, watch } from 'vue'
import { useNegocioStore } from '../../stores/negocio.store'
import type { TipoFlor } from '../../models/tipo-flor.model'
import { useToast } from '~/composables/useToast'
import { formatoPrecio } from '~/utils/formatters'

const store = useNegocioStore()
const toast = useToast()

const iconosDisponibles = [
  'mdi:flower-tulip', 'mdi:flower-tulip-outline', 'mdi:nature', 'mdi:nature-outline',
  'mdi:flower', 'mdi:flower-outline', 'mdi:flower-poppy', 'mdi:flower-lotus',
  'mdi:flower-lotus-outline', 'mdi:sprout', 'mdi:sprout-outline', 'mdi:leaf',
  'mdi:leaf-maple', 'mdi:plant', 'mdi:plant-outline', 'mdi:cactus',
  'mdi:grass', 'mdi:flower-pollen', 'mdi:flower-pollen-outline',
]

const coloresPastel = [
  '#FF0000', '#FF4500', '#FF8C00', '#FFD700',
  '#ADFF2F', '#00FF00', '#00CED1', '#0000FF',
  '#4B0082', '#8B008B', '#FF1493', '#FF69B4',
  '#FFA07A', '#F0E68C', '#98FB98', '#87CEEB',
  '#DDA0DD', '#FFB6C1', '#C0C0C0', '#808080',
  '#8B4513', '#2F4F4F', '#191970', '#800000',
]

const iconoStyleVivo = computed(() => store.florFormIconoColor ? { color: store.florFormIconoColor } : {})

const florSearch = ref('')
const modalEliminar = ref<TipoFlor | null>(null)
const erroresVisibles = ref<string[]>([])

const camposInvalidos = computed(() => {
  const tiers = store.florFormPrecios
  const cantidades = tiers.map(t => t.cantidad).filter((c): c is number => c != null)
  return {
    nombre: !store.florFormDescripcion.trim(),
    precios: tiers.length === 0
      || tiers.some(t => t.cantidad == null || t.cantidad <= 0 || t.precio == null || t.precio <= 0)
      || new Set(cantidades).size !== cantidades.length,
  }
})

const erroresValidacion = computed(() => {
  const e: string[] = []
  if (camposInvalidos.value.nombre) e.push('Falta el nombre de la flor')
  if (camposInvalidos.value.precios) e.push('Agrega al menos un precio por cantidad válido, sin cantidades repetidas')
  return e
})

function campoInvalido(nombre: string) {
  return camposInvalidos.value[nombre as keyof typeof camposInvalidos.value] && erroresVisibles.value.length > 0
    ? 'w-full rounded-lg border border-red-400 bg-bg-input px-3 py-2 text-sm text-text-primary focus:outline-none focus:ring-2 focus:ring-red-400'
    : 'w-full rounded-lg border border-border-soft bg-bg-input px-3 py-2 text-sm text-text-primary focus:outline-none focus:ring-2 focus:ring-btn-primary'
}

watch(() => store.florEditandoId, () => { erroresVisibles.value = [] })

const filteredFlores = computed(() => {
  let items = store.flores
  if (florSearch.value.trim()) {
    const q = florSearch.value.trim().toLowerCase()
    items = items.filter(f => f.descripcionFlor.toLowerCase().includes(q))
  }
  return items
})

function preciosResumen(flor: TipoFlor): string {
  const tiers = flor.precios ?? []
  if (tiers.length > 0) {
    return tiers.map(t => `${t.cantidad} → $${formatoPrecio(t.precio)}`).join(' · ')
  }
  return flor.precioUnidad ? `1 → $${formatoPrecio(flor.precioUnidad)}` : 'Sin precios'
}

const ramosConFlor = computed(() => {
  if (!modalEliminar.value) return []
  const id = modalEliminar.value.id
  return store.ramos.filter(r => r.disponible !== false && r.detallesRamo.some(d => d.tipoFlor.id === id))
})

function cancelarEdicionFlor() {
  store.resetFlorForm()
  erroresVisibles.value = []
}

function validarYGuardarFlor() {
  erroresVisibles.value = erroresValidacion.value
  if (erroresVisibles.value.length > 0) return
  guardarFlor()
}

async function guardarFlor() {
  const esEdicion = store.esEdicionFlor
  await store.guardarFlor()
  if (!store.florError) {
    toast.success(esEdicion ? 'Flor actualizada con éxito' : 'Flor creada con éxito')
    erroresVisibles.value = []
  }
}

function confirmarEliminar(flor: TipoFlor) {
  modalEliminar.value = flor
}

async function ejecutarEliminar() {
  if (modalEliminar.value) {
    await store.eliminarFlor(modalEliminar.value.id)
    if (!store.florError) {
      toast.success('Flor eliminada con éxito')
    }
    modalEliminar.value = null
  }
}
</script>
