<template>
  <div class="min-h-screen bg-bg-page flex items-center justify-center">
    <div class="bg-white rounded-xl shadow-sm border border-border-soft p-10 max-w-md w-full text-center">
      <div v-if="cargando" class="py-8">
        <Icon icon="mdi:loading" class="text-4xl text-text-primary animate-spin mx-auto mb-4" />
        <p class="text-text-primary">Verificando pago...</p>
      </div>

      <template v-else-if="error">
        <Icon icon="mdi:alert-circle-outline" class="text-5xl text-red-500 mx-auto mb-4" />
        <h1 class="text-2xl font-serif text-text-primary font-medium mb-2">No pudimos verificar el pago</h1>
        <p class="text-text-primary/70 mb-6">{{ error }}</p>
        <div class="flex flex-col gap-2">
          <button
            v-if="pedidoId"
            class="bg-btn-primary text-btn-primary-text px-6 py-2 rounded-lg text-sm font-medium hover:opacity-90"
            @click="cargarEstado(true)"
          >
            Reintentar
          </button>
          <NuxtLink to="/" class="text-sm text-text-primary/60 hover:text-text-primary">
            Volver al inicio
          </NuxtLink>
        </div>
      </template>

      <template v-else>
        <div
          v-if="estado?.requiereRevision"
          class="mb-6 rounded-xl border border-amber-200 bg-amber-50 px-4 py-3 text-left text-sm text-amber-800"
        >
          <div class="flex items-start gap-2">
            <Icon icon="mdi:alert-outline" class="text-lg flex-shrink-0 mt-0.5" />
            <div>
              <p class="font-medium">Tu pedido requiere revisión</p>
              <p class="text-xs mt-1">{{ estado.notaRevision || 'Nuestro equipo revisará la disponibilidad de tu pedido y te contactará.' }}</p>
            </div>
          </div>
        </div>

        <template v-if="aprobado">
          <Icon icon="mdi:check-circle" class="text-5xl text-green-500 mx-auto mb-4" />
          <h1 class="text-2xl font-serif text-text-primary font-medium mb-2">
            {{ estado?.montoPendiente && estado.montoPendiente > 0 ? 'Abono recibido' : 'Pago exitoso' }}
          </h1>
          <p class="text-text-primary/70 mb-6">
            {{ estado?.montoPendiente && estado.montoPendiente > 0
              ? 'Recibimos tu pago parcial. El pedido sigue pendiente del saldo restante.'
              : 'Tu pago fue confirmado y tu pedido está en proceso.' }}
          </p>
          <NuxtLink to="/" class="inline-block bg-btn-primary text-btn-primary-text px-6 py-2 rounded-lg text-sm font-medium hover:opacity-90">
            Volver al inicio
          </NuxtLink>
        </template>

        <template v-else-if="rechazado">
          <Icon icon="mdi:close-circle" class="text-5xl text-red-500 mx-auto mb-4" />
          <h1 class="text-2xl font-serif text-text-primary font-medium mb-2">Pago rechazado</h1>
          <p class="text-text-primary/70 mb-6">El pago no fue aprobado. Puedes intentarlo nuevamente desde el carrito.</p>
          <button
            @click="volverAlInicio"
            class="bg-btn-primary text-btn-primary-text px-6 py-2 rounded-lg text-sm font-medium hover:opacity-90"
          >
            Volver al inicio
          </button>
        </template>

        <template v-else>
          <Icon icon="mdi:clock-outline" class="text-5xl text-amber-500 mx-auto mb-4" />
          <h1 class="text-2xl font-serif text-text-primary font-medium mb-2">Pago pendiente</h1>
          <p class="text-text-primary/70 mb-6">
            {{ consultando ? 'Seguimos esperando la confirmación del pago. Esta página se actualizará automáticamente.' : 'Aún no hemos recibido la confirmación del pago. Si ya pagaste, vuelve a consultar en unos minutos.' }}
          </p>
          <div class="flex flex-col gap-2">
            <button
              v-if="!consultando"
              class="bg-btn-primary text-btn-primary-text px-6 py-2 rounded-lg text-sm font-medium hover:opacity-90"
              @click="reintentarConsulta"
            >
              Volver a consultar
            </button>
            <NuxtLink to="/" class="text-sm text-text-primary/60 hover:text-text-primary">
              Volver al inicio
            </NuxtLink>
          </div>
        </template>

        <div v-if="estado" class="mt-8 border-t border-border-soft pt-4 text-sm text-left space-y-1.5">
          <div class="flex justify-between">
            <span class="text-text-primary/60">Pedido</span>
            <span class="font-mono text-text-primary">#{{ estado.pedidoId }}</span>
          </div>
          <div class="flex justify-between">
            <span class="text-text-primary/60">Total</span>
            <span class="font-medium text-text-primary">${{ formatoPrecio(estado.total) }} COP</span>
          </div>
          <div class="flex justify-between">
            <span class="text-text-primary/60">Pagado</span>
            <span class="font-medium text-text-primary">${{ formatoPrecio(estado.montoPagado) }} COP</span>
          </div>
          <div v-if="estado.montoPendiente > 0" class="flex justify-between">
            <span class="text-text-primary/60">Pendiente</span>
            <span class="font-medium text-text-primary">${{ formatoPrecio(estado.montoPendiente) }} COP</span>
          </div>
        </div>
      </template>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, onUnmounted, ref } from 'vue'
import { pedidoService } from '~/services/pedido.service'
import type { EstadoPago } from '~/models/pedido.model'

const route = useRoute()
const router = useRouter()

const MAX_INTENTOS = 12
const INTERVALO_MS = 3000

const cargando = ref(true)
const consultando = ref(false)
const error = ref('')
const estado = ref<EstadoPago | null>(null)
const pedidoId = ref('')
let timer: ReturnType<typeof setTimeout> | null = null
let intentos = 0

const aprobado = computed(() => {
  const tx = estado.value?.estadoTransaccion
  if (tx === 'APPROVED') return true
  if (tx === 'DECLINED' || tx === 'VOIDED' || tx === 'ERROR') return false
  return (estado.value?.montoPagado ?? 0) > 0 && (estado.value?.montoPendiente ?? 1) === 0
})

const rechazado = computed(() => {
  const tx = estado.value?.estadoTransaccion
  return tx === 'DECLINED' || tx === 'VOIDED' || tx === 'ERROR'
})

function resolverPedidoId() {
  const queryVal = route.query.pedidoId ?? route.query.ref
  const fromQuery = Array.isArray(queryVal) ? queryVal[0] : queryVal
  if (fromQuery) return String(fromQuery)
  if (typeof window !== 'undefined') {
    return sessionStorage.getItem('flp_pedido_pendiente') || ''
  }
  return ''
}

function limpiarTimer() {
  if (timer) {
    clearTimeout(timer)
    timer = null
  }
}

function programarConsulta() {
  limpiarTimer()
  timer = setTimeout(() => cargarEstado(false), INTERVALO_MS)
}

async function cargarEstado(inicial: boolean) {
  if (!pedidoId.value) {
    cargando.value = false
    error.value = 'No se pudo identificar el pedido. Vuelve a intentar el pago desde el carrito.'
    return
  }
  if (inicial) {
    cargando.value = true
    error.value = ''
    intentos = 0
    estado.value = null
  }
  consultando.value = true
  try {
    estado.value = await pedidoService.obtenerEstadoPago(pedidoId.value)
    error.value = ''
    if (aprobado.value || rechazado.value) {
      limpiarTimer()
      if (typeof window !== 'undefined') {
        sessionStorage.removeItem('flp_pedido_pendiente')
      }
    } else if (intentos < MAX_INTENTOS) {
      intentos++
      programarConsulta()
    }
  } catch (e: any) {
    if (inicial) {
      error.value = e?.status === 404
        ? 'No encontramos el pedido solicitado.'
        : 'No fue posible consultar el estado del pago. Intenta nuevamente.'
    } else if (intentos < MAX_INTENTOS) {
      intentos++
      programarConsulta()
    }
  } finally {
    consultando.value = false
    if (inicial) cargando.value = false
  }
}

function reintentarConsulta() {
  intentos = 0
  limpiarTimer()
  cargarEstado(false)
}

function volverAlInicio() {
  router.push('/')
}

function formatoPrecio(valor: number): string {
  return new Intl.NumberFormat('es-CO', { minimumFractionDigits: 0, maximumFractionDigits: 0 }).format(valor ?? 0)
}

onMounted(() => {
  pedidoId.value = resolverPedidoId()
  cargarEstado(true)
})

onUnmounted(() => {
  limpiarTimer()
})
</script>
