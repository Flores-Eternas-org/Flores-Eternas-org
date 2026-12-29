<template>
  <div>
    <input
      :value="texto"
      type="text"
      inputmode="decimal"
      :placeholder="placeholder"
      :disabled="disabled"
      class="w-full rounded-lg border border-border-soft bg-bg-input px-3 py-2 text-sm text-text-primary focus:outline-none focus:ring-2 focus:ring-btn-primary disabled:opacity-60 disabled:cursor-not-allowed"
      @focus="enfocado = true"
      @blur="enfocado = false"
      @input="onInput"
    />
    <p v-if="error" class="text-xs text-red-500 mt-1">{{ error }}</p>
    <p v-else-if="mostrarEquivalencia" class="text-xs text-text-primary/60 mt-1">
      = {{ formatearCantidad(valor) }} {{ unidadTexto }}
    </p>
  </div>
</template>

<script setup lang="ts">
import { computed, ref, watch } from 'vue'
import { etiquetaUnidad, permiteDecimales } from '~/models/inventario.model'
import type { UnidadMedida } from '~/models/inventario.model'
import { formatearCantidad, parseCantidad } from '~/utils/cantidades'

const props = withDefaults(defineProps<{
  modelValue: number | null
  unidad?: UnidadMedida | null
  placeholder?: string
  disabled?: boolean
  min?: number
}>(), {
  unidad: null,
  placeholder: '0',
  disabled: false,
  min: 0,
})

const emit = defineEmits<{
  'update:modelValue': [value: number | null]
}>()

const texto = ref(props.modelValue === null || props.modelValue === undefined ? '' : formatearCantidad(props.modelValue))
const valor = ref<number | null>(props.modelValue ?? null)
const enfocado = ref(false)
const error = ref('')

watch(() => props.modelValue, (nuevo) => {
  if (enfocado.value) return
  valor.value = nuevo ?? null
  texto.value = nuevo === null || nuevo === undefined ? '' : formatearCantidad(nuevo)
})

const unidadTexto = computed(() => {
  if (!props.unidad) return ''
  return etiquetaUnidad(props.unidad).toLowerCase()
})

const mostrarEquivalencia = computed(() =>
  valor.value !== null && texto.value.trim() !== '' && Boolean(props.unidad)
)

function onInput(event: Event) {
  const raw = (event.target as HTMLInputElement).value
  texto.value = raw

  if (!raw.trim()) {
    valor.value = null
    error.value = ''
    emit('update:modelValue', null)
    return
  }

  const parsed = parseCantidad(raw)
  if (parsed === null) {
    valor.value = null
    error.value = 'Cantidad inválida. Usa por ejemplo 1/20 o 0,05.'
    emit('update:modelValue', Number.NaN)
    return
  }

  if (props.min != null && parsed < props.min) {
    valor.value = parsed
    error.value = `La cantidad no puede ser menor a ${props.min}.`
    emit('update:modelValue', parsed)
    return
  }

  if (!permiteDecimales(props.unidad) && !Number.isInteger(parsed)) {
    valor.value = parsed
    error.value = 'Esta unidad solo admite números enteros.'
    emit('update:modelValue', parsed)
    return
  }

  valor.value = parsed
  error.value = ''
  emit('update:modelValue', parsed)
}
</script>
