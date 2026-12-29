<template>
  <div class="space-y-2">
    <p v-if="modelValue.length === 0" class="text-xs text-text-primary/50">
      Sin insumos configurados. Se usará el inventario directo cuando aplique.
    </p>
    <div
      v-for="(regla, idx) in modelValue"
      :key="idx"
      class="flex flex-wrap sm:flex-nowrap items-end gap-2 p-2 rounded-lg bg-bg-card"
    >
      <div class="flex-1 min-w-[140px]">
        <label class="block text-xs text-text-primary/70 mb-1">Insumo</label>
        <select
          :value="regla.inventarioInsumoId ?? ''"
          :disabled="disabled"
          class="w-full rounded-lg border border-border-soft bg-bg-input px-2 py-2 text-sm text-text-primary focus:outline-none focus:ring-2 focus:ring-btn-primary"
          @change="onInsumoChange(idx, ($event.target as HTMLSelectElement).value)"
        >
          <option value="" disabled>Seleccione...</option>
          <option
            v-for="insumo in insumosFiltrados(regla.inventarioInsumoId)"
            :key="insumo.id"
            :value="insumo.id"
          >
            {{ insumo.nombre }} ({{ etiquetaUnidad(insumo.unidadMedida) }})
          </option>
        </select>
      </div>
      <div class="w-28">
        <label class="block text-xs text-text-primary/70 mb-1">Cantidad</label>
        <input
          type="number"
          min="0"
          :step="pasoRegla(regla.inventarioInsumoId)"
          :value="regla.cantidad ?? ''"
          :disabled="disabled"
          class="w-full rounded-lg border border-border-soft bg-bg-input px-2 py-2 text-sm text-text-primary focus:outline-none focus:ring-2 focus:ring-btn-primary"
          @input="onCantidadChange(idx, ($event.target as HTMLInputElement).value)"
        />
      </div>
      <div v-if="regla.inventarioInsumoId" class="text-[11px] text-text-primary/60 pb-2 whitespace-nowrap">
        {{ unidadDe(regla.inventarioInsumoId) }}
      </div>
      <button
        type="button"
        :disabled="disabled"
        class="mb-0.5 px-2 py-2 text-[#A52A2A] hover:text-[#7C1D1B] text-lg leading-none disabled:opacity-40"
        title="Eliminar insumo"
        @click="eliminar(idx)"
      >
        <Icon icon="mdi:close" />
      </button>
    </div>
    <button
      type="button"
      :disabled="disabled"
      class="text-sm text-btn-primary-text underline hover:opacity-80 disabled:opacity-40"
      @click="agregar"
    >
      + Añadir insumo
    </button>
  </div>
</template>

<script setup lang="ts">
import type { Inventario } from '~/models/inventario.model'
import { etiquetaUnidad, permiteDecimales } from '~/models/inventario.model'
import type { ReglaConsumoForm } from '~/models/consumo.model'

const props = withDefaults(defineProps<{
  modelValue: ReglaConsumoForm[]
  insumos: Inventario[]
  excluirInsumoId?: number | null
  disabled?: boolean
}>(), {
  excluirInsumoId: null,
  disabled: false,
})

const emit = defineEmits<{
  'update:modelValue': [value: ReglaConsumoForm[]]
}>()

function insumosFiltrados(actualId: number | null) {
  const usados = new Set(
    props.modelValue
      .map(r => r.inventarioInsumoId)
      .filter((id): id is number => id != null && id !== actualId)
  )
  return props.insumos.filter(i => !usados.has(i.id) && i.id !== props.excluirInsumoId)
}

function insumoDe(id: number | null) {
  if (id == null) return null
  return props.insumos.find(i => i.id === id) ?? null
}

function unidadDe(id: number | null) {
  const insumo = insumoDe(id)
  return insumo ? etiquetaUnidad(insumo.unidadMedida) : ''
}

function pasoRegla(id: number | null) {
  const insumo = insumoDe(id)
  return permiteDecimales(insumo?.unidadMedida) ? 0.001 : 1
}

function onInsumoChange(index: number, value: string) {
  const copia = props.modelValue.map(r => ({ ...r }))
  copia[index].inventarioInsumoId = value ? Number(value) : null
  emit('update:modelValue', copia)
}

function onCantidadChange(index: number, value: string) {
  const copia = props.modelValue.map(r => ({ ...r }))
  copia[index].cantidad = value === '' ? null : Number(value)
  emit('update:modelValue', copia)
}

function agregar() {
  emit('update:modelValue', [...props.modelValue, { inventarioInsumoId: null, cantidad: 1, descripcion: '' }])
}

function eliminar(index: number) {
  emit('update:modelValue', props.modelValue.filter((_, i) => i !== index))
}
</script>
