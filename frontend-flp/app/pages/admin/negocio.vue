<template>
  <div class="min-h-screen space-y-8">
    <section class="bg-white rounded-xl p-6 shadow-sm border border-border-soft">
      <EventosSection />
    </section>

    <section class="bg-white rounded-xl p-6 shadow-sm border border-border-soft">
      <PersonalizadoSection />
    </section>
  </div>
</template>

<script setup lang="ts">
import { onMounted } from 'vue'
import { useNegocioStore } from '~/stores/negocio.store'
import EventosSection from '~/components/negocio/EventosSection.vue'
import PersonalizadoSection from '~/components/negocio/PersonalizadoSection.vue'

definePageMeta({ layout: 'admin' })

const store = useNegocioStore()

onMounted(() => {
  store.cargarNegocio()
})
</script>
