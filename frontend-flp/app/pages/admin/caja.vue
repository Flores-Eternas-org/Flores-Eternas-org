<template>
  <div class="min-h-full">
    <section class="bg-white rounded-xl p-5 shadow-sm border border-border-soft mb-5">
      <div class="flex flex-wrap items-center justify-between gap-4 mb-4">
        <div class="flex items-center gap-2">
          <Icon icon="mdi:cash-multiple" class="text-2xl text-text-primary" />
          <h2 class="text-xl font-serif text-text-primary">Caja</h2>
        </div>
        <div class="flex items-center gap-2">
          <button type="button" class="px-2 py-1 rounded-lg hover:bg-bg-card text-text-primary" aria-label="Anterior" @click="moverPeriodo(-1)">
            <Icon icon="mdi:chevron-left" class="text-xl" />
          </button>
          <select v-model.number="anio" class="rounded-lg border border-border-soft bg-bg-input px-2 py-1.5 text-sm" @change="cargar">
            <option v-for="a in anios" :key="a" :value="a">{{ a }}</option>
          </select>
          <span class="text-sm text-text-primary/70">
            {{ mes ? nombreMesSeleccionado : 'Últimos 30 días' }}
          </span>
          <button type="button" class="px-2 py-1 rounded-lg hover:bg-bg-card text-text-primary" aria-label="Siguiente" @click="moverPeriodo(1)">
            <Icon icon="mdi:chevron-right" class="text-xl" />
          </button>
        </div>
      </div>

      <!-- Filtro de meses (controla las tablas de ingresos y egresos) -->
      <div class="flex flex-wrap gap-2">
        <button
          type="button"
          class="px-3 py-1.5 rounded-full text-xs font-medium border transition"
          :class="mes === null ? 'bg-btn-primary text-btn-primary-text border-btn-primary' : 'border-border-soft text-text-primary/70 hover:bg-bg-card'"
          @click="seleccionarMes(null)"
        >
          Últimos 30 días
        </button>
        <button
          v-for="m in caja?.meses ?? []"
          :key="m.mes"
          type="button"
          class="px-3 py-1.5 rounded-full text-xs font-medium border transition flex items-center gap-1.5"
          :class="mes === m.mes ? 'bg-btn-primary text-btn-primary-text border-btn-primary' : 'border-border-soft text-text-primary/70 hover:bg-bg-card'"
          :title="`Ingresos $${formatoPrecio(m.ingresos)} · Egresos $${formatoPrecio(m.egresos)}`"
          @click="seleccionarMes(m.mes)"
        >
          {{ m.nombreMes.slice(0, 3) }}
          <span class="w-1.5 h-1.5 rounded-full" :class="(m.ingresos || m.egresos) ? 'bg-vino/60' : 'bg-border-soft'" />
        </button>
      </div>
    </section>

    <div class="grid grid-cols-1 lg:grid-cols-3 gap-5 mb-5">
      <!-- Mini historial de pedidos -->
      <section class="bg-white rounded-xl p-5 shadow-sm border border-border-soft lg:col-span-1">
        <h3 class="font-medium text-text-primary mb-3 flex items-center gap-2">
          <Icon icon="mdi:clipboard-list-outline" class="text-lg" />
          Pedidos recientes
        </h3>
        <div v-if="!caja?.pedidosRecientes?.length" class="text-sm text-text-primary/50 py-6 text-center">Sin pedidos aún.</div>
        <ul class="space-y-2 max-h-[340px] overflow-y-auto pr-1">
          <li
            v-for="p in caja?.pedidosRecientes ?? []"
            :key="p.id"
            class="border border-border-soft/70 rounded-lg px-3 py-2 text-xs"
          >
            <div class="flex justify-between gap-2">
              <span class="font-medium text-text-primary truncate">#{{ p.id }} · {{ p.cliente }}</span>
              <span class="text-text-primary/70 shrink-0">${{ formatoPrecio(p.total) }}</span>
            </div>
            <div class="flex justify-between gap-2 mt-1 text-text-primary/50">
              <span>{{ fechaCorta(p.fechaCreacion) }}</span>
              <span class="px-1.5 py-0.5 rounded-full bg-bg-card text-text-primary/70">{{ estadoLegible(p.estado) }}</span>
            </div>
          </li>
        </ul>
      </section>

      <!-- Gráfico -->
      <section class="bg-white rounded-xl p-5 shadow-sm border border-border-soft lg:col-span-2">
        <div class="flex flex-wrap items-center justify-between gap-3 mb-4">
          <div class="flex flex-wrap items-center gap-4 text-xs text-text-primary/70">
            <span class="flex items-center gap-1.5"><span class="w-3 h-3 rounded-sm inline-block" style="background:#F4B6C2" /> Ingresos</span>
            <span class="flex items-center gap-1.5"><span class="w-3 h-3 rounded-sm inline-block" style="background:#C0392B" /> Egresos</span>
          </div>
          <div class="flex flex-wrap items-center gap-4 text-sm">
            <span class="text-text-primary/70">Ingresos: <strong class="text-text-primary">${{ formatoPrecio(caja?.totalIngresos ?? 0) }}</strong></span>
            <span class="text-text-primary/70">Egresos: <strong class="text-text-primary">${{ formatoPrecio(caja?.totalEgresos ?? 0) }}</strong></span>
            <span class="text-text-primary/70">Ganancia: <strong :class="(caja?.ganancia ?? 0) >= 0 ? 'text-green-700' : 'text-red-700'">${{ formatoPrecio(caja?.ganancia ?? 0) }}</strong></span>
          </div>
        </div>

        <div v-if="cargando" class="py-12 text-center text-text-primary/50">Cargando caja...</div>
        <div v-else class="relative" @mouseleave="hoverIdx = null">
          <svg :viewBox="`0 0 ${ANCHO} ${ALTO}`" class="w-full min-w-[560px] h-72">
            <g v-for="t in marcasY" :key="t">
              <line :x1="MARGEN_IZQ" :x2="ANCHO - 10" :y1="yEscala(t)" :y2="yEscala(t)" stroke="#E8D5C8" stroke-width="1" stroke-dasharray="4 4" />
              <text :x="MARGEN_IZQ - 8" :y="yEscala(t) + 4" text-anchor="end" font-size="10" fill="#8C5A3C">{{ formatoCorto(t) }}</text>
            </g>

            <g v-for="(d, i) in caja?.dias ?? []" :key="d.fecha">
              <!-- Ingresos: rosa pastel (debajo) -->
              <rect
                :x="xCentro(i) - ANCHO_BARRA / 2"
                :y="yEscala(d.ingresos)"
                :width="ANCHO_BARRA"
                :height="Math.max(0, ALTO - MARGEN_INF - yEscala(d.ingresos))"
                fill="#F4B6C2"
                rx="2"
                :opacity="hoverIdx === null || hoverIdx === i ? 0.95 : 0.55"
              />
              <!-- Egresos: rojo superpuesto -->
              <rect
                :x="xCentro(i) - ANCHO_BARRA / 2"
                :y="yEscala(d.egresos)"
                :width="ANCHO_BARRA"
                :height="Math.max(0, ALTO - MARGEN_INF - yEscala(d.egresos))"
                fill="#C0392B"
                rx="2"
                :opacity="hoverIdx === null || hoverIdx === i ? 0.7 : 0.35"
              />
              <text
                v-if="mostrarEtiqueta(i)"
                :x="xCentro(i)"
                :y="ALTO - 8"
                text-anchor="middle"
                font-size="10"
                fill="#8C5A3C"
              >
                {{ etiquetaDia(d.fecha) }}
              </text>
              <!-- Zona de hover -->
              <rect
                :x="xCentro(i) - (ANCHO - MARGEN_IZQ - 20) / Math.max(1, (caja?.dias?.length ?? 1)) / 2"
                y="0"
                :width="(ANCHO - MARGEN_IZQ - 20) / Math.max(1, (caja?.dias?.length ?? 1))"
                :height="ALTO"
                fill="transparent"
                @mouseenter="hoverIdx = i"
              />
            </g>
          </svg>

          <div
            v-if="hoverDia"
            class="pointer-events-none absolute z-10 bg-white border border-border-soft rounded-xl shadow-lg px-3 py-2 text-xs"
            :style="tooltipStyle"
          >
            <p class="font-medium text-text-primary mb-1">{{ fechaLarga(hoverDia.fecha) }}</p>
            <p class="text-text-primary/80">Ingresos: <span class="font-medium" style="color:#D68797">${{ formatoPrecio(hoverDia.ingresos) }}</span></p>
            <p class="text-text-primary/80">Egresos: <span class="font-medium text-red-700">${{ formatoPrecio(hoverDia.egresos) }}</span></p>
            <p class="text-text-primary/60 mt-0.5">Ganancia: ${{ formatoPrecio(hoverDia.ganancia) }}</p>
          </div>
        </div>
      </section>
    </div>

    <div class="grid grid-cols-1 md:grid-cols-2 gap-5 mb-5">
      <!-- Detalle ingresos -->
      <section class="bg-white rounded-xl p-5 shadow-sm border border-border-soft">
        <h3 class="font-medium text-text-primary mb-3 flex items-center justify-between gap-2">
          <span class="flex items-center gap-2"><Icon icon="mdi:arrow-down-circle-outline" class="text-lg text-green-600" /> Detalle de ingresos</span>
          <span class="text-xs font-normal text-text-primary/50">{{ caja?.detalleIngresos?.length ?? 0 }} pago(s)</span>
        </h3>
        <div class="overflow-x-auto max-h-80 overflow-y-auto">
          <table class="w-full text-xs text-left">
            <thead class="text-text-primary/60 border-b border-border-soft sticky top-0 bg-white">
              <tr>
                <th class="py-2 pr-2">Fecha</th>
                <th class="py-2 pr-2">Pedido</th>
                <th class="py-2 pr-2">Cliente</th>
                <th class="py-2 text-right">Monto</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="(i, idx) in caja?.detalleIngresos ?? []" :key="idx" class="border-b border-border-soft/40">
                <td class="py-2 pr-2 text-text-primary/70 whitespace-nowrap">{{ fechaHoraCorta(i.fecha) }}</td>
                <td class="py-2 pr-2 text-text-primary">{{ i.pedidoId ? `#${i.pedidoId}` : '—' }}</td>
                <td class="py-2 pr-2 text-text-primary/80 truncate max-w-[140px]">{{ i.cliente }}</td>
                <td class="py-2 text-right font-medium text-green-700 whitespace-nowrap">${{ formatoPrecio(i.monto) }}</td>
              </tr>
              <tr v-if="!caja?.detalleIngresos?.length">
                <td colspan="4" class="py-6 text-center text-text-primary/50">Sin ingresos en este periodo.</td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>

      <!-- Detalle egresos -->
      <section class="bg-white rounded-xl p-5 shadow-sm border border-border-soft">
        <h3 class="font-medium text-text-primary mb-3 flex items-center justify-between gap-2">
          <span class="flex items-center gap-2"><Icon icon="mdi:arrow-up-circle-outline" class="text-lg text-red-600" /> Detalle de egresos</span>
          <span class="text-xs font-normal text-text-primary/50">{{ caja?.detalleEgresos?.length ?? 0 }} consumo(s)</span>
        </h3>
        <div class="overflow-x-auto max-h-80 overflow-y-auto">
          <table class="w-full text-xs text-left">
            <thead class="text-text-primary/60 border-b border-border-soft sticky top-0 bg-white">
              <tr>
                <th class="py-2 pr-2">Fecha</th>
                <th class="py-2 pr-2">Insumo</th>
                <th class="py-2 pr-2 text-right">Cant.</th>
                <th class="py-2 text-right">Total</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="(e, idx) in caja?.detalleEgresos ?? []" :key="idx" class="border-b border-border-soft/40">
                <td class="py-2 pr-2 text-text-primary/70 whitespace-nowrap">{{ fechaHoraCorta(e.fecha) }}</td>
                <td class="py-2 pr-2 text-text-primary/80">
                  <span class="truncate max-w-[140px] inline-block align-bottom">{{ e.insumo }}</span>
                  <span v-if="e.pedidoId" class="text-text-primary/40"> · #{{ e.pedidoId }}</span>
                </td>
                <td class="py-2 pr-2 text-right text-text-primary/70 whitespace-nowrap">{{ e.cantidad }}</td>
                <td class="py-2 text-right font-medium text-red-700 whitespace-nowrap">${{ formatoPrecio(e.total) }}</td>
              </tr>
              <tr v-if="!caja?.detalleEgresos?.length">
                <td colspan="4" class="py-6 text-center text-text-primary/50">Sin egresos en este periodo.</td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>
    </div>

    <!-- Resultados del día -->
    <section class="bg-white rounded-xl p-5 shadow-sm border border-border-soft">
      <div class="flex flex-wrap items-center justify-between gap-3 mb-4">
        <h3 class="font-medium text-text-primary flex items-center gap-2">
          <Icon icon="mdi:calendar-today" class="text-lg" />
          Resultados del día
        </h3>
        <input
          v-model="dia"
          type="date"
          class="rounded-lg border border-border-soft bg-bg-input px-3 py-1.5 text-sm"
          @change="cargar"
        />
      </div>
      <div class="grid grid-cols-2 sm:grid-cols-4 gap-3">
        <div class="rounded-xl bg-bg-card/50 p-4">
          <p class="text-xs text-text-primary/60">Ingresos</p>
          <p class="text-xl font-serif text-green-700 mt-1">${{ formatoPrecio(caja?.resultadoDia?.ingresos ?? 0) }}</p>
        </div>
        <div class="rounded-xl bg-bg-card/50 p-4">
          <p class="text-xs text-text-primary/60">Egresos</p>
          <p class="text-xl font-serif text-red-700 mt-1">${{ formatoPrecio(caja?.resultadoDia?.egresos ?? 0) }}</p>
        </div>
        <div class="rounded-xl bg-bg-card/50 p-4">
          <p class="text-xs text-text-primary/60">Ganancia</p>
          <p class="text-xl font-serif mt-1" :class="(caja?.resultadoDia?.ganancia ?? 0) >= 0 ? 'text-text-primary' : 'text-red-700'">
            ${{ formatoPrecio(caja?.resultadoDia?.ganancia ?? 0) }}
          </p>
        </div>
        <div class="rounded-xl bg-bg-card/50 p-4">
          <p class="text-xs text-text-primary/60">Pagos recibidos</p>
          <p class="text-xl font-serif text-text-primary mt-1">{{ caja?.resultadoDia?.pedidosPagados ?? 0 }}</p>
        </div>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onBeforeUnmount } from 'vue'
import { cajaService } from '~/services/admin-finanzas.service'
import { formatoPrecio } from '~/utils/formatters'
import type { CajaResumen } from '~/models/admin.model'

definePageMeta({ layout: 'admin' })

const ANCHO = 900
const ALTO = 260
const MARGEN_IZQ = 56
const MARGEN_INF = 28
const ANCHO_BARRA = 16

const NOMBRES_MESES = ['Enero', 'Febrero', 'Marzo', 'Abril', 'Mayo', 'Junio', 'Julio', 'Agosto', 'Septiembre', 'Octubre', 'Noviembre', 'Diciembre']

const caja = ref<CajaResumen | null>(null)
const cargando = ref(false)
const hoy = new Date()
const anioActual = hoy.getFullYear()
const anio = ref(anioActual)
const mes = ref<number | null>(null)
const dia = ref(fechaIsoLocal(hoy))
const hoverIdx = ref<number | null>(null)
const anios = Array.from({ length: 6 }, (_, i) => anioActual - 4 + i)

const nombreMesSeleccionado = computed(() =>
  mes.value ? NOMBRES_MESES[mes.value - 1] : 'Últimos 30 días'
)

const hoverDia = computed(() =>
  hoverIdx.value != null ? caja.value?.dias?.[hoverIdx.value] ?? null : null
)

const tooltipStyle = computed(() => {
  const dias = caja.value?.dias?.length ?? 1
  const idx = hoverIdx.value ?? 0
  const pct = (MARGEN_IZQ + (ANCHO - MARGEN_IZQ - 20) * ((idx + 0.5) / dias)) / ANCHO * 100
  const left = Math.min(78, Math.max(2, pct - 10))
  return { left: `${left}%`, top: '8px' }
})

const maxValor = computed(() => {
  const valores = (caja.value?.dias ?? []).flatMap(d => [d.ingresos, d.egresos, 0])
  const max = Math.max(...valores, 0)
  return max > 0 ? max : 1000
})

const marcasY = computed(() => {
  const max = maxValor.value
  return [0, max * 0.25, max * 0.5, max * 0.75, max].map(v => Math.round(v))
})

function yEscala(valor: number): number {
  const altoUtil = ALTO - MARGEN_INF - 16
  return 16 + altoUtil * (1 - valor / maxValor.value)
}

function xCentro(indice: number): number {
  const total = caja.value?.dias?.length ?? 1
  const anchoUtil = ANCHO - MARGEN_IZQ - 20
  return MARGEN_IZQ + (anchoUtil * (indice + 0.5)) / total
}

function mostrarEtiqueta(indice: number): boolean {
  const total = caja.value?.dias?.length ?? 0
  const paso = total > 20 ? 5 : total > 12 ? 3 : 1
  return indice % paso === 0
}

function etiquetaDia(fecha: string): string {
  const d = new Date(fecha + 'T00:00:00')
  return `${d.getDate()}/${d.getMonth() + 1}`
}

function fechaLarga(fecha: string): string {
  const d = new Date(fecha + 'T00:00:00')
  return d.toLocaleDateString('es-CO', { weekday: 'short', day: 'numeric', month: 'long', year: 'numeric' })
}

function fechaCorta(valor: string): string {
  const d = new Date(valor)
  if (Number.isNaN(d.getTime())) return valor
  return d.toLocaleDateString('es-CO', { day: 'numeric', month: 'short', hour: '2-digit', minute: '2-digit' })
}

function fechaHoraCorta(valor: string): string {
  const d = new Date(valor)
  if (Number.isNaN(d.getTime())) return valor
  return d.toLocaleDateString('es-CO', { day: '2-digit', month: 'short' }) + ' ' +
    d.toLocaleTimeString('es-CO', { hour: '2-digit', minute: '2-digit' })
}

function fechaIsoLocal(d: Date): string {
  const y = d.getFullYear()
  const m = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${y}-${m}-${day}`
}

function formatoCorto(valor: number): string {
  if (valor >= 1000000) return `$${(valor / 1000000).toFixed(1)}M`
  if (valor >= 1000) return `$${Math.round(valor / 1000)}k`
  return `$${Math.round(valor)}`
}

function estadoLegible(estado: string | null): string {
  const mapa: Record<string, string> = {
    EN_PROCESO: 'En proceso',
    EN_PREPARACION: 'Preparación',
    PENDIENTE_DE_ENTREGA: 'Por entregar',
    ENTREGADO: 'Entregado',
    CANCELADO: 'Cancelado',
  }
  return estado ? (mapa[estado] ?? estado) : '—'
}

function seleccionarMes(m: number | null) {
  mes.value = m
  hoverIdx.value = null
  cargar()
}

function moverPeriodo(delta: number) {
  const baseMes = mes.value ?? (anio.value === anioActual ? hoy.getMonth() + 1 : 1)
  let nuevoMes = baseMes + delta
  let nuevoAnio = anio.value
  while (nuevoMes < 1) { nuevoMes += 12; nuevoAnio-- }
  while (nuevoMes > 12) { nuevoMes -= 12; nuevoAnio++ }
  anio.value = nuevoAnio
  mes.value = nuevoMes
  hoverIdx.value = null
  cargar()
}

async function cargar() {
  cargando.value = true
  try {
    caja.value = await cajaService.obtener({ anio: anio.value, mes: mes.value, dia: dia.value })
  } catch {
    caja.value = null
  } finally {
    cargando.value = false
  }
}

function onKey(e: KeyboardEvent) {
  if (e.key === 'Escape') hoverIdx.value = null
}

onMounted(() => {
  cargar()
  window.addEventListener('keydown', onKey)
})

onBeforeUnmount(() => {
  window.removeEventListener('keydown', onKey)
})
</script>
