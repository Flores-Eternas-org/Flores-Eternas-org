<template>
  <div>
    <h2 class="text-lg font-serif text-text-primary mb-4">Colores disponibles para las flores</h2>

    <div class="flex flex-wrap items-end gap-2">
      <div class="flex-1 max-w-md">
        <label class="block text-sm text-text-primary font-medium mb-1">Nombre del color</label>
        <input
          v-model="store.colFormNombre"
          type="text"
          maxlength="60"
          :class="campoInvalido"
          placeholder="Ej. Rojo"
          @keyup.enter="validarYGuardar"
        />
      </div>
      <button
        type="button"
        @click="validarYGuardar"
        :disabled="store.colLoading"
        class="px-6 py-2 rounded-lg text-sm font-medium transition-colors"
        :class="store.colLoading ? 'opacity-50 cursor-not-allowed bg-gray-300' : 'bg-btn-primary text-btn-primary-text hover:opacity-90'"
      >
        {{ store.colLoading ? 'Guardando...' : store.esEdicionCol ? 'Guardar' : 'Añadir' }}
      </button>
      <button
        v-if="store.esEdicionCol"
        type="button"
        @click="cancelarEdicion"
        class="px-6 py-2 rounded-lg text-sm font-medium bg-gray-200 text-gray-600 hover:bg-gray-300"
      >
        Cancelar
      </button>
    </div>

    <ul v-if="erroresVisibles.length > 0" class="space-y-1 mt-2">
      <li v-for="err in erroresVisibles" :key="err" class="text-red-600 text-sm">• {{ err }}</li>
    </ul>
    <p v-if="store.colError && erroresVisibles.length === 0" class="text-red-600 text-sm mt-2">{{ store.colError }}</p>

    <hr class="my-6 border-border-soft" />

    <input
      v-model="searchQuery"
      type="text"
      placeholder="Buscar color..."
      class="w-full sm:max-w-xs rounded-lg border border-border-soft bg-bg-input px-3 py-2 text-sm text-text-primary focus:outline-none focus:ring-2 focus:ring-btn-primary mb-4"
    />

    <div class="bg-bg-card rounded-xl overflow-hidden">
      <div v-if="filteredColores.length > 0" class="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 gap-3 p-3">
        <div
          v-for="color in filteredColores"
          :key="color.id"
          class="bg-white border border-border-soft rounded-xl p-3 shadow-sm flex items-center justify-between gap-2"
          :class="store.colEditandoId === color.id ? 'bg-btn-primary/50' : ''"
        >
          <span class="text-sm text-text-primary font-medium truncate">{{ color.descripcionColor }}</span>
          <span class="flex gap-1 flex-shrink-0">
            <button type="button" @click="store.editarColor(color)" class="px-2 py-1 text-sm text-text-primary hover:opacity-80" title="Editar">
              <Icon icon="mdi:pencil-outline" class="text-lg" />
            </button>
            <button type="button" @click="confirmarEliminar(color)" class="px-2 py-1 text-sm text-[#A52A2A] hover:text-[#7C1D1B]" title="Eliminar">
              <Icon icon="mdi:delete-outline" class="text-lg" />
            </button>
          </span>
        </div>
      </div>
      <p v-else class="text-sm text-text-primary text-center py-8">
        {{ store.colores.length === 0 ? 'No hay colores añadidos aún.' : 'No se encontraron colores.' }}
      </p>
    </div>

    <div
      v-if="modalEliminar"
      class="fixed inset-0 z-50 flex items-center justify-center bg-black/40"
      @click.self="modalEliminar = null"
    >
      <div class="bg-white rounded-xl p-6 max-w-sm mx-4 shadow-xl">
        <template v-if="ramosConColor.length > 0">
          <div class="flex items-center gap-2 mb-3">
            <Icon icon="mdi:alert-circle-outline" class="text-xl text-amber-500" />
            <p class="font-medium text-text-primary">No se puede eliminar</p>
          </div>
          <p class="text-text-primary mb-4">
            El color <strong>{{ modalEliminar.descripcionColor }}</strong> está siendo usado en
            <strong>{{ ramosConColor.length }} ramo{{ ramosConColor.length !== 1 ? 's' : '' }}</strong>.
            Elimina o edita esos ramos primero.
          </p>
          <button type="button" @click="modalEliminar = null" class="px-4 py-2 rounded-lg text-sm bg-btn-primary text-btn-primary-text hover:opacity-90">
            Entendido
          </button>
        </template>
        <template v-else>
          <p class="text-text-primary mb-4">
            ¿Estás seguro de que deseas eliminar el color <strong>{{ modalEliminar.descripcionColor }}</strong>?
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
import type { ColorFlor } from '../../models/color-flor.model'
import { useToast } from '~/composables/useToast'

const store = useNegocioStore()
const toast = useToast()

const colorSearch = ref('')
const searchQuery = colorSearch
const modalEliminar = ref<ColorFlor | null>(null)
const erroresVisibles = ref<string[]>([])

const campoInvalido = computed(() =>
  !store.colFormNombre.trim() && erroresVisibles.value.length > 0
    ? 'w-full rounded-lg border border-red-400 bg-bg-input px-3 py-2 text-sm text-text-primary focus:outline-none focus:ring-2 focus:ring-red-400'
    : 'w-full rounded-lg border border-border-soft bg-bg-input px-3 py-2 text-sm text-text-primary focus:outline-none focus:ring-2 focus:ring-btn-primary'
)

watch(() => store.colEditandoId, () => { erroresVisibles.value = [] })

const filteredColores = computed(() => {
  let items = store.colores
  if (colorSearch.value.trim()) {
    const q = colorSearch.value.trim().toLowerCase()
    items = items.filter(c => c.descripcionColor.toLowerCase().includes(q))
  }
  return items
})

const ramosConColor = computed(() => {
  if (!modalEliminar.value) return []
  const id = modalEliminar.value.id
  return store.ramos.filter(r => r.disponible !== false && r.detallesRamo.some(d => d.colorFlor.id === id))
})

function cancelarEdicion() {
  store.resetColForm()
  erroresVisibles.value = []
}

function validarYGuardar() {
  erroresVisibles.value = []
  if (!store.colFormNombre.trim()) {
    erroresVisibles.value = ['Falta el nombre del color']
    return
  }
  guardarColor()
}

async function guardarColor() {
  const esEdicion = store.esEdicionCol
  await store.guardarColor()
  if (!store.colError) {
    toast.success(esEdicion ? 'Color actualizado con éxito' : 'Color creado con éxito')
    erroresVisibles.value = []
  }
}

function confirmarEliminar(color: ColorFlor) {
  modalEliminar.value = color
}

async function ejecutarEliminar() {
  if (modalEliminar.value) {
    await store.eliminarColor(modalEliminar.value.id)
    if (!store.colError) {
      toast.success('Color eliminado con éxito')
    }
    modalEliminar.value = null
  }
}
</script>
