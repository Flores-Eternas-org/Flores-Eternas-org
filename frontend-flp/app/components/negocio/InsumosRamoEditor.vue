<template>
  <div class="space-y-2">
    <p v-if="modelValue.length === 0" class="text-xs text-text-primary/60">
      Sin insumos configurados para este ramo.
    </p>
    <div v-for="(regla, idx) in modelValue" :key="idx" class="flex items-end gap-2">
      <div class="flex-1 min-w-0">
        <label class="block text-xs text-text-primary/70 mb-1">Insumo</label>
        <select
          :value="regla.inventarioInsumoId ?? ''"
          :disabled="disabled"
          class="w-full rounded-lg border border-border-soft bg-bg-input px-2 py-2 text-sm text-text-primary focus:outline-none focus:ring-2 focus:ring-btn-primary disabled:opacity-60"
          @change="actualizar(idx, { inventarioInsumoId: ($event.target as HTMLSelectElement).value ? Number(($event.target as HTMLSelectElement).value) : null })"
        >
          <option value="" disabled>Seleccione...</option>
          <option v-for="insumo in insumosFiltrados(regla.inventarioInsumoId)" :key="insumo.id" :value="insumo.id">
            {{ insumo.nombre }}
          </option>
        </select>
      </div>
      <div class="w-28">
        <label class="block text-xs text-text-primary/70 mb-1">Cantidad</label>
        <input
          :value="regla.cantidad ?? ''"
          type="number"
          min="0"
          :step="pasoCantidad(regla.inventarioInsumoId)"
          :disabled="disabled"
          class="w-full rounded-lg border border-border-soft bg-bg-input px-2 py-2 text-sm text-text-primary focus:outline-none focus:ring-2 focus:ring-btn-primary"
          @input="actualizar(idx, { cantidad: ($event.target as HTMLInputElement).value === '' ? null : Number(($event.target as HTMLInputElement).value) })"
        />
      </div>
      <span class="text-xs text-text-primary/60 pb-2.5 w-16 shrink-0">{{ unidadTexto(regla.inventarioInsumoId) }}</span>
      <button
        type="button"
        :disabled="disabled"
        class="mb-1.5 px-2 py-2 text-[#A52A2A] hover:text-[#7C1D1B] text-lg leading-none"
        title="Quitar insumo"
        @click="quitar(idx)"
      >
        <Icon icon="mdi:close" />
      </button>
    </div>
    <button
      type="button"
      :disabled="disabled"
      class="text-sm text-btn-primary-text underline hover:opacity-80"
      @click="agregar"
    >
      + Añadir insumo
    </button>
  </div>
</template>

<script setup lang="ts">
import { etiquetaUnidad, permiteDecimales } from '~/models/inventario.model'
import type { Inventario } from '~/models/inventario.model'
import type { ReglaConsumoForm } from '~/models/consumo.model'

const props = withDefaults(defineProps<{
  modelValue: ReglaConsumoForm[]
  insumos: Inventario[]
  disabled?: boolean
}>(), {
  disabled: false,
})

const emit = defineEmits<{
  (e: 'update:modelValue', value: ReglaConsumoForm[]): void
}>()

function insumosFiltrados(idActual: number | null) {
  const usados = new Set(props.modelValue.map(r => r.inventarioInsumoId).filter((id): id is number => id != null && id !== idActual))
  return props.insumos.filter(i => !usados.has(i.id))
}

function pasoCantidad(id: number | null): number | string {
  const unidad = props.insumos.find(i => i.id === id)?.unidadMedida
  return permiteDecimales(unidad) ? 0.001 : 1
}

function unidadTexto(id: number | null): string {
  const unidad = props.insumos.find(i => i.id === id)?.unidadMedida
  return unidad ? etiquetaUnidad(unidad).toLowerCase() : ''
}

function actualizar(idx: number, cambios: Partial<ReglaConsumoForm>) {
  const copia = props.modelValue.map((r, i) => i === idx ? { ...r, ...cambios } : { ...r })
  emit('update:modelValue', copia)
}

function agregar() {
  emit('update:modelValue', [...props.modelValue.map(r => ({ ...r })), { inventarioInsumoId: null, cantidad: 1, descripcion: '' }])
}

function quitar(idx: number) {
  emit('update:modelValue', props.modelValue.filter((_, i) => i !== idx).map(r => ({ ...r })))
}
</script>
