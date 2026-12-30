<template>
  <section class="relative min-h-[560px] md:min-h-[680px] flex items-center overflow-hidden">
    <div
      v-for="(slide, index) in slides"
      :key="slide"
      class="absolute inset-0 transition-opacity duration-1000 ease-in-out"
      :class="index === activo ? 'opacity-100' : 'opacity-0'"
      aria-hidden="true"
    >
      <img
        :src="slide"
        alt=""
        class="w-full h-full object-cover object-[center_35%]"
        :loading="index === 0 ? 'eager' : 'lazy'"
      />
      <div class="absolute inset-0 bg-gradient-to-r from-black/70 via-black/40 to-black/10" />
    </div>

    <div class="relative z-10 w-full max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 pt-32 pb-12 md:pt-40 md:pb-16">
      <div class="max-w-2xl text-crema">
        <p class="uppercase tracking-[0.28em] text-xs md:text-sm opacity-90 mb-4">
          Flores Eternas LP · Palmira, Valle del Cauca
        </p>
        <h1 class="font-lora text-4xl sm:text-5xl lg:text-6xl leading-[1.05] text-crema">
          Flores eternas que duran para siempre
        </h1>
        <p class="font-radley italic text-2xl sm:text-3xl mt-3 text-[#FFD9A8]">
          hechas a mano para ti.
        </p>
        <p class="mt-5 text-sm sm:text-base text-crema/85 leading-relaxed max-w-xl">
          Elige un ramo listo para entrega inmediata o diseña tu ramo personalizado a tu medida.
          Flores que conservan su belleza para acompañar cada momento especial.
        </p>

        <div class="mt-8 flex flex-col sm:flex-row gap-3">
          <a
            href="#catalogo"
            class="inline-flex items-center justify-center gap-2 bg-crema text-vino font-medium px-7 py-3 rounded-full hover:bg-[#F3E7DC] transition-colors shadow-md"
          >
            <Icon icon="mdi:flower-tulip-outline" class="text-lg" />
            Ver ramos
          </a>
          <NuxtLink
            to="/flor/SeleccionFlor"
            class="inline-flex items-center justify-center gap-2 border-2 border-crema/80 text-crema font-medium px-7 py-3 rounded-full hover:bg-crema/10 transition-colors"
          >
            Diseñar mi ramo
          </NuxtLink>
        </div>
      </div>
    </div>

    <div class="absolute bottom-5 left-1/2 -translate-x-1/2 z-10 flex gap-2">
      <button
        v-for="(slide, index) in slides"
        :key="slide"
        type="button"
        :aria-label="`Ver imagen ${index + 1}`"
        class="h-2 rounded-full transition-all duration-300"
        :class="index === activo ? 'w-7 bg-crema' : 'w-2 bg-crema/50 hover:bg-crema/80'"
        @click="activo = index"
      />
    </div>
  </section>
</template>

<script setup lang="ts">
import { ref, onMounted, onBeforeUnmount } from 'vue'

const slides = ['/assets/images/hero1.jpg', '/assets/images/hero2.jpg', '/assets/images/hero3.jpg']
const activo = ref(0)
let timer: ReturnType<typeof setInterval> | null = null

onMounted(() => {
  timer = setInterval(() => {
    activo.value = (activo.value + 1) % slides.length
  }, 6000)
})

onBeforeUnmount(() => {
  if (timer) clearInterval(timer)
})
</script>
