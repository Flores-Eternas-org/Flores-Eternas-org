<template>
  <div class="min-h-full">
    <section class="bg-white rounded-xl p-6 shadow-sm border border-border-soft mb-6">
      <div class="flex items-center gap-2 mb-1">
        <Icon icon="mdi:tag-outline" class="text-2xl text-text-primary" />
        <h2 class="text-xl font-serif text-text-primary">Descuento general de la tienda</h2>
      </div>
      <p class="text-sm text-text-primary/60 mb-6">
        Aplica un porcentaje de descuento sobre el precio final de los productos (catálogo y personalizados),
        sin incluir el domicilio. El rango máximo es de un mes (31 días) y solo puede haber un descuento activo a la vez.
      </p>

      <div class="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4 mb-4">
        <div>
          <label class="block text-sm text-text-primary font-medium mb-1">Porcentaje (%)</label>
          <input v-model.number="form.porcentaje" type="number" min="1" max="100" step="1"
            class="w-full rounded-lg border border-border-soft bg-bg-input px-3 py-2" placeholder="Ej: 15" />
        </div>
        <div>
          <label class="block text-sm text-text-primary font-medium mb-1">Fecha inicio</label>
          <input v-model="form.fechaInicio" type="date" class="w-full rounded-lg border border-border-soft bg-bg-input px-3 py-2" />
        </div>
        <div>
          <label class="block text-sm text-text-primary font-medium mb-1">Fecha fin</label>
          <input v-model="form.fechaFin" type="date" :min="form.fechaInicio || undefined" class="w-full rounded-lg border border-border-soft bg-bg-input px-3 py-2" />
        </div>
        <div>
          <label class="block text-sm text-text-primary font-medium mb-1">Descripción (opcional)</label>
          <input v-model="form.descripcion" type="text" class="w-full rounded-lg border border-border-soft bg-bg-input px-3 py-2" placeholder="Ej: Promo aniversario" />
        </div>
      </div>

      <div class="flex items-center gap-3">
        <button
          :disabled="guardando"
          class="px-6 py-2 rounded-lg bg-btn-primary text-btn-primary-text disabled:opacity-50"
          @click="guardarDescuento"
        >
          {{ guardando ? 'Guardando...' : (editandoDescuentoId ? 'Actualizar descuento' : 'Activar descuento') }}
        </button>
        <button v-if="editandoDescuentoId" class="px-4 py-2 rounded-lg bg-gray-200 text-text-primary" @click="resetDescuento">
          Cancelar
        </button>
      </div>

      <div class="mt-6 overflow-x-auto">
        <table class="w-full text-sm text-left">
          <thead class="text-text-primary/60 border-b border-border-soft">
            <tr>
              <th class="py-2 pr-3">Descuento</th>
              <th class="py-2 pr-3">Rango</th>
              <th class="py-2 pr-3">Estado</th>
              <th class="py-2 text-right">Acciones</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="d in descuentos" :key="d.id!" class="border-b border-border-soft/50">
              <td class="py-2 pr-3 font-medium text-text-primary">{{ d.porcentaje }}%<span v-if="d.descripcion" class="text-text-primary/50 font-normal"> — {{ d.descripcion }}</span></td>
              <td class="py-2 pr-3 text-text-primary/70">{{ d.fechaInicio }} → {{ d.fechaFin }}</td>
              <td class="py-2 pr-3">
                <span class="px-2 py-0.5 rounded-full text-xs" :class="estadoClase(d)">
                  {{ estadoTexto(d) }}
                </span>
              </td>
              <td class="py-2 text-right whitespace-nowrap">
                <button class="px-2 py-1 text-text-primary hover:opacity-70" title="Editar" @click="editarDescuento(d)">
                  <Icon icon="mdi:pencil-outline" class="text-lg" />
                </button>
                <button class="px-2 py-1 text-text-primary hover:opacity-70" :title="d.activo ? 'Desactivar' : 'Activar'" @click="toggleDescuento(d)">
                  <Icon :icon="d.activo ? 'mdi:toggle-switch' : 'mdi:toggle-switch-off-outline'" class="text-lg" />
                </button>
                <button class="px-2 py-1 text-[#A52A2A] hover:opacity-70" title="Eliminar" @click="eliminarDescuento(d)">
                  <Icon icon="mdi:delete-outline" class="text-lg" />
                </button>
              </td>
            </tr>
            <tr v-if="!descuentos.length">
              <td colspan="4" class="py-4 text-center text-text-primary/50">No hay descuentos configurados.</td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <section class="bg-white rounded-xl p-6 shadow-sm border border-border-soft mb-6">
      <div class="flex items-center gap-2 mb-1">
        <Icon icon="mdi:truck-fast-outline" class="text-2xl text-text-primary" />
        <h2 class="text-xl font-serif text-text-primary">Domicilios gratis</h2>
      </div>
      <p class="text-sm text-text-primary/60 mb-6">
        Durante el rango de fechas elegido, los domicilios en Palmira no tendrán costo. Rango máximo: 31 días.
      </p>

      <div class="grid grid-cols-1 md:grid-cols-3 gap-4 mb-4">
        <div>
          <label class="block text-sm text-text-primary font-medium mb-1">Fecha inicio</label>
          <input v-model="formDom.fechaInicio" type="date" class="w-full rounded-lg border border-border-soft bg-bg-input px-3 py-2" />
        </div>
        <div>
          <label class="block text-sm text-text-primary font-medium mb-1">Fecha fin</label>
          <input v-model="formDom.fechaFin" type="date" :min="formDom.fechaInicio || undefined" class="w-full rounded-lg border border-border-soft bg-bg-input px-3 py-2" />
        </div>
        <div>
          <label class="block text-sm text-text-primary font-medium mb-1">Descripción (opcional)</label>
          <input v-model="formDom.descripcion" type="text" class="w-full rounded-lg border border-border-soft bg-bg-input px-3 py-2" />
        </div>
      </div>

      <div class="flex items-center gap-3">
        <button :disabled="guardandoDom" class="px-6 py-2 rounded-lg bg-btn-primary text-btn-primary-text disabled:opacity-50" @click="guardarDomicilioGratis">
          {{ guardandoDom ? 'Guardando...' : (editandoDomId ? 'Actualizar' : 'Activar domicilios gratis') }}
        </button>
        <button v-if="editandoDomId" class="px-4 py-2 rounded-lg bg-gray-200 text-text-primary" @click="resetDom">Cancelar</button>
      </div>

      <div class="mt-6 overflow-x-auto">
        <table class="w-full text-sm text-left">
          <thead class="text-text-primary/60 border-b border-border-soft">
            <tr>
              <th class="py-2 pr-3">Rango</th>
              <th class="py-2 pr-3">Descripción</th>
              <th class="py-2 pr-3">Estado</th>
              <th class="py-2 text-right">Acciones</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="d in domicilios" :key="d.id!" class="border-b border-border-soft/50">
              <td class="py-2 pr-3 text-text-primary/70">{{ d.fechaInicio }} → {{ d.fechaFin }}</td>
              <td class="py-2 pr-3 text-text-primary/60">{{ d.descripcion || '—' }}</td>
              <td class="py-2 pr-3">
                <span class="px-2 py-0.5 rounded-full text-xs" :class="estadoClase(d)">{{ estadoTexto(d) }}</span>
              </td>
              <td class="py-2 text-right whitespace-nowrap">
                <button class="px-2 py-1 text-text-primary hover:opacity-70" title="Editar" @click="editarDom(d)">
                  <Icon icon="mdi:pencil-outline" class="text-lg" />
                </button>
                <button class="px-2 py-1 text-text-primary hover:opacity-70" @click="toggleDom(d)">
                  <Icon :icon="d.activo ? 'mdi:toggle-switch' : 'mdi:toggle-switch-off-outline'" class="text-lg" />
                </button>
                <button class="px-2 py-1 text-[#A52A2A] hover:opacity-70" title="Eliminar" @click="eliminarDom(d)">
                  <Icon icon="mdi:delete-outline" class="text-lg" />
                </button>
              </td>
            </tr>
            <tr v-if="!domicilios.length">
              <td colspan="4" class="py-4 text-center text-text-primary/50">No hay domicilios gratis configurados.</td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <section class="bg-white rounded-xl p-6 shadow-sm border border-border-soft">
      <div class="flex items-center gap-2 mb-1">
        <Icon icon="mdi:map-marker-radius-outline" class="text-2xl text-text-primary" />
        <h2 class="text-xl font-serif text-text-primary">Barrios y tarifas de domicilio (Palmira)</h2>
      </div>
      <p class="text-sm text-text-primary/60 mb-6">
        Define el precio de domicilio por barrio: $5.000 o $6.000 según la cercanía al local.
      </p>

      <div class="grid grid-cols-1 md:grid-cols-4 gap-4 mb-4">
        <div>
          <label class="block text-sm text-text-primary font-medium mb-1">Barrio</label>
          <input v-model="formZona.barrio" type="text" class="w-full rounded-lg border border-border-soft bg-bg-input px-3 py-2" />
        </div>
        <div>
          <label class="block text-sm text-text-primary font-medium mb-1">Precio domicilio (COP)</label>
          <input v-model.number="formZona.precioDomicilio" type="number" min="0" step="500" class="w-full rounded-lg border border-border-soft bg-bg-input px-3 py-2" />
        </div>
        <div class="flex items-end gap-2">
          <label class="flex items-center gap-2 text-sm text-text-primary pb-2">
            <input v-model="formZona.activo" type="checkbox" class="accent-btn-primary" />
            Activo
          </label>
        </div>
        <div class="flex items-end gap-2">
          <button class="px-5 py-2 rounded-lg bg-btn-primary text-btn-primary-text" @click="guardarZona">
            {{ editandoZonaId ? 'Actualizar' : 'Agregar barrio' }}
          </button>
          <button v-if="editandoZonaId" class="px-4 py-2 rounded-lg bg-gray-200 text-text-primary" @click="resetZona">Cancelar</button>
        </div>
      </div>

      <div class="overflow-x-auto max-h-96 overflow-y-auto">
        <table class="w-full text-sm text-left">
          <thead class="text-text-primary/60 border-b border-border-soft">
            <tr>
              <th class="py-2 pr-3">Barrio</th>
              <th class="py-2 pr-3">Precio</th>
              <th class="py-2 pr-3">Estado</th>
              <th class="py-2 text-right">Acciones</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="z in zonas" :key="z.id!" class="border-b border-border-soft/50">
              <td class="py-2 pr-3 font-medium text-text-primary">{{ z.barrio }}</td>
              <td class="py-2 pr-3">${{ formatoPrecio(z.precioDomicilio) }}</td>
              <td class="py-2 pr-3">
                <span class="px-2 py-0.5 rounded-full text-xs" :class="z.activo ? 'bg-green-100 text-green-700' : 'bg-gray-100 text-gray-600'">
                  {{ z.activo ? 'Activo' : 'Inactivo' }}
                </span>
              </td>
              <td class="py-2 text-right whitespace-nowrap">
                <button class="px-2 py-1 text-text-primary hover:opacity-70" title="Editar" @click="editarZona(z)">
                  <Icon icon="mdi:pencil-outline" class="text-lg" />
                </button>
                <button class="px-2 py-1 text-[#A52A2A] hover:opacity-70" title="Eliminar" @click="eliminarZona(z)">
                  <Icon icon="mdi:delete-outline" class="text-lg" />
                </button>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, onMounted } from 'vue'
import { promocionService } from '~/services/promocion.service'
import { useToast } from '~/composables/useToast'
import { formatoPrecio } from '~/utils/formatters'
import type { Descuento, DomicilioGratis, ZonaEnvio } from '~/models/admin.model'

definePageMeta({ layout: 'admin' })

const toast = useToast()
const MAX_DIAS = 31

const descuentos = ref<Descuento[]>([])
const domicilios = ref<DomicilioGratis[]>([])
const zonas = ref<ZonaEnvio[]>([])
const guardando = ref(false)
const guardandoDom = ref(false)
const editandoDescuentoId = ref<number | null>(null)
const editandoDomId = ref<number | null>(null)
const editandoZonaId = ref<number | null>(null)

const form = reactive<Descuento>({ id: null, porcentaje: 10, fechaInicio: '', fechaFin: '', activo: true, descripcion: '' })
const formDom = reactive<DomicilioGratis>({ id: null, fechaInicio: '', fechaFin: '', activo: true, descripcion: '' })
const formZona = reactive<ZonaEnvio>({ id: null, barrio: '', ciudad: 'Palmira', precioDomicilio: 5000, activo: true })

function diasRango(inicio: string, fin: string): number | null {
  if (!inicio || !fin) return null
  const a = new Date(inicio + 'T00:00:00')
  const b = new Date(fin + 'T00:00:00')
  return Math.round((b.getTime() - a.getTime()) / 86400000) + 1
}

function validarRango(inicio: string, fin: string): boolean {
  if (!inicio || !fin) {
    toast.error('Debes elegir fecha de inicio y fin')
    return false
  }
  const dias = diasRango(inicio, fin)!
  if (dias < 1) {
    toast.error('La fecha fin no puede ser anterior a la fecha inicio')
    return false
  }
  if (dias > MAX_DIAS) {
    toast.error('El rango máximo permitido es de un mes (31 días)')
    return false
  }
  return true
}

async function cargarTodo() {
  try {
    const [d, dg, z] = await Promise.all([
      promocionService.listarDescuentos(),
      promocionService.listarDomiciliosGratis(),
      promocionService.listarZonas(),
    ])
    descuentos.value = d
    domicilios.value = dg
    zonas.value = z
  } catch {
    // toast ya mostrado por api-client
  }
}

onMounted(cargarTodo)

function estadoTexto(item: { activo: boolean; fechaInicio: string; fechaFin: string }): string {
  if (!item.activo) return 'Inactivo'
  const hoy = new Date().toISOString().split('T')[0]!
  if (hoy < item.fechaInicio) return 'Programado'
  if (hoy > item.fechaFin) return 'Vencido'
  return 'Vigente'
}

function estadoClase(item: { activo: boolean; fechaInicio: string; fechaFin: string }): string {
  const estado = estadoTexto(item)
  if (estado === 'Vigente') return 'bg-green-100 text-green-700'
  if (estado === 'Programado') return 'bg-amber-100 text-amber-700'
  return 'bg-gray-100 text-gray-600'
}

function resetDescuento() {
  editandoDescuentoId.value = null
  Object.assign(form, { id: null, porcentaje: 10, fechaInicio: '', fechaFin: '', activo: true, descripcion: '' })
}

async function guardarDescuento() {
  if (!form.porcentaje || form.porcentaje <= 0 || form.porcentaje > 100) {
    toast.error('El porcentaje debe estar entre 1 y 100')
    return
  }
  if (!validarRango(form.fechaInicio, form.fechaFin)) return
  guardando.value = true
  try {
    if (editandoDescuentoId.value) {
      await promocionService.actualizarDescuento(editandoDescuentoId.value, { ...form })
      toast.success('Descuento actualizado')
    } else {
      await promocionService.crearDescuento({ ...form })
      toast.success('Descuento creado')
    }
    resetDescuento()
    descuentos.value = await promocionService.listarDescuentos()
  } catch {
    // toast del api-client
  } finally {
    guardando.value = false
  }
}

function editarDescuento(d: Descuento) {
  editandoDescuentoId.value = d.id
  Object.assign(form, { ...d })
}

async function toggleDescuento(d: Descuento) {
  if (d.id == null) return
  try {
    await promocionService.actualizarDescuento(d.id, { ...d, activo: !d.activo })
    descuentos.value = await promocionService.listarDescuentos()
  } catch {
    // toast
  }
}

async function eliminarDescuento(d: Descuento) {
  if (d.id == null) return
  try {
    await promocionService.eliminarDescuento(d.id)
    toast.success('Descuento eliminado')
    descuentos.value = await promocionService.listarDescuentos()
  } catch {
    // toast
  }
}

function resetDom() {
  editandoDomId.value = null
  Object.assign(formDom, { id: null, fechaInicio: '', fechaFin: '', activo: true, descripcion: '' })
}

async function guardarDomicilioGratis() {
  if (!validarRango(formDom.fechaInicio, formDom.fechaFin)) return
  guardandoDom.value = true
  try {
    if (editandoDomId.value) {
      await promocionService.actualizarDomicilioGratis(editandoDomId.value, { ...formDom })
      toast.success('Domicilios gratis actualizados')
    } else {
      await promocionService.crearDomicilioGratis({ ...formDom })
      toast.success('Domicilios gratis creados')
    }
    resetDom()
    domicilios.value = await promocionService.listarDomiciliosGratis()
  } catch {
    // toast
  } finally {
    guardandoDom.value = false
  }
}

function editarDom(d: DomicilioGratis) {
  editandoDomId.value = d.id
  Object.assign(formDom, { ...d })
}

async function toggleDom(d: DomicilioGratis) {
  if (d.id == null) return
  try {
    await promocionService.actualizarDomicilioGratis(d.id, { ...d, activo: !d.activo })
    domicilios.value = await promocionService.listarDomiciliosGratis()
  } catch {
    // toast
  }
}

async function eliminarDom(d: DomicilioGratis) {
  if (d.id == null) return
  try {
    await promocionService.eliminarDomicilioGratis(d.id)
    toast.success('Domicilio gratis eliminado')
    domicilios.value = await promocionService.listarDomiciliosGratis()
  } catch {
    // toast
  }
}

function resetZona() {
  editandoZonaId.value = null
  Object.assign(formZona, { id: null, barrio: '', ciudad: 'Palmira', precioDomicilio: 5000, activo: true })
}

function editarZona(z: ZonaEnvio) {
  editandoZonaId.value = z.id
  Object.assign(formZona, { ...z })
}

async function guardarZona() {
  if (!formZona.barrio.trim()) {
    toast.error('El barrio es obligatorio')
    return
  }
  try {
    if (editandoZonaId.value) {
      await promocionService.actualizarZona(editandoZonaId.value, { ...formZona, barrio: formZona.barrio.trim() })
      toast.success('Barrio actualizado')
    } else {
      await promocionService.crearZona({ ...formZona, barrio: formZona.barrio.trim() })
      toast.success('Barrio agregado')
    }
    resetZona()
    zonas.value = await promocionService.listarZonas()
  } catch {
    // toast
  }
}

async function eliminarZona(z: ZonaEnvio) {
  if (z.id == null) return
  try {
    await promocionService.eliminarZona(z.id)
    toast.success('Barrio eliminado')
    zonas.value = await promocionService.listarZonas()
  } catch {
    // toast
  }
}
</script>
