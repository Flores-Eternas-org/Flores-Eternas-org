<template>
  <div>
    <h2 class="text-xl font-serif text-text-primary mb-4">Gestiona tu inventario</h2>

    <div class="grid grid-cols-1 md:grid-cols-2 gap-4 mb-6">
      <div>
        <label class="block text-sm text-text-primary font-medium mb-1">Nombre</label>
        <input
          v-model="store.nombre"
          type="text"
          placeholder="Nombre del insumo o adición"
          class="w-full rounded-lg border border-border-soft bg-bg-input px-3 py-2"
        />
      </div>

      <div>
        <label class="block text-sm text-text-primary font-medium mb-1">Descripción</label>
        <input
          v-model="store.descripcion"
          type="text"
          placeholder="Descripción"
          class="w-full rounded-lg border border-border-soft bg-bg-input px-3 py-2"
        />
      </div>

      <div>
        <label class="block text-sm text-text-primary font-medium mb-1">Tipo</label>
        <select
          v-model="store.tipo"
          class="w-full rounded-lg border border-border-soft bg-bg-input px-3 py-2"
        >
          <option v-for="t in TIPOS_INSUMO" :key="t.value" :value="t.value">{{ t.label }}</option>
        </select>
        <p class="text-xs text-text-primary/60 mt-1">
          {{ store.tipo === 'ADICION' ? 'Se puede vender como extra opcional en ramos y personalizados.' : 'Solo se usa para elaborar ramos de catálogo; no se vende aparte.' }}
        </p>
      </div>

      <div>
        <label class="block text-sm text-text-primary font-medium mb-1">Precio costo (COP)</label>
        <input
          v-model.number="store.precioCosto"
          type="number"
          min="0"
          step="1"
          placeholder="Precio costo"
          class="w-full rounded-lg border border-border-soft bg-bg-input px-3 py-2"
        />
      </div>

      <div v-if="store.tipo === 'ADICION'">
        <label class="block text-sm text-text-primary font-medium mb-1">
          Precio venta (COP)
          <span class="text-xs text-text-primary/60 font-normal">(vacío = usa costo)</span>
        </label>
        <input
          v-model.number="store.precioVenta"
          type="number"
          min="0"
          step="1"
          placeholder="Precio venta"
          class="w-full rounded-lg border border-border-soft bg-bg-input px-3 py-2"
        />
      </div>

      <div>
        <label class="block text-sm text-text-primary font-medium mb-1">Unidad de medida</label>
        <select
          v-model="store.unidadMedida"
          :disabled="unidadBloqueada"
          class="w-full rounded-lg border border-border-soft bg-bg-input px-3 py-2 disabled:opacity-60 disabled:cursor-not-allowed"
        >
          <option v-for="u in UNIDADES_MEDIDA" :key="u.value" :value="u.value">{{ u.label }}</option>
        </select>
        <p v-if="unidadBloqueada" class="text-xs text-amber-600 mt-1">
          {{ motivoBloqueoUnidad }}
        </p>
      </div>

      <div>
        <label class="block text-sm text-text-primary font-medium mb-1">
          Stock
          <span class="text-xs text-text-primary/60 font-normal">(vacío = ilimitado)</span>
        </label>
        <CantidadInput v-model="store.stock" :unidad="store.unidadMedida" placeholder="Sin control" />
      </div>
    </div>

    <div class="mb-6 flex gap-2">
      <button
        @click="guardarProducto"
        :disabled="guardando"
        class="px-6 py-2 rounded-lg bg-btn-primary text-btn-primary-text"
      >
        {{ guardando ? 'Guardando...' : (store.esEdicion ? 'Actualizar' : 'Guardar') }}
      </button>
      <button
        v-if="store.esEdicion"
        @click="store.resetForm()"
        class="px-6 py-2 rounded-lg bg-gray-300"
      >
        Cancelar
      </button>
    </div>

    <p v-if="store.error" class="text-red-600 text-sm mb-4">{{ store.error }}</p>

    <div class="mb-4 flex flex-col sm:flex-row gap-3 items-start sm:items-center">
      <input
        v-model="busqueda"
        type="text"
        placeholder="Buscar..."
        class="w-full sm:max-w-xs rounded-lg border border-border-soft bg-bg-input px-3 py-2"
      />
      <button
        type="button"
        @click="vistaLista = !vistaLista"
        class="flex items-center gap-2 px-4 py-2 rounded-lg text-sm font-medium bg-text-primary text-white hover:opacity-90 transition"
      >
        <Icon :icon="vistaLista ? 'mdi:view-grid-outline' : 'mdi:view-agenda-outline'" class="text-base" />
        {{ vistaLista ? 'Cuadrícula' : 'Lista' }}
      </button>
    </div>

    <div class="bg-bg-card rounded-xl overflow-hidden">
      <div v-if="productosFiltrados.length && vistaLista" class="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 gap-3 p-3">
        <div
          v-for="item in productosFiltrados"
          :key="item.id"
          class="bg-white border border-border-soft rounded-xl p-3 shadow-sm flex flex-col gap-2"
        >
          <div class="flex items-center justify-between gap-2">
            <p class="text-sm font-semibold text-text-primary truncate">{{ item.nombre }}</p>
            <span
              class="inline-block px-2 py-0.5 rounded-full text-[11px] font-medium shrink-0"
              :class="item.tipo === 'ADICION' ? 'bg-amber-100 text-amber-800' : 'bg-sky-100 text-sky-800'"
            >{{ item.tipo === 'ADICION' ? 'Adición' : 'Insumo' }}</span>
          </div>
          <p class="text-xs text-text-primary/70 truncate">{{ item.descripcion || '—' }}</p>
          <div class="text-xs text-text-primary/80 space-y-0.5">
            <div class="flex justify-between"><span class="text-text-primary/60">Costo</span><span class="font-medium">${{ formatoPrecio(item.precioCosto) }}</span></div>
            <div v-if="item.tipo === 'ADICION'" class="flex justify-between"><span class="text-text-primary/60">Venta</span><span class="font-medium">${{ formatoPrecio(item.precioVenta ?? item.precioCosto) }}</span></div>
            <div class="flex justify-between"><span class="text-text-primary/60">Stock total</span><span class="font-medium">{{ stockTexto(item.stock) }} {{ abrevUnidad(item.unidadMedida) }}</span></div>
            <div v-if="item.stock != null" class="flex justify-between"><span class="text-text-primary/60">Reservado</span><span class="font-medium">{{ stockTexto(item.stockReservado ?? 0) }}</span></div>
            <div v-if="item.stock != null" class="flex justify-between"><span class="text-text-primary/60">Vendible</span><span class="font-medium">{{ stockTexto(item.stockVendible ?? 0) }}</span></div>
          </div>
          <div class="flex justify-between items-center gap-1 border-t border-border-soft/50 pt-2">
            <span
              v-if="item.disponibleEfectivo === false"
              class="inline-block px-2 py-0.5 rounded-full text-xs font-medium bg-red-100 text-red-700"
            >No disponible</span>
            <span
              v-else
              class="inline-block px-2 py-0.5 rounded-full text-xs font-medium bg-green-100 text-green-700"
            >Disponible</span>
            <span class="flex gap-1">
              <button @click="abrirEntrada(item)" class="px-2 py-1 text-sm text-green-700 hover:opacity-80" title="Entrada de stock">
                <Icon icon="mdi:package-down" class="text-lg" />
              </button>
              <button @click="store.editarProducto(item)" class="px-2 py-1 text-sm text-[#8C5A3C] hover:opacity-80" title="Editar">
                <Icon icon="mdi:pencil-outline" class="text-lg" />
              </button>
              <button @click="confirmarEliminar(item)" class="px-2 py-1 text-sm text-[#A52A2A] hover:text-[#7C1D1B]" title="Eliminar">
                <Icon icon="mdi:delete-outline" class="text-lg" />
              </button>
            </span>
          </div>
        </div>
      </div>

      <div v-else-if="productosFiltrados.length" class="flex flex-col gap-2 p-3">
        <div
          v-for="item in productosFiltrados"
          :key="item.id"
          class="bg-white border border-border-soft rounded-xl px-3 py-2 shadow-sm flex items-center gap-3"
        >
          <span
            class="inline-block px-2 py-0.5 rounded-full text-[11px] font-medium flex-shrink-0"
            :class="item.tipo === 'ADICION' ? 'bg-amber-100 text-amber-800' : 'bg-sky-100 text-sky-800'"
          >{{ item.tipo === 'ADICION' ? 'Adición' : 'Insumo' }}</span>
          <span class="text-sm font-medium text-text-primary flex-1 truncate">{{ item.nombre }}</span>
          <span class="text-xs text-text-primary/70 flex-shrink-0 hidden md:block truncate max-w-[220px]">{{ item.descripcion || '—' }}</span>
          <span class="text-xs text-text-primary/80 flex-shrink-0">
            Costo ${{ formatoPrecio(item.precioCosto) }}<template v-if="item.tipo === 'ADICION'"> · Venta ${{ formatoPrecio(item.precioVenta ?? item.precioCosto) }}</template> · {{ stockTexto(item.stock) }} {{ abrevUnidad(item.unidadMedida) }}
          </span>
          <span class="flex gap-1 flex-shrink-0">
            <button @click="abrirEntrada(item)" class="px-2 py-1 text-sm text-green-700 hover:opacity-80" title="Entrada de stock">
              <Icon icon="mdi:package-down" class="text-lg" />
            </button>
            <button @click="store.editarProducto(item)" class="px-2 py-1 text-sm text-[#8C5A3C] hover:opacity-80" title="Editar">
              <Icon icon="mdi:pencil-outline" class="text-lg" />
            </button>
            <button @click="confirmarEliminar(item)" class="px-2 py-1 text-sm text-[#A52A2A] hover:text-[#7C1D1B]" title="Eliminar">
              <Icon icon="mdi:delete-outline" class="text-lg" />
            </button>
          </span>
        </div>
      </div>

      <div v-else class="text-center py-8">No hay productos registrados.</div>
    </div>

    <div
      v-if="modalEntrada"
      class="fixed inset-0 z-50 flex items-center justify-center bg-black/40 p-4"
      @click.self="modalEntrada = null"
    >
      <div class="bg-white rounded-xl p-6 max-w-sm w-full shadow-xl space-y-4">
        <div>
          <h3 class="text-lg font-serif text-text-primary">Entrada de stock</h3>
          <p class="text-sm text-text-primary/60">{{ modalEntrada.nombre }} · stock actual: {{ stockTexto(modalEntrada.stock) }} {{ abrevUnidad(modalEntrada.unidadMedida) }}</p>
        </div>
        <div>
          <label class="block text-sm text-text-primary font-medium mb-1">Cantidad a ingresar ({{ abrevUnidad(modalEntrada.unidadMedida) }})</label>
          <input v-model.number="entradaForm.cantidad" type="number" min="0.001" step="any"
            class="w-full rounded-lg border border-border-soft bg-bg-input px-3 py-2" />
        </div>
        <div>
          <label class="block text-sm text-text-primary font-medium mb-1">Costo unitario (COP)</label>
          <input v-model.number="entradaForm.costoUnitario" type="number" min="0" step="1"
            class="w-full rounded-lg border border-border-soft bg-bg-input px-3 py-2" />
          <p class="text-xs text-text-primary/50 mt-1">Se actualiza el precio de costo del insumo para futuros cálculos de caja.</p>
        </div>
        <div>
          <label class="block text-sm text-text-primary font-medium mb-1">Motivo (opcional)</label>
          <input v-model="entradaForm.motivo" type="text" placeholder="Ej: Compra proveedor"
            class="w-full rounded-lg border border-border-soft bg-bg-input px-3 py-2" />
        </div>
        <div class="flex justify-end gap-2">
          <button type="button" class="px-4 py-2 rounded-lg text-sm bg-gray-200 text-gray-600 hover:bg-gray-300" @click="modalEntrada = null">Cancelar</button>
          <button type="button" :disabled="guardandoEntrada" class="px-4 py-2 rounded-lg text-sm bg-btn-primary text-btn-primary-text disabled:opacity-50" @click="ejecutarEntrada">
            {{ guardandoEntrada ? 'Guardando...' : 'Registrar entrada' }}
          </button>
        </div>
      </div>
    </div>

    <div
      v-if="modalEliminar"
      class="fixed inset-0 z-50 flex items-center justify-center bg-black/40"
      @click.self="modalEliminar = null"
    >
      <div class="bg-white rounded-xl p-6 max-w-sm mx-4 shadow-xl">
        <p class="text-text-primary mb-4">
          ¿Estás seguro de que deseas eliminar <strong>{{ modalEliminar.nombre }}</strong>?
        </p>
        <div class="flex justify-end gap-2">
          <button type="button" @click="modalEliminar = null" class="px-4 py-2 rounded-lg text-sm bg-gray-200 text-gray-600 hover:bg-gray-300">Cancelar</button>
          <button type="button" @click="ejecutarEliminar" class="px-4 py-2 rounded-lg text-sm bg-red-500 text-white hover:bg-red-600">Eliminar</button>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useInventarioStore } from '~/stores/inventario.store'
import { useToast } from '~/composables/useToast'
import { TIPOS_INSUMO, UNIDADES_MEDIDA } from '~/models/inventario.model'
import type { Inventario, UnidadMedida } from '~/models/inventario.model'
import { formatoPrecio } from '~/utils/formatters'
import CantidadInput from '~/components/ui/CantidadInput.vue'

const store = useInventarioStore()
const toast = useToast()

const busqueda = ref('')
const vistaLista = ref(false)
const guardando = ref(false)
const modalEliminar = ref<Inventario | null>(null)
const modalEntrada = ref<Inventario | null>(null)
const guardandoEntrada = ref(false)
const entradaForm = ref({ cantidad: null as number | null, costoUnitario: null as number | null, motivo: '' })

function abrirEntrada(producto: Inventario) {
  modalEntrada.value = producto
  entradaForm.value = { cantidad: null, costoUnitario: producto.precioCosto ?? null, motivo: '' }
}

async function ejecutarEntrada() {
  if (!modalEntrada.value) return
  if (!entradaForm.value.cantidad || entradaForm.value.cantidad <= 0) {
    toast.error('La cantidad debe ser mayor a cero')
    return
  }
  if (entradaForm.value.costoUnitario == null || entradaForm.value.costoUnitario < 0) {
    toast.error('Ingresa un costo unitario válido')
    return
  }
  guardandoEntrada.value = true
  const ok = await store.registrarEntrada(modalEntrada.value.id, {
    cantidad: entradaForm.value.cantidad,
    costoUnitario: entradaForm.value.costoUnitario,
    motivo: entradaForm.value.motivo || undefined,
  })
  guardandoEntrada.value = false
  if (ok) {
    toast.success('Entrada de stock registrada')
    modalEntrada.value = null
  } else {
    toast.error(store.error || 'No se pudo registrar la entrada')
  }
}

const productoEditando = computed(() =>
  store.editandoId == null ? null : store.productos.find(p => p.id === store.editandoId) ?? null
)

const ramosQueUsan = computed(() => productoEditando.value?.ramosQueUsan ?? [])

const unidadBloqueada = computed(() => {
  if (!store.esEdicion || store.editandoId == null) return false
  const actual = productoEditando.value
  const tieneReservas = (actual?.stockReservado ?? 0) > 0
  return ramosQueUsan.value.length > 0 || tieneReservas
})

const motivoBloqueoUnidad = computed(() => {
  if (ramosQueUsan.value.length > 0) {
    return `No puedes cambiar la unidad porque este insumo se usa en: ${ramosQueUsan.value.join(', ')}.`
  }
  if ((productoEditando.value?.stockReservado ?? 0) > 0) {
    return 'No puedes cambiar la unidad porque hay reservas activas de este insumo.'
  }
  return ''
})

const UNIDADES_ABREV: Record<UnidadMedida, string> = {
  UNIDAD: 'und', PLIEGO: 'pliegos', HOJA: 'hojas', METRO: 'm', CENTIMETRO: 'cm',
  GRAMO: 'g', KILOGRAMO: 'kg',
}

function abrevUnidad(unidad?: UnidadMedida | null): string {
  return UNIDADES_ABREV[unidad ?? 'UNIDAD'] ?? 'und'
}

function stockTexto(valor: number | null | undefined): string {
  if (valor == null) return '∞'
  return new Intl.NumberFormat('es-CO', { maximumFractionDigits: 3 }).format(valor)
}

onMounted(() => {
  store.cargarInventario()
})

async function guardarProducto() {
  const esEdicion = store.esEdicion
  guardando.value = true
  await store.guardarProducto()
  guardando.value = false
  if (!store.error) {
    toast.success(esEdicion ? 'Producto actualizado con éxito' : 'Producto creado con éxito')
  } else {
    toast.error(store.error)
  }
}

function confirmarEliminar(producto: Inventario) {
  modalEliminar.value = producto
}

async function ejecutarEliminar() {
  if (!modalEliminar.value) return
  const producto = modalEliminar.value
  await store.eliminarProducto(producto.id)
  if (!store.error) {
    toast.success('Producto eliminado con éxito')
  } else {
    toast.error(store.error)
  }
  modalEliminar.value = null
}

const productosFiltrados = computed(() =>
  store.productos.filter(producto =>
    producto.nombre.toLowerCase().includes(busqueda.value.toLowerCase())
  )
)
</script>
