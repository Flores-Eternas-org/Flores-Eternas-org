<template>
  <div class="min-h-screen bg-[#FFFAF5] flex flex-col relative">
    <TheHeader />
    <AvisoTiendaPausada />
    <main class="flex flex-col items-center w-full flex-1 px-4 sm:px-8 max-w-5xl pb-20 mx-auto">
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
import AvisoTiendaPausada from '~/components/shared/AvisoTiendaPausada.vue'
</script>
