<template>
  <div
    class="product-card min-w-[260px] max-w-[260px] bg-white rounded-2xl p-4 flex flex-col gap-3 shadow-sm hover:shadow-md transition-all duration-300 cursor-pointer hover:-translate-y-0.5 group"
  >
    <div class="relative">
      <span
        v-if="badge"
        class="absolute top-0 left-0 z-10 px-3 py-1 rounded-full text-xs font-medium"
        :class="badge === 'nuevo' ? 'bg-green-100 text-green-700' : 'bg-amber-100 text-amber-700'"
      >
        {{ badgeLabel }}
      </span>
    </div>

    <div
      class="w-full aspect-[4/3] rounded-xl bg-bg-card flex items-center justify-center overflow-hidden relative"
    >
      <img
        v-if="producto.foto && !imgError"
        :src="producto.foto"
        :alt="producto.nombre"
        class="w-full h-full object-cover group-hover:scale-105 transition-transform duration-500"
        @error="imgError = true"
      />
      <Icon v-else icon="mdi:flower-tulip-outline" class="text-5xl text-text-primary/30" />
      <div class="absolute inset-0 bg-black/0 group-hover:bg-black/5 transition-colors duration-300 rounded-xl" />
      <span
        v-if="!disponible"
        class="absolute top-2 right-2 z-10 px-2.5 py-1 rounded-full text-xs font-medium bg-red-100 text-red-700"
      >
        Agotado
      </span>
    </div>

    <div class="flex flex-col gap-1.5 flex-1 min-h-[90px]">
      <h3 class="font-serif text-base text-text-primary font-medium truncate group-hover:text-btn-primary transition-colors">
        {{ producto.nombre }}
      </h3>
      <p v-if="producto.descripcionCorta" class="text-xs text-text-primary/60 line-clamp-2 leading-relaxed flex-1">
        {{ producto.descripcionCorta }}
      </p>
      <p v-else class="text-xs text-text-primary/60 flex-1">&nbsp;</p>
      <div class="flex items-baseline gap-2 flex-wrap">
        <p class="text-sm font-medium" :class="descuentoPct > 0 ? 'text-green-700' : 'text-text-primary/70'">
          {{ formatoPrecio(precioFinal) }} COP
        </p>
        <p v-if="descuentoPct > 0" class="text-xs text-text-primary/40 line-through">
          {{ formatoPrecio(producto.precio) }}
        </p>
        <span v-if="descuentoPct > 0" class="text-[10px] font-medium px-1.5 py-0.5 rounded-full bg-green-100 text-green-700">
          -{{ descuentoPct }}%
        </span>
      </div>
    </div>

    <button
      class="w-full flex items-center justify-center gap-2 bg-btn-primary text-btn-primary-text px-4 py-2.5 rounded-full text-sm font-medium hover:opacity-90 transition-opacity duration-200 disabled:opacity-40 disabled:cursor-not-allowed"
      :disabled="!disponible || !ventasActivas"
      @click.stop="agregarAlCarrito"
    >
      <Icon :icon="!ventasActivas ? 'mdi:pause-circle-outline' : disponible ? 'mdi:cart-outline' : 'mdi:package-variant-closed'" class="text-lg" />
      {{ !ventasActivas ? 'Ventas pausadas' : disponible ? 'añadir al carrito' : 'Agotado' }}
    </button>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import type { RamoResumen } from '../../models/catalogo.model'
import { formatoPrecio } from '~/utils/formatters'
import { useCartStore } from '~/stores/cart.store'
import { useTiendaEstado } from '~/composables/useTiendaEstado'

const props = defineProps<{
  producto: RamoResumen
  badge?: string
}>()

const emit = defineEmits<{
  'add-to-cart': [producto: RamoResumen]
}>()

const imgError = ref(false)
const cart = useCartStore()
const { ventasActivas } = useTiendaEstado()
const disponible = computed(() => props.producto.disponibleEfectivo ?? props.producto.disponible)

const descuentoPct = computed(() => Number(cart.promociones?.descuento?.porcentaje ?? 0))
const precioFinal = computed(() => descuentoPct.value > 0
  ? Math.round(props.producto.precio * (1 - descuentoPct.value / 100))
  : props.producto.precio)

onMounted(() => {
  if (!cart.promocionesCargadas) cart.cargarPromociones()
})

function agregarAlCarrito() {
  if (!disponible.value || !ventasActivas.value) return
  emit('add-to-cart', props.producto)
}

const badgeLabel = computed(() => {
  if (props.badge === 'nuevo') return 'nuevo'
  if (props.badge === 'entrega-inmediata') return 'Entrega inmediata'
  return ''
})
</script>
