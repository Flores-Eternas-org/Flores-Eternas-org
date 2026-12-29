<template>
  <div class="text-center py-16 text-white font-serif">Redirigiendo...</div>
</template>

<script setup lang="ts">
definePageMeta({ layout: 'admin' })
await navigateTo('/admin/negocio', { replace: true })
</script>