<template>
  <footer class="bg-vino text-crema">
    <div class="max-w-7xl mx-auto px-6 md:px-10 pt-12 pb-6">
      <div class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-8 lg:gap-10">
        <div class="lg:col-span-2">
          <p class="font-lora text-2xl md:text-3xl leading-tight">Flores Eternas LP</p>
          <p class="text-sm opacity-85 mt-3 max-w-md leading-relaxed">
            Ramos de flores eternas hechos a mano en Palmira, Valle del Cauca. Entrega inmediata y ramos personalizados para cada ocasión.
          </p>
          <a
            href="https://www.instagram.com/floreseternaslp_palmira/"
            target="_blank"
            rel="noopener noreferrer"
            class="inline-flex items-center gap-2 mt-5 text-sm font-medium hover:underline"
          >
            <Icon icon="mdi:instagram" class="text-lg" />
            @floreseternaslp_palmira
          </a>
        </div>

        <div>
          <p class="font-lora text-lg mb-3">Explora</p>
          <ul class="space-y-2 text-sm opacity-85">
            <li><NuxtLink to="/" class="hover:underline">Inicio</NuxtLink></li>
            <li><NuxtLink to="/flor/SeleccionFlor" class="hover:underline">Ramos personalizados</NuxtLink></li>
            <li><NuxtLink to="/#conocenos" class="hover:underline">Conócenos</NuxtLink></li>
          </ul>
        </div>

        <div>
          <p class="font-lora text-lg mb-3">Información legal</p>
          <ul class="space-y-2 text-sm opacity-85">
            <li v-for="link in enlacesLegales" :key="link.to">
              <NuxtLink :to="link.to" class="hover:underline">{{ link.label }}</NuxtLink>
            </li>
          </ul>
        </div>
      </div>

      <div class="mt-10 pt-4 border-t border-crema/20 flex flex-col md:flex-row items-center justify-between gap-3 text-xs opacity-80">
        <p>&copy; {{ year }} Flores Eternas LP &mdash; Palmira, Valle del Cauca</p>
        <p>Hecho con cariño para flores que duran para siempre.</p>
      </div>
    </div>
  </footer>
</template>

<script setup lang="ts">
const year = new Date().getFullYear()

const enlacesLegales = [
  { label: 'Términos y Condiciones', to: '/legal/terminos-y-condiciones' },
  { label: 'Política de Privacidad', to: '/legal/politica-de-privacidad' },
  { label: 'Política de Reembolsos', to: '/legal/politica-de-reembolsos' },
  { label: 'Política de Cookies', to: '/legal/politica-de-cookies' },
  { label: 'PQRS / Servicio al Cliente', to: '/legal/pqrs' },
]
</script>
