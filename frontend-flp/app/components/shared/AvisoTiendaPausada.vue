<template>
  <div v-if="!ventasActivas" class="w-full bg-red-100 border-b border-red-200 text-red-800 text-sm">
    <div class="max-w-6xl mx-auto px-4 py-3 flex items-start justify-center gap-2 text-center">
      <Icon icon="mdi:pause-circle-outline" class="text-lg shrink-0 mt-0.5" />
      <span>
        <strong>Ventas pausadas temporalmente.</strong>
        {{ mensajePausa || 'Estamos tomando un descanso; vuelve a intentarlo más tarde.' }}
      </span>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted } from 'vue'
import { useTiendaEstado } from '~/composables/useTiendaEstado'

const { ventasActivas, mensajePausa, cargarEstado } = useTiendaEstado()

onMounted(() => {
  cargarEstado(true)
})
</script>
