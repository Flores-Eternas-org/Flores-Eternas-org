<template>
  <div>
    <h2 class="text-xl font-serif text-text-primary mb-4">Gestiona tus eventos</h2>

    <div class="flex flex-wrap items-end gap-3">
      <div class="flex-1 min-w-56 max-w-md">
        <label class="block text-sm text-text-primary font-medium mb-1">Nombre del evento</label>
        <input
          v-model="store.catFormNombre"
          type="text"
          maxlength="100"
          :class="campoInvalido('nombre')"
          placeholder="Ej. San Valentín"
        />
      </div>
      <div>
        <label class="block text-sm text-text-primary font-medium mb-1">Color del título</label>
        <div class="flex items-center gap-2">
          <input
            type="color"
            :value="store.catFormColor || '#7A4E2D'"
            class="h-10 w-12 rounded-lg border border-border-soft bg-bg-input cursor-pointer"
            @input="store.catFormColor = ($event.target as HTMLInputElement).value"
          />
          <button
            type="button"
            class="text-xs text-text-primary/70 underline"
            @click="store.catFormColor = null"
          >
            Sin color
          </button>
        </div>
      </div>
      <button
        type="button"
        @click="validarYGuardar"
        :disabled="store.catLoading"
        class="px-6 py-2 rounded-lg text-sm font-medium transition-colors"
        :class="store.catLoading ? 'opacity-50 cursor-not-allowed bg-gray-300' : 'bg-btn-primary text-btn-primary-text hover:opacity-90'"
      >
        {{ store.catLoading ? 'Guardando...' : store.esEdicionCat ? 'Guardar' : 'Añadir' }}
      </button>
      <button
        v-if="store.esEdicionCat"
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
    <p v-if="store.catError && erroresVisibles.length === 0" class="text-red-600 text-sm mt-2">{{ store.catError }}</p>

    <hr class="my-6 border-border-soft" />

    <div class="mb-4">
      <input
        v-model="searchQuery"
        type="text"
        placeholder="Buscar evento por nombre..."
        class="w-full sm:max-w-xs rounded-lg border border-border-soft bg-bg-input px-3 py-2 text-sm text-text-primary focus:outline-none focus:ring-2 focus:ring-btn-primary"
      />
    </div>

    <div class="bg-bg-card rounded-xl overflow-hidden">
      <div v-if="filteredCategorias.length > 0" class="flex flex-col gap-2 p-3">
        <div
          v-for="cat in filteredCategorias"
          :key="cat.id"
          class="bg-white border border-border-soft rounded-xl px-3 py-2 shadow-sm flex items-center justify-between gap-2"
          :class="store.catEditandoId === cat.id ? 'bg-btn-primary/50' : ''"
        >
          <span class="flex items-center gap-2 min-w-0">
            <span class="w-4 h-4 rounded-full border border-border-soft shrink-0" :style="{ backgroundColor: cat.color || '#7A4E2D' }" />
            <span class="text-sm text-text-primary font-medium truncate" :style="cat.color ? { color: cat.color } : {}">{{ cat.descripcionCategoriaRamo }}</span>
          </span>
          <span class="flex gap-1 flex-shrink-0">
            <button type="button" @click="store.editarCategoria(cat)" class="px-2 py-1 text-sm text-text-primary hover:opacity-80" title="Editar">
              <Icon icon="mdi:pencil-outline" class="text-lg" />
            </button>
            <button type="button" @click="confirmarEliminar(cat)" class="px-2 py-1 text-sm text-[#A52A2A] hover:text-[#7C1D1B]" title="Eliminar">
              <Icon icon="mdi:delete-outline" class="text-lg" />
            </button>
          </span>
        </div>
      </div>
      <p v-else class="text-sm text-text-primary text-center py-8">
        {{ store.categoriasVisibles.length === 0 ? 'No hay eventos creados aún.' : 'No se encontraron eventos.' }}
      </p>
    </div>

    <div
      v-if="modalEliminar"
      class="fixed inset-0 z-50 flex items-center justify-center bg-black/40"
      @click.self="modalEliminar = null"
    >
      <div class="bg-white rounded-xl p-6 max-w-sm mx-4 shadow-xl">
        <template v-if="ramosEnCategoria.length > 0">
          <div class="flex items-center gap-2 mb-3">
            <Icon icon="mdi:alert-circle-outline" class="text-xl text-amber-500" />
            <p class="font-medium text-text-primary">No se puede eliminar</p>
          </div>
          <p class="text-text-primary mb-4">
            El evento <strong>{{ modalEliminar.descripcionCategoriaRamo }}</strong> tiene
            <strong>{{ ramosEnCategoria.length }} ramo{{ ramosEnCategoria.length !== 1 ? 's' : '' }}</strong> asociado{{ ramosEnCategoria.length !== 1 ? 's' : '' }}.
            Elimina o cambia la categoría de esos ramos primero.
          </p>
          <button type="button" @click="modalEliminar = null" class="px-4 py-2 rounded-lg text-sm bg-btn-primary text-btn-primary-text hover:opacity-90">
            Entendido
          </button>
        </template>
        <template v-else>
          <p class="text-text-primary mb-4">
            ¿Estás seguro de que deseas eliminar el evento <strong>{{ modalEliminar.descripcionCategoriaRamo }}</strong>?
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
import type { CategoriaRamo } from '../../models/categoria-ramo.model'
import { useToast } from '~/composables/useToast'

const store = useNegocioStore()
const toast = useToast()

const searchQuery = ref('')
const modalEliminar = ref<CategoriaRamo | null>(null)
const erroresVisibles = ref<string[]>([])

const camposInvalidos = computed(() => ({
  nombre: !store.catFormNombre.trim()
}))

const erroresValidacion = computed(() => {
  const errores: string[] = []
  if (camposInvalidos.value.nombre) errores.push('Falta el nombre del evento')
  return errores
})

function campoInvalido(nombre: string) {
  return camposInvalidos.value[nombre as keyof typeof camposInvalidos.value] && erroresVisibles.value.length > 0
    ? 'w-full rounded-lg border border-red-400 bg-bg-input px-3 py-2 text-sm text-text-primary focus:outline-none focus:ring-2 focus:ring-red-400'
    : 'w-full rounded-lg border border-border-soft bg-bg-input px-3 py-2 text-sm text-text-primary focus:outline-none focus:ring-2 focus:ring-btn-primary'
}

watch(() => store.catEditandoId, () => {
  erroresVisibles.value = []
})

const ramosEnCategoria = computed(() => {
  if (!modalEliminar.value) return []
  return store.ramos.filter(r => r.disponible !== false && r.categoria?.id === modalEliminar.value!.id)
})

const filteredCategorias = computed(() => {
  if (!searchQuery.value.trim()) return store.categoriasVisibles
  const q = searchQuery.value.trim().toLowerCase()
  return store.categoriasVisibles.filter(c => c.descripcionCategoriaRamo.toLowerCase().includes(q))
})

function cancelarEdicion() {
  store.resetCatForm()
  erroresVisibles.value = []
}

function validarYGuardar() {
  erroresVisibles.value = erroresValidacion.value
  if (erroresVisibles.value.length > 0) return
  guardarCategoria()
}

async function guardarCategoria() {
  const esEdicion = store.esEdicionCat
  await store.guardarCategoria()
  if (!store.catError) {
    toast.success(esEdicion ? 'Evento actualizado con éxito' : 'Evento creado con éxito')
    erroresVisibles.value = []
  }
}

function confirmarEliminar(cat: CategoriaRamo) {
  modalEliminar.value = cat
}

async function ejecutarEliminar() {
  if (modalEliminar.value) {
    await store.eliminarCategoria(modalEliminar.value.id)
    if (!store.catError) {
      toast.success('Evento eliminado con éxito')
    }
    modalEliminar.value = null
  }
}
</script>
