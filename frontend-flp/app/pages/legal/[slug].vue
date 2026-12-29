<template>
  <div class="max-w-3xl mx-auto px-4 sm:px-6 lg:px-8 pb-16">
    <template v-if="pagina">
      <p class="text-xs uppercase tracking-widest text-text-primary/50">Información legal</p>
      <h1 class="font-lora text-3xl md:text-4xl text-vino mt-2">{{ pagina.titulo }}</h1>
      <p class="text-sm text-text-primary/60 mt-2">Última actualización: {{ pagina.actualizado }}</p>
      <p class="mt-6 text-text-primary/80 leading-relaxed">{{ pagina.intro }}</p>

      <section v-for="(seccion, i) in pagina.secciones" :key="i" class="mt-8">
        <h2 class="font-lora text-xl text-vino mb-2">{{ seccion.titulo }}</h2>
        <p
          v-for="(parrafo, j) in seccion.parrafos ?? []"
          :key="j"
          class="text-sm md:text-base text-text-primary/80 leading-relaxed mb-3"
        >
          {{ parrafo }}
        </p>
        <ul
          v-if="seccion.lista?.length"
          class="list-disc pl-6 text-sm md:text-base text-text-primary/80 space-y-1 mb-3"
        >
          <li v-for="(item, k) in seccion.lista" :key="k">{{ item }}</li>
        </ul>
      </section>

      <NuxtLink to="/" class="inline-flex items-center gap-2 mt-10 text-sm font-medium text-vino hover:underline">
        <Icon icon="mdi:arrow-left" class="text-base" />
        Volver al inicio
      </NuxtLink>
    </template>
  </div>
</template>

<script setup lang="ts">
import { LEGAL_PAGES } from '~/content/legal'

definePageMeta({ layout: 'catalogo' })

const route = useRoute()
const slug = computed(() => String(route.params.slug))
const pagina = computed(() => LEGAL_PAGES.find(p => p.slug === slug.value) ?? null)

if (!pagina.value) {
  throw createError({ statusCode: 404, statusMessage: 'Página legal no encontrada' })
}

useHead(() => ({
  title: pagina.value ? `${pagina.value.titulo} | Flores Eternas LP` : 'Legal | Flores Eternas LP',
}))
</script>
