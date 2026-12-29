<template>
  <div class="min-h-screen flex flex-col bg-bg-page">
    <TheHeader />
    <main class="flex-1">
      <slot />
    </main>
    <AppFooter />
    <Toast />
  </div>
</template>

<script setup lang="ts">
import TheHeader from '~/components/catalogo/TheHeader.vue'
import AppFooter from '~/components/layout/AppFooter.vue'
import Toast from '~/components/shared/Toast.vue'
</script>
