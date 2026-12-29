<template>
  <header class="relative z-50 w-full h-24 md:h-32">
    <div
      class="relative h-24 md:h-32 w-full bg-cover bg-center"
      style="background-image: url('/assets/images/headernavbar.jpg');"
    >
      <div class="h-full w-full bg-black/25">
        <div class="relative h-full w-full px-4 sm:px-6 lg:px-10">
        <div class="h-full grid grid-cols-[1fr_auto_1fr] items-center gap-2">
          <nav class="hidden md:flex items-center justify-start gap-4 lg:gap-7">
            <NuxtLink
              to="/"
              class="text-sm lg:text-base tracking-wide text-white hover:text-white/80 transition-colors duration-200"
              :class="{ 'font-bold': route.path === '/' }"
            >
              Entrega inmediata
            </NuxtLink>
            <NuxtLink
              to="/flor/SeleccionFlor"
              class="text-sm lg:text-base tracking-wide text-white hover:text-white/80 transition-colors duration-200"
              :class="{ 'font-bold': esPersonalizado }"
            >
              Personalizado
            </NuxtLink>
            <NuxtLink
              to="/#conocenos"
              class="text-sm lg:text-base tracking-wide text-white hover:text-white/80 transition-colors duration-200"
              @click="irAConocenos"
            >
              Conócenos
            </NuxtLink>
          </nav>

          <button
            type="button"
            class="md:hidden justify-self-start text-white p-2 -ml-2"
            aria-label="Abrir menú"
            :aria-expanded="menuAbierto"
            @click="menuAbierto = !menuAbierto"
          >
            <Icon :icon="menuAbierto ? 'mdi:close' : 'mdi:menu'" class="text-2xl" />
          </button>

          <div class="flex items-center justify-center">
            <NuxtLink to="/" aria-label="Flores Eternas LP - Inicio">
              <img
                src="/assets/images/flplogowhite.png"
                alt="Flores Eternas LP"
                class="w-auto h-16 md:h-20 object-contain drop-shadow-[0_2px_6px_rgba(0,0,0,0.35)]"
              />
            </NuxtLink>
          </div>

          <nav class="flex items-center justify-end gap-1 sm:gap-3">
            <button
              type="button"
              class="text-white hover:text-white/80 transition-colors duration-200 p-1.5"
              aria-label="Buscar"
              @click="searchOpen = true"
            >
              <Icon icon="mdi:magnify" class="text-xl md:text-2xl" />
            </button>
            <NuxtLink
              to="/admin/login"
              class="text-white hover:text-white/80 transition-colors duration-200 p-1.5"
              aria-label="Acceso administrador"
            >
              <Icon icon="mdi:account-outline" class="text-xl md:text-2xl" />
            </NuxtLink>
            <button
              type="button"
              class="text-white hover:text-white/80 transition-colors duration-200 p-1.5 relative"
              aria-label="Carrito"
              @click="cartStore.abrirOverlay()"
            >
              <Icon icon="mdi:cart-outline" class="text-xl md:text-2xl" />
              <span
                v-if="cartStore.totalItems > 0"
                class="absolute -top-0.5 -right-0.5 w-4 h-4 rounded-full bg-vino text-crema text-[10px] flex items-center justify-center font-bold leading-none"
              >
                {{ cartStore.totalItems > 9 ? '9+' : cartStore.totalItems }}
              </span>
            </button>
          </nav>
        </div>

        <Transition name="menu-fade">
          <div
            v-if="menuAbierto"
            class="md:hidden absolute top-full left-0 right-0 bg-vino/95 backdrop-blur-md px-5 py-4 flex flex-col gap-1 shadow-lg"
          >
            <NuxtLink
              to="/"
              class="text-white text-base py-2.5 px-2 rounded-lg hover:bg-white/10 transition-colors"
              :class="{ 'font-bold': route.path === '/' }"
              @click="menuAbierto = false"
            >
              Entrega inmediata
            </NuxtLink>
            <NuxtLink
              to="/flor/SeleccionFlor"
              class="text-white text-base py-2.5 px-2 rounded-lg hover:bg-white/10 transition-colors"
              :class="{ 'font-bold': esPersonalizado }"
              @click="menuAbierto = false"
            >
              Personalizado
            </NuxtLink>
            <NuxtLink
              to="/#conocenos"
              class="text-white text-base py-2.5 px-2 rounded-lg hover:bg-white/10 transition-colors"
              @click="irAConocenos"
            >
              Conócenos
            </NuxtLink>
          </div>
        </Transition>
        </div>
      </div>
    </div>
  </header>
  <SearchModal v-model:abierto="searchOpen" />
</template>

<script setup lang="ts">
import { computed, ref } from 'vue'
import { useCartStore } from '../../stores/cart.store'
import SearchModal from './SearchModal.vue'

const cartStore = useCartStore()
const route = useRoute()
const esPersonalizado = computed(() => route.path.startsWith('/flor'))
const searchOpen = ref(false)
const menuAbierto = ref(false)

function irAConocenos(event: MouseEvent) {
  menuAbierto.value = false
  if (route.path === '/') {
    event.preventDefault()
    document.getElementById('conocenos')?.scrollIntoView({ behavior: 'smooth', block: 'start' })
  }
}
</script>

<style scoped>
.menu-fade-enter-active,
.menu-fade-leave-active {
  transition: opacity 0.2s ease, transform 0.2s ease;
}
.menu-fade-enter-from,
.menu-fade-leave-to {
  opacity: 0;
  transform: translateY(-8px);
}
</style>
