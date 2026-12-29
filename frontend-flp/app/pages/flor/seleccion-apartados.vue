<template>
  <div class="text-center py-16 text-[#7A4E2D] font-radley">Redirigiendo...</div>
</template>

<script setup lang="ts">
definePageMeta({ layout: 'flor' })
await navigateTo('/flor/SeleccionFlor', { replace: true })
</script>