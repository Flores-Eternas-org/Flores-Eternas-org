<template>
  <div class="min-h-full flex flex-col items-center justify-start py-4 px-2">
    <div class="w-full max-w-md space-y-5">
      <!-- Perfil -->
      <section class="bg-white rounded-2xl p-6 shadow-sm border border-border-soft">
        <div class="flex flex-col items-center text-center mb-5">
          <div class="w-16 h-16 rounded-full bg-bg-card flex items-center justify-center text-text-primary mb-2">
            <Icon icon="mdi:account-outline" class="text-4xl" />
          </div>
          <h2 class="text-xl font-serif text-text-primary">Mi perfil</h2>
          <p class="text-xs text-text-primary/50">Flores Eternas</p>
        </div>

        <div class="space-y-4">
          <div>
            <label class="block text-xs text-text-primary/60 mb-1">Nombre</label>
            <div v-if="!editandoNombre" class="flex items-center justify-between gap-2 border border-border-soft rounded-lg px-3 py-2">
              <span class="text-sm text-text-primary font-medium truncate">{{ nombre }}</span>
              <button type="button" class="text-text-primary/60 hover:text-text-primary p-1" title="Editar nombre" @click="iniciarEdicionNombre">
                <Icon icon="mdi:pencil-outline" class="text-lg" />
              </button>
            </div>
            <div v-else class="space-y-2">
              <input
                v-model="nombreEditado"
                type="text"
                maxlength="100"
                class="w-full rounded-lg border border-border-soft bg-bg-input px-3 py-2 text-sm"
                placeholder="Tu nombre"
                @keyup.enter="guardarNombre"
              />
              <p v-if="errorNombre" class="text-xs text-red-500">{{ errorNombre }}</p>
              <div class="flex gap-2">
                <button
                  type="button"
                  :disabled="guardandoNombre"
                  class="px-4 py-1.5 rounded-lg bg-btn-primary text-btn-primary-text text-sm disabled:opacity-50"
                  @click="guardarNombre"
                >
                  {{ guardandoNombre ? 'Guardando...' : 'Guardar' }}
                </button>
                <button type="button" class="px-4 py-1.5 rounded-lg bg-gray-100 text-text-primary/70 text-sm" @click="cancelarEdicionNombre">
                  Cancelar
                </button>
              </div>
            </div>
          </div>

          <div>
            <label class="block text-xs text-text-primary/60 mb-1">Correo electrónico</label>
            <p class="text-sm text-text-primary border border-border-soft/60 bg-bg-card/30 rounded-lg px-3 py-2 break-all">{{ email || '—' }}</p>
          </div>

          <div>
            <label class="block text-xs text-text-primary/60 mb-1">Rol</label>
            <p class="text-sm text-text-primary border border-border-soft/60 bg-bg-card/30 rounded-lg px-3 py-2">{{ rol || 'ADMIN' }}</p>
          </div>
        </div>
      </section>

      <!-- Botón de pánico -->
      <section class="bg-white rounded-2xl p-6 shadow-sm border border-border-soft">
        <div class="flex items-center justify-between gap-3 mb-2">
          <h3 class="font-serif text-lg text-text-primary flex items-center gap-2">
            <Icon icon="mdi:alert-octagon-outline" class="text-xl" />
            Control de ventas
          </h3>
          <span
            class="px-2.5 py-0.5 rounded-full text-xs font-medium"
            :class="ventasActivas ? 'bg-green-100 text-green-700' : 'bg-red-100 text-red-700'"
          >
            {{ ventasActivas ? 'Ventas activas' : 'Ventas pausadas' }}
          </span>
        </div>
        <p class="text-xs text-text-primary/60 mb-4">
          Pausar ventas deshabilita la compra en toda la tienda (catálogo, carrito y personalizados) y bloquea nuevos pedidos.
          Los pedidos ya existentes no se ven afectados.
        </p>

        <div v-if="ventasActivas" class="space-y-3">
          <div>
            <label class="block text-xs text-text-primary/60 mb-1">Mensaje para clientes (opcional)</label>
            <input
              v-model="mensajePausa"
              type="text"
              maxlength="300"
              placeholder="Ej: Volvemos en unas horas"
              class="w-full rounded-lg border border-border-soft bg-bg-input px-3 py-2 text-sm"
            />
          </div>
          <button
            type="button"
            class="w-full py-2.5 px-4 rounded-xl bg-red-600 hover:bg-red-700 text-white font-medium flex items-center justify-center gap-2 transition disabled:opacity-50"
            :disabled="cambiandoEstado"
            @click="confirmarPausa = true"
          >
            <Icon icon="mdi:pause-circle-outline" class="text-xl" />
            Pausar ventas
          </button>
        </div>
        <div v-else class="space-y-3">
          <p v-if="mensajePausaActual" class="text-xs text-text-primary/70 bg-bg-card/50 rounded-lg px-3 py-2">
            Mensaje actual: «{{ mensajePausaActual }}»
          </p>
          <button
            type="button"
            class="w-full py-2.5 px-4 rounded-xl bg-green-600 hover:bg-green-700 text-white font-medium flex items-center justify-center gap-2 transition disabled:opacity-50"
            :disabled="cambiandoEstado"
            @click="reanudarVentas"
          >
            <Icon icon="mdi:play-circle-outline" class="text-xl" />
            Reanudar ventas
          </button>
        </div>
      </section>

      <!-- Cerrar sesión -->
      <button
        type="button"
        class="w-full py-2.5 px-4 rounded-xl bg-[#FCEEE3] hover:bg-[#F0D3C1] text-[#8C5A3C] flex items-center justify-center gap-2 transition cursor-pointer active:scale-[0.99]"
        @click="modalConfirmacionAbierto = true"
      >
        <Icon icon="mdi:logout" class="text-xl" />
        <span class="text-base font-medium">Cerrar sesión</span>
      </button>
    </div>

    <Transition name="fade">
      <div
        v-if="confirmarPausa"
        class="fixed inset-0 bg-black/45 backdrop-blur-[2px] z-[60] flex items-center justify-center p-4"
        @click.self="confirmarPausa = false"
      >
        <div class="relative bg-white rounded-3xl p-6 sm:p-8 max-w-sm sm:max-w-md w-full shadow-2xl text-center border border-stone-100">
          <h2 class="font-serif text-3xl text-[#7B4425] font-normal mt-2">Pausar ventas</h2>
          <p class="text-stone-800 text-base mt-3 font-serif">
            ¿Seguro que deseas pausar las ventas? Ningún cliente podrá realizar pedidos nuevos hasta que las reanudes.
          </p>
          <div class="flex items-center justify-center gap-4 mt-6">
            <button
              type="button"
              class="px-8 py-2 rounded-2xl bg-red-600 hover:bg-red-700 text-white font-serif text-base lowercase transition cursor-pointer"
              @click="pausarVentas"
            >
              pausar
            </button>
            <button
              type="button"
              class="px-8 py-2 rounded-2xl bg-[#FCEEE3] hover:bg-[#F0D3C1] text-[#8C5A3C] font-serif text-base lowercase transition cursor-pointer"
              @click="confirmarPausa = false"
            >
              cancelar
            </button>
          </div>
        </div>
      </div>
    </Transition>

    <Transition name="fade">
      <div
        v-if="modalConfirmacionAbierto"
        class="fixed inset-0 bg-black/45 backdrop-blur-[2px] z-[60] flex items-center justify-center p-4"
        @click.self="modalConfirmacionAbierto = false"
      >
        <div class="relative bg-white rounded-3xl p-6 sm:p-8 max-w-sm sm:max-w-md w-full shadow-2xl text-center border border-stone-100">
          <button
            type="button"
            class="absolute top-4 right-4 w-7 h-7 rounded-full bg-[#FCEEE3] hover:bg-[#F0D3C1] text-[#8C5A3C] flex items-center justify-center transition cursor-pointer"
            @click="modalConfirmacionAbierto = false"
            aria-label="Cerrar ventana"
          >
            <Icon icon="mdi:close" class="text-base" />
          </button>
          <h2 class="font-serif text-3xl sm:text-4xl text-[#7B4425] font-normal mt-2">Cerrar sesión</h2>
          <p class="text-stone-800 text-base sm:text-lg mt-3 font-serif">¿Está seguro que desea cerrar sesión?</p>
          <div class="flex items-center justify-center gap-4 sm:gap-6 mt-6">
            <button
              type="button"
              class="px-8 py-2 rounded-2xl bg-[#F0D3C1] hover:bg-[#E8D5C8] text-[#6B3F24] font-serif text-base sm:text-lg lowercase transition cursor-pointer"
              @click="confirmarLogout"
            >
              confirmar
            </button>
            <button
              type="button"
              class="px-8 py-2 rounded-2xl bg-[#FCEEE3] hover:bg-[#F0D3C1] text-[#8C5A3C] font-serif text-base sm:text-lg lowercase transition cursor-pointer"
              @click="modalConfirmacionAbierto = false"
            >
              cancelar
            </button>
          </div>
        </div>
      </div>
    </Transition>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useAuthStore } from '~/stores/auth.store'
import { useToast } from '~/composables/useToast'
import { tiendaService } from '~/services/tienda.service'

definePageMeta({ layout: 'admin' })

const auth = useAuthStore()
const toast = useToast()

const nombre = computed(() => auth.nombre?.trim() || 'Luisa')
const email = computed(() => auth.email || '')
const rol = computed(() => auth.rol || 'ADMIN')

const editandoNombre = ref(false)
const nombreEditado = ref('')
const errorNombre = ref('')
const guardandoNombre = ref(false)

const ventasActivas = ref(true)
const mensajePausa = ref('')
const mensajePausaActual = ref<string | null>(null)
const cambiandoEstado = ref(false)
const confirmarPausa = ref(false)

const modalConfirmacionAbierto = ref(false)

const nombreRegex = /^[a-zA-ZáéíóúÁÉÍÓÚñÑ\s]+$/

onMounted(async () => {
  try {
    const [perfil, estado] = await Promise.all([
      tiendaService.perfil(),
      tiendaService.estadoAdmin(),
    ])
    if (perfil?.nombre) {
      auth.actualizarNombre(perfil.nombre)
    }
    ventasActivas.value = estado.ventasActivas
    mensajePausaActual.value = estado.mensajePausa
  } catch {
    // toast lo maneja api-client
  }
})

function iniciarEdicionNombre() {
  nombreEditado.value = nombre.value
  errorNombre.value = ''
  editandoNombre.value = true
}

function cancelarEdicionNombre() {
  editandoNombre.value = false
  errorNombre.value = ''
}

async function guardarNombre() {
  const limpio = nombreEditado.value.trim().replace(/\s+/g, ' ')
  if (!limpio) {
    errorNombre.value = 'El nombre es obligatorio'
    return
  }
  if (!nombreRegex.test(limpio)) {
    errorNombre.value = 'El nombre solo admite letras y espacios'
    return
  }
  if (limpio.length > 100) {
    errorNombre.value = 'El nombre es demasiado largo'
    return
  }
  guardandoNombre.value = true
  errorNombre.value = ''
  try {
    const perfil = await tiendaService.actualizarNombre(limpio)
    auth.actualizarNombre(perfil.nombre)
    editandoNombre.value = false
    toast.success('Nombre actualizado correctamente')
  } catch (e) {
    errorNombre.value = e instanceof Error ? e.message : 'No se pudo actualizar el nombre'
  } finally {
    guardandoNombre.value = false
  }
}

async function pausarVentas() {
  confirmarPausa.value = false
  cambiandoEstado.value = true
  try {
    const estado = await tiendaService.cambiarEstado({
      ventasActivas: false,
      mensajePausa: mensajePausa.value || null,
    })
    ventasActivas.value = estado.ventasActivas
    mensajePausaActual.value = estado.mensajePausa
    toast.success('Ventas pausadas correctamente')
  } catch {
    // toast del api-client
  } finally {
    cambiandoEstado.value = false
  }
}

async function reanudarVentas() {
  cambiandoEstado.value = true
  try {
    const estado = await tiendaService.cambiarEstado({ ventasActivas: true })
    ventasActivas.value = estado.ventasActivas
    mensajePausaActual.value = estado.mensajePausa
    mensajePausa.value = ''
    toast.success('Ventas reanudadas')
  } catch {
    // toast del api-client
  } finally {
    cambiandoEstado.value = false
  }
}

function confirmarLogout() {
  modalConfirmacionAbierto.value = false
  auth.logout()
  toast.success('Sesión cerrada correctamente')
  navigateTo('/admin/login')
}
</script>

<style scoped>
.fade-enter-active,
.fade-leave-active {
  transition: opacity 0.18s ease, transform 0.18s ease;
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
  transform: scale(0.97);
}
</style>
