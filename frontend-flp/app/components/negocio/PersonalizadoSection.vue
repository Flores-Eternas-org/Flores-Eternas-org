<template>
  <div>
    <div class="flex items-center justify-between gap-3 mb-4">
      <h2 class="text-xl font-serif text-text-primary">Personalizado</h2>
      <div class="inline-flex rounded-lg border border-border-soft overflow-hidden">
        <button
          type="button"
          class="px-4 py-2 text-sm transition"
          :class="tab === 'flores' ? 'bg-btn-primary text-btn-primary-text font-medium' : 'bg-bg-input text-text-primary hover:bg-btn-primary/20'"
          @click="tab = 'flores'"
        >
          Flores
        </button>
        <button
          type="button"
          class="px-4 py-2 text-sm transition"
          :class="tab === 'colores' ? 'bg-btn-primary text-btn-primary-text font-medium' : 'bg-bg-input text-text-primary hover:bg-btn-primary/20'"
          @click="tab = 'colores'"
        >
          Colores
        </button>
      </div>
    </div>

    <FloresSection v-if="tab === 'flores'" />
    <ColoresSection v-else />
  </div>
</template>

<script setup lang="ts">
import { ref } from 'vue'
import FloresSection from './FloresSection.vue'
import ColoresSection from './ColoresSection.vue'

const tab = ref<'flores' | 'colores'>('flores')
</script>
