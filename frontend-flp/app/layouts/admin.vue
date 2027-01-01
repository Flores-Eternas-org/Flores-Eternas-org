<template>
  <div class="w-full h-screen overflow-hidden bg-cover bg-center bg-fixed relative" style="background-image: url('/assets/images/fondoadmin.webp'); background-color: #FFFCF6;">
    <div class="flex h-screen w-full">
      <aside class="admin-scroll w-56 shrink-0 h-screen overflow-y-auto bg-black/25 backdrop-blur-[1px] border-r border-white/20 px-4 py-6 flex flex-col gap-6">
        <NuxtLink to="/admin/pedidos" class="flex justify-center">
          <img src="/assets/images/flplogowhite.png" alt="Flores Eternas" class="h-20 w-auto" width="1536" height="1024" />
        </NuxtLink>

        <nav class="flex flex-col gap-2">
          <NuxtLink
            to="/admin/pedidos"
            class="text-white text-[15px] tracking-wide px-4 py-2.5 rounded-xl hover:bg-white/10 transition"
            active-class="font-bold bg-white/20"
          >
            Pedidos
          </NuxtLink>
          <NuxtLink
            to="/admin/inventario"
            class="text-white text-[15px] tracking-wide px-4 py-2.5 rounded-xl hover:bg-white/10 transition"
            active-class="font-bold bg-white/20"
          >
            Inventario
          </NuxtLink>
          <NuxtLink
            to="/admin/catalogo"
            class="text-white text-[15px] tracking-wide px-4 py-2.5 rounded-xl hover:bg-white/10 transition"
            active-class="font-bold bg-white/20"
          >
            Catálogo
          </NuxtLink>
          <NuxtLink
            to="/admin/negocio"
            class="text-white text-[15px] tracking-wide px-4 py-2.5 rounded-xl hover:bg-white/10 transition"
            active-class="font-bold bg-white/20"
          >
            Gestionar Negocio
          </NuxtLink>
        </nav>

        <nav class="flex flex-col gap-2 mt-auto pt-4 border-t border-white/20">
          <NuxtLink
            to="/admin/descuentos"
            class="flex items-center gap-2 text-white text-[15px] tracking-wide px-4 py-2.5 rounded-xl hover:bg-white/10 transition"
            active-class="font-bold bg-white/20"
          >
            <Icon icon="mdi:tag-outline" class="text-lg" />
            Descuentos
          </NuxtLink>
          <NuxtLink
            to="/admin/clientes"
            class="flex items-center gap-2 text-white text-[15px] tracking-wide px-4 py-2.5 rounded-xl hover:bg-white/10 transition"
            active-class="font-bold bg-white/20"
          >
            <Icon icon="mdi:account-group-outline" class="text-lg" />
            Clientes
          </NuxtLink>
          <NuxtLink
            to="/admin/caja"
            class="flex items-center gap-2 text-white text-[15px] tracking-wide px-4 py-2.5 rounded-xl hover:bg-white/10 transition"
            active-class="font-bold bg-white/20"
          >
            <Icon icon="mdi:cash-multiple" class="text-lg" />
            Caja
          </NuxtLink>
          <NuxtLink
            to="/admin/perfil"
            class="flex items-center gap-2 text-white text-[15px] tracking-wide px-4 py-2.5 rounded-xl hover:bg-white/10 transition"
            active-class="font-bold bg-white/20"
          >
            <Icon icon="mdi:account-circle-outline" class="text-lg" />
            Perfil
          </NuxtLink>
        </nav>
      </aside>

      <div class="flex-1 min-w-0 flex flex-col h-screen relative">
        <header class="shrink-0 z-10 px-6 pt-6 pb-4 bg-black/25 backdrop-blur-sm border-b border-white/10">
          <div class="text-center">
            <h1
              class="text-white font-serif text-2xl sm:text-3xl md:text-4xl font-light"
              style="text-shadow: 0 2px 8px rgba(0,0,0,0.4);"
            >
              Bienvenida de nuevo, {{ nombreAdministrador }}
            </h1>
          </div>
        </header>

        <main class="admin-scroll flex-1 overflow-y-auto overflow-x-hidden px-6 py-6">
          <div class="max-w-6xl mx-auto">
            <slot />
          </div>
        </main>
      </div>
    </div>
  </div>
  <Toast />
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useAuthStore } from '~/stores/auth.store'
import Toast from '~/components/shared/Toast.vue'

const auth = useAuthStore()
const nombreAdministrador = computed(() => auth.nombre?.trim() || 'Luisa')
</script>
