<template>
    <div>
  
      <h2 class="text-xl font-serif text-text-primary mb-4">
        Gestiona tu inventario
      </h2>
      
      <div class="grid grid-cols-1 md:grid-cols-2 gap-4 mb-6">

<div>
  <label class="block text-sm text-text-primary font-medium mb-1">Nombre del producto</label>
  <input
    v-model="store.nombre"
    type="text"
    placeholder="Nombre del producto"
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
  <label class="block text-sm text-text-primary font-medium mb-1">Precio costo (COP)</label>
  <input
    v-model.number="store.precioCosto"
    type="number"
    min="0"
    placeholder="Precio costo"
    class="w-full rounded-lg border border-border-soft bg-bg-input px-3 py-2"
  />
</div>

<div>
  <label class="block text-sm text-text-primary font-medium mb-1">
    Precio venta (COP)
    <span class="text-xs text-text-primary/60 font-normal">(vacío = usa costo)</span>
  </label>
  <input
    v-model.number="store.precioVenta"
    type="number"
    min="0"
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
    No puedes cambiar la unidad porque el insumo tiene recetas o reservas activas.
  </p>
</div>

<div>
  <label class="block text-sm text-text-primary font-medium mb-1">
    Stock
    <span class="text-xs text-text-primary/60 font-normal">(vacío = ilimitado)</span>
  </label>
  <input
    type="number"
    min="0"
    :step="permiteDecimales(store.unidadMedida) ? 0.001 : 1"
    :value="store.stock ?? ''"
    placeholder="Sin control"
    class="w-full rounded-lg border border-border-soft bg-bg-input px-3 py-2"
    @input="store.stock = ($event.target as HTMLInputElement).value === '' ? null : Number(($event.target as HTMLInputElement).value)"
  />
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
          placeholder="Buscar producto..."
          class="w-full sm:max-w-xs rounded-lg border border-border-soft bg-bg-input px-3 py-2"
        />
        <button
          type="button"
          @click="vistaLista = !vistaLista"
          class="flex items-center gap-2 px-4 py-2 rounded-lg text-sm font-medium bg-text-primary text-white hover:opacity-90 transition"
          :title="vistaLista ? 'Cambiar a cuadrícula' : 'Cambiar a lista'"
        >
          <Icon :icon="vistaLista ? 'mdi:view-grid-outline' : 'mdi:view-agenda-outline'" class="text-base" />
          {{ vistaLista ? 'Cuadrícula' : 'Lista' }}
        </button>
      </div>
  
      <div class="bg-bg-card rounded-xl overflow-hidden">

        <div
          v-if="productosFiltrados.length && vistaLista"
          class="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 gap-3 p-3"
        >
          <div
            v-for="item in productosFiltrados"
            :key="item.id"
            class="bg-white border border-border-soft rounded-xl p-3 shadow-sm flex flex-col gap-2"
          >
            <p class="text-sm font-semibold text-text-primary truncate">{{ item.nombre }}</p>
            <p class="text-xs text-text-primary/70 truncate">{{ item.descripcion || '—' }}</p>
            <div class="text-xs text-text-primary/80 space-y-0.5">
              <div class="flex justify-between"><span class="text-text-primary/60">Costo</span><span class="font-medium">${{ item.precioCosto }}</span></div>
              <div class="flex justify-between"><span class="text-text-primary/60">Venta</span><span class="font-medium">${{ item.precioVenta ?? item.precioCosto }}</span></div>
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
              <button
                type="button"
                @click="abrirReceta(item)"
                class="px-2 py-1 text-sm text-text-primary hover:opacity-80"
                title="Receta de consumo"
              >
                <Icon icon="mdi:receipt-text-outline" class="text-lg" />
              </button>
              <button
                @click="store.editarProducto(item)"
                class="px-2 py-1 text-sm text-[#8C5A3C] hover:opacity-80"
                title="Editar"
              >
                <Icon icon="mdi:pencil-outline" class="text-lg" />
              </button>
              <button
                @click="confirmarEliminar(item)"
                class="px-2 py-1 text-sm text-[#A52A2A] hover:text-[#7C1D1B]"
                title="Eliminar"
              >
                <Icon icon="mdi:delete-outline" class="text-lg" />
              </button>
              </span>
            </div>
          </div>
        </div>

        <div
          v-else-if="productosFiltrados.length"
          class="flex flex-col gap-2 p-3"
        >
          <div
            v-for="item in productosFiltrados"
            :key="item.id"
            class="bg-white border border-border-soft rounded-xl px-3 py-2 shadow-sm flex items-center gap-3"
          >
            <span class="text-sm font-medium text-text-primary flex-1 truncate">{{ item.nombre }}</span>
            <span class="text-xs text-text-primary/70 flex-shrink-0 hidden md:block truncate max-w-[220px]">{{ item.descripcion || '—' }}</span>
            <span class="text-xs text-text-primary/80 flex-shrink-0">Costo ${{ item.precioCosto }} · Venta ${{ item.precioVenta ?? item.precioCosto }} · {{ stockTexto(item.stock) }} {{ abrevUnidad(item.unidadMedida) }}</span>
            <span class="flex gap-1 flex-shrink-0">
              <button
                type="button"
                @click="abrirReceta(item)"
                class="px-2 py-1 text-sm text-text-primary hover:opacity-80"
                title="Receta de consumo"
              >
                <Icon icon="mdi:receipt-text-outline" class="text-lg" />
              </button>
              <button
                @click="store.editarProducto(item)"
                class="px-2 py-1 text-sm text-[#8C5A3C] hover:opacity-80"
                title="Editar"
              >
                <Icon icon="mdi:pencil-outline" class="text-lg" />
              </button>
              <button
                @click="confirmarEliminar(item)"
                class="px-2 py-1 text-sm text-[#A52A2A] hover:text-[#7C1D1B]"
                title="Eliminar"
              >
                <Icon icon="mdi:delete-outline" class="text-lg" />
              </button>
            </span>
          </div>
        </div>
  
        <div
          v-else
          class="text-center py-8"
        >
          No hay productos registrados.
        </div>
  
      </div>
  
      <!-- Modal eliminar -->
      <div
        v-if="modalEliminar"
        class="fixed inset-0 z-50 flex items-center justify-center bg-black/40"
        @click.self="modalEliminar = null"
      >
        <div class="bg-white rounded-xl p-6 max-w-sm mx-4 shadow-xl">
          <p class="text-text-primary mb-4">
            ¿Estás seguro de que deseas eliminar el producto <strong>{{ modalEliminar.nombre }}</strong>?
          </p>
          <div class="flex justify-end gap-2">
            <button
              type="button"
              @click="modalEliminar = null"
              class="px-4 py-2 rounded-lg text-sm bg-gray-200 text-gray-600 hover:bg-gray-300"
            >
              Cancelar
            </button>
            <button
              type="button"
              @click="ejecutarEliminar"
              class="px-4 py-2 rounded-lg text-sm bg-red-500 text-white hover:bg-red-600"
            >
              Eliminar
            </button>
          </div>
        </div>
      </div>

      <!-- Modal receta de adición -->
      <div
        v-if="modalReceta"
        class="fixed inset-0 z-50 flex items-center justify-center bg-black/40"
        @click.self="cerrarReceta"
      >
        <div class="bg-white rounded-xl p-6 max-w-xl w-full mx-4 shadow-xl max-h-[85vh] overflow-y-auto">
          <div class="flex items-start justify-between gap-3 mb-2">
            <div>
              <h3 class="text-base font-semibold text-text-primary">Receta de consumo</h3>
              <p class="text-xs text-text-primary/60">{{ modalReceta.nombre }}</p>
            </div>
            <button type="button" class="text-text-primary/50 hover:text-text-primary" @click="cerrarReceta">
              <Icon icon="mdi:close" class="text-xl" />
            </button>
          </div>
          <p class="text-xs text-text-primary/60 mb-4">
            Define los insumos que consume cada unidad de esta adición. Si no hay receta, se descuenta el stock de la adición directamente.
          </p>
          <div v-if="recetaCargando" class="text-sm text-text-primary/60 py-6 text-center">Cargando receta...</div>
          <template v-else>
            <RecetaConsumoEditor
              v-model="recetaReglas"
              :insumos="store.productos"
              :excluir-insumo-id="modalReceta.id"
              :disabled="recetaGuardando"
            />
            <p v-if="recetaError" class="text-red-600 text-sm mt-3">{{ recetaError }}</p>
            <div class="flex justify-end gap-2 mt-5">
              <button
                type="button"
                @click="cerrarReceta"
                class="px-4 py-2 rounded-lg text-sm bg-gray-200 text-gray-600 hover:bg-gray-300"
              >
                Cancelar
              </button>
              <button
                type="button"
                :disabled="recetaGuardando"
                class="px-4 py-2 rounded-lg text-sm bg-btn-primary text-btn-primary-text hover:opacity-90 disabled:opacity-50"
                @click="guardarRecetaModal"
              >
                {{ recetaGuardando ? 'Guardando...' : 'Guardar receta' }}
              </button>
            </div>
          </template>
        </div>
      </div>
  
    </div>
  </template>
  
  <script setup lang="ts">
  import { ref, computed, onMounted } from 'vue'
  import { useInventarioStore } from '~/stores/inventario.store'
  import { useNegocioStore } from '~/stores/negocio.store'
  import { useToast } from '~/composables/useToast'
  import { consumoService } from '~/services/consumo-estandar.service'
  import { UNIDADES_MEDIDA, permiteDecimales } from '~/models/inventario.model'
  import type { Inventario, UnidadMedida } from '~/models/inventario.model'
  import type { ReglaConsumoForm } from '~/models/consumo.model'
  import RecetaConsumoEditor from '~/components/negocio/RecetaConsumoEditor.vue'
  
  const store = useInventarioStore()
  const negocio = useNegocioStore()
  const toast = useToast()

  const busqueda = ref('')
  const vistaLista = ref(false)
  const guardando = ref(false)
  const modalEliminar = ref<Inventario | null>(null)

  const modalReceta = ref<Inventario | null>(null)
  const recetaReglas = ref<ReglaConsumoForm[]>([])
  const recetaCargando = ref(false)
  const recetaGuardando = ref(false)
  const recetaError = ref<string | null>(null)

  const unidadBloqueada = computed(() => {
    if (!store.esEdicion || store.editandoId == null) return false
    const actual = store.productos.find(p => p.id === store.editandoId)
    const tieneReservas = (actual?.stockReservado ?? 0) > 0
    const tieneRecetas = negocio.consumos.some(c =>
      c.inventarioInsumoId === store.editandoId ||
      c.inventarioAdicionId === store.editandoId
    )
    return tieneReservas || tieneRecetas
  })

  const UNIDADES_ABREV: Record<UnidadMedida, string> = {
    UNIDAD: 'und',
    PAR: 'par',
    HOJA: 'hojas',
    METRO: 'm',
    CENTIMETRO: 'cm',
    GRAMO: 'g',
    KILOGRAMO: 'kg',
    MILILITRO: 'ml',
    LITRO: 'L',
    ROLLO: 'rollos',
  }

  function abrevUnidad(unidad?: UnidadMedida | null): string {
    return UNIDADES_ABREV[unidad ?? 'UNIDAD'] ?? 'und'
  }

  function stockTexto(valor: number | null | undefined): string {
    if (valor == null) return '∞'
    return new Intl.NumberFormat('es-CO', { maximumFractionDigits: 3 }).format(valor)
  }

  async function abrirReceta(item: Inventario) {
    modalReceta.value = item
    recetaReglas.value = []
    recetaError.value = null
    recetaCargando.value = true
    try {
      const reglas = await consumoService.listar({ ambito: 'ADICION', referenciaId: item.id })
      recetaReglas.value = reglas.map(r => ({
        inventarioInsumoId: r.inventarioInsumoId,
        cantidad: r.cantidad,
        descripcion: r.descripcion ?? '',
      }))
    } catch (e) {
      recetaError.value = e instanceof Error ? e.message : 'Error al cargar la receta'
    } finally {
      recetaCargando.value = false
    }
  }

  function cerrarReceta() {
    if (recetaGuardando.value) return
    modalReceta.value = null
    recetaError.value = null
  }

  async function guardarRecetaModal() {
    if (!modalReceta.value) return
    recetaGuardando.value = true
    recetaError.value = null
    const ok = await negocio.guardarReceta('ADICION', modalReceta.value.id, recetaReglas.value)
    recetaGuardando.value = false
    if (!ok) {
      recetaError.value = negocio.recetaError ?? 'Error al guardar la receta'
      return
    }
    toast.success('Receta de consumo guardada con éxito')
    modalReceta.value = null
    await store.cargarInventario()
  }

  onMounted(() => {
    store.cargarInventario()
    negocio.cargarConsumos()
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

  const productosFiltrados = computed(() => {
    return store.productos.filter(producto =>
      producto.nombre.toLowerCase().includes(
        busqueda.value.toLowerCase()
      )
    )
  })
  </script>