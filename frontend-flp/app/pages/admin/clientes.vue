<template>
  <div class="min-h-full">
    <section class="bg-white rounded-xl p-6 shadow-sm border border-border-soft mb-6">
      <div class="flex flex-wrap items-center gap-2 mb-1">
        <Icon icon="mdi:account-group-outline" class="text-2xl text-text-primary" />
        <h2 class="text-xl font-serif text-text-primary">Clientes</h2>
      </div>
      <p class="text-sm text-text-primary/60 mb-5">
        Trazabilidad de compras: identifica a tus mejores clientes, frecuencia y ticket promedio.
      </p>

      <div class="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-3">
        <div>
          <label class="block text-xs text-text-primary/60 mb-1">Buscar</label>
          <input v-model="filtros.q" type="text" placeholder="Nombre, correo, cédula o teléfono"
            class="w-full rounded-lg border border-border-soft bg-bg-input px-3 py-2 text-sm" @keyup.enter="cargar" />
        </div>
        <div>
          <label class="block text-xs text-text-primary/60 mb-1">Desde</label>
          <input v-model="filtros.desde" type="date" class="w-full rounded-lg border border-border-soft bg-bg-input px-3 py-2 text-sm" />
        </div>
        <div>
          <label class="block text-xs text-text-primary/60 mb-1">Hasta</label>
          <input v-model="filtros.hasta" type="date" class="w-full rounded-lg border border-border-soft bg-bg-input px-3 py-2 text-sm" />
        </div>
        <div class="flex items-end">
          <button class="px-5 py-2 rounded-lg bg-btn-primary text-btn-primary-text text-sm" @click="cargar">Filtrar</button>
        </div>
      </div>
    </section>

    <div class="grid grid-cols-1 sm:grid-cols-3 gap-4 mb-6">
      <div class="bg-white rounded-xl p-5 shadow-sm border border-border-soft">
        <p class="text-xs text-text-primary/60">Clientes</p>
        <p class="text-2xl font-serif text-text-primary mt-1">{{ clientes.length }}</p>
      </div>
      <div class="bg-white rounded-xl p-5 shadow-sm border border-border-soft">
        <p class="text-xs text-text-primary/60">Total vendido</p>
        <p class="text-2xl font-serif text-text-primary mt-1">${{ formatoPrecio(totalVendido) }}</p>
      </div>
      <div class="bg-white rounded-xl p-5 shadow-sm border border-border-soft">
        <p class="text-xs text-text-primary/60">Cliente top</p>
        <p class="text-lg font-serif text-text-primary mt-1 truncate">{{ clientes[0]?.nombre || clientes[0]?.email || '—' }}</p>
      </div>
    </div>

    <section class="bg-white rounded-xl p-6 shadow-sm border border-border-soft">
      <div v-if="cargando" class="py-10 text-center text-text-primary/50">Cargando clientes...</div>
      <div v-else class="overflow-x-auto">
        <table class="w-full text-sm text-left">
          <thead class="text-text-primary/60 border-b border-border-soft">
            <tr>
              <th class="py-2 pr-3">#</th>
              <th class="py-2 pr-3">Cliente</th>
              <th class="py-2 pr-3">Contacto</th>
              <th class="py-2 pr-3 text-right">Pedidos</th>
              <th class="py-2 pr-3 text-right">Total gastado</th>
              <th class="py-2 pr-3 text-right">Ticket prom.</th>
              <th class="py-2 pr-3">Última compra</th>
              <th class="py-2 text-right"></th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="(c, i) in clientes" :key="c.email" class="border-b border-border-soft/50">
              <td class="py-2 pr-3 text-text-primary/50">{{ i + 1 }}</td>
              <td class="py-2 pr-3">
                <p class="font-medium text-text-primary">{{ c.nombre || 'Sin nombre' }}</p>
                <p class="text-xs text-text-primary/50">{{ c.email }}</p>
              </td>
              <td class="py-2 pr-3 text-xs text-text-primary/70">
                <p v-if="c.telefono">{{ c.telefono }}</p>
                <p v-if="c.cedula">CC {{ c.cedula }}</p>
              </td>
              <td class="py-2 pr-3 text-right">{{ c.pedidosPagados }} / {{ c.totalPedidos }}</td>
              <td class="py-2 pr-3 text-right font-medium">${{ formatoPrecio(c.totalGastado) }}</td>
              <td class="py-2 pr-3 text-right">${{ formatoPrecio(c.ticketPromedio) }}</td>
              <td class="py-2 pr-3 text-xs text-text-primary/70">{{ fechaCorta(c.ultimaCompra) }}</td>
              <td class="py-2 text-right">
                <button class="px-3 py-1.5 rounded-lg bg-bg-card text-text-primary text-xs hover:opacity-80" @click="verDetalle(c)">
                  Ver historial
                </button>
              </td>
            </tr>
            <tr v-if="!clientes.length">
              <td colspan="8" class="py-6 text-center text-text-primary/50">No hay clientes para mostrar.</td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <Teleport to="body">
      <div v-if="detalle" class="fixed inset-0 z-50 bg-black/40 flex justify-end" @click.self="detalle = null">
        <div class="w-full max-w-2xl bg-white h-full overflow-y-auto p-6 shadow-2xl">
          <div class="flex items-start justify-between gap-4 mb-4">
            <div>
              <h3 class="text-2xl font-serif text-text-primary">{{ detalle.cliente.nombre || 'Cliente' }}</h3>
              <p class="text-sm text-text-primary/60">{{ detalle.cliente.email }}</p>
            </div>
            <button class="text-text-primary/60 hover:text-text-primary p-1" @click="detalle = null">
              <Icon icon="mdi:close" class="text-2xl" />
            </button>
          </div>

          <div class="grid grid-cols-2 gap-3 text-sm mb-5">
            <div class="bg-bg-card/60 rounded-lg p-3">
              <p class="text-text-primary/60 text-xs">Total gastado</p>
              <p class="font-medium text-text-primary">${{ formatoPrecio(detalle.cliente.totalGastado) }}</p>
            </div>
            <div class="bg-bg-card/60 rounded-lg p-3">
              <p class="text-text-primary/60 text-xs">Pedidos pagados</p>
              <p class="font-medium text-text-primary">{{ detalle.cliente.pedidosPagados }} de {{ detalle.cliente.totalPedidos }}</p>
            </div>
            <div class="bg-bg-card/60 rounded-lg p-3">
              <p class="text-text-primary/60 text-xs">Teléfono</p>
              <p class="font-medium text-text-primary">{{ detalle.cliente.telefono || '—' }}</p>
            </div>
            <div class="bg-bg-card/60 rounded-lg p-3">
              <p class="text-text-primary/60 text-xs">Cédula</p>
              <p class="font-medium text-text-primary">{{ detalle.cliente.cedula || '—' }}</p>
            </div>
            <div class="bg-bg-card/60 rounded-lg p-3 col-span-2">
              <p class="text-text-primary/60 text-xs">Dirección registrada</p>
              <p class="font-medium text-text-primary">{{ detalle.cliente.direccion || '—' }}</p>
            </div>
          </div>

          <h4 class="font-medium text-text-primary mb-2">Historial de pedidos</h4>
          <div class="space-y-2">
            <div v-for="p in detalle.pedidos" :key="p.id" class="border border-border-soft rounded-lg p-3 text-sm">
              <div class="flex justify-between gap-3">
                <p class="font-medium text-text-primary">Pedido #{{ p.id }} · {{ p.tipoPedido || 'CATALOGO' }}</p>
                <span class="text-xs px-2 py-0.5 rounded-full bg-bg-card text-text-primary/80">{{ p.estado }}</span>
              </div>
              <p class="text-xs text-text-primary/60 mt-1">
                {{ fechaCorta(p.fechaCreacion) }} · Total: ${{ formatoPrecio(p.total) }} · Pagado: ${{ formatoPrecio(p.montoPagado) }}
              </p>
              <p v-if="p.direccionEntrega" class="text-xs text-text-primary/60">{{ p.direccionEntrega }}<span v-if="p.ciudad">, {{ p.ciudad }}</span></p>
              <ul class="mt-1 text-xs text-text-primary/70 list-disc pl-5">
                <li v-for="(item, idx) in p.items" :key="idx">
                  {{ item.cantidad }}x {{ item.nombreRamo }} — ${{ formatoPrecio(item.precioUnitario) }}
                </li>
              </ul>
            </div>
          </div>
        </div>
      </div>
    </Teleport>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed, onMounted } from 'vue'
import { clienteAdminService } from '~/services/admin-finanzas.service'
import { formatoPrecio } from '~/utils/formatters'
import type { ClienteResumen } from '~/models/admin.model'
import type { PedidoResponse } from '~/models/pedido.model'

definePageMeta({ layout: 'admin' })

const clientes = ref<ClienteResumen[]>([])
const cargando = ref(false)
const filtros = reactive({ q: '', desde: '', hasta: '' })
const detalle = ref<{ cliente: ClienteResumen; pedidos: PedidoResponse[] } | null>(null)

const totalVendido = computed(() => clientes.value.reduce((sum, c) => sum + (c.totalGastado || 0), 0))

async function cargar() {
  cargando.value = true
  try {
    clientes.value = await clienteAdminService.listar({
      q: filtros.q || undefined,
      desde: filtros.desde || undefined,
      hasta: filtros.hasta || undefined,
    })
  } catch {
    clientes.value = []
  } finally {
    cargando.value = false
  }
}

async function verDetalle(c: ClienteResumen) {
  try {
    detalle.value = await clienteAdminService.detalle(c.email)
  } catch {
    detalle.value = null
  }
}

function fechaCorta(valor?: string | null): string {
  if (!valor) return '—'
  const d = new Date(valor)
  if (Number.isNaN(d.getTime())) return valor
  return d.toLocaleDateString('es-CO', { year: 'numeric', month: 'short', day: 'numeric' })
}

onMounted(cargar)
</script>
