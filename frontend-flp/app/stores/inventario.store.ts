import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { inventarioService } from '~/services/inventario.service'
import type { Inventario, TipoInsumo, UnidadMedida } from '~/models/inventario.model'
import { permiteDecimales } from '~/models/inventario.model'

export const useInventarioStore = defineStore('inventario', () => {

  const nombre = ref('')
  const descripcion = ref('')
  const precioCosto = ref<number | null>(null)
  const precioVenta = ref<number | null>(null)
  const stock = ref<number | null>(null)
  const unidadMedida = ref<UnidadMedida>('UNIDAD')
  const tipo = ref<TipoInsumo>('INSUMO')

  const editandoId = ref<number | null>(null)
  const esEdicion = computed(() => editandoId.value !== null)

  const productos = ref<Inventario[]>([])
  const loading = ref(false)
  const error = ref<string | null>(null)

  async function cargarInventario() {
    loading.value = true
    error.value = null
    try {
      productos.value = await inventarioService.listar()
    } catch (e) {
      error.value = e instanceof Error ? e.message : 'Error al cargar inventario'
    } finally {
      loading.value = false
    }
  }

  function resetForm() {
    editandoId.value = null
    nombre.value = ''
    descripcion.value = ''
    precioCosto.value = null
    precioVenta.value = null
    stock.value = null
    unidadMedida.value = 'UNIDAD'
    tipo.value = 'INSUMO'
  }

  async function guardarProducto() {
    error.value = null

    if (!nombre.value.trim()) {
      error.value = 'Debe ingresar el nombre del producto'
      return
    }

    if (precioCosto.value === null || precioCosto.value < 0) {
      error.value = 'Debe ingresar el precio de costo'
      return
    }

    if (tipo.value === 'ADICION' && precioVenta.value !== null && precioVenta.value < 0) {
      error.value = 'El precio de venta no puede ser negativo'
      return
    }

    if (stock.value !== null) {
      if (!Number.isFinite(stock.value)) {
        error.value = 'Ingresa una cantidad de stock válida'
        return
      }
      if (stock.value < 0) {
        error.value = 'El stock no puede ser negativo'
        return
      }
      if (editandoId.value) {
        const actual = productos.value.find(p => p.id === editandoId.value)
        const reservado = actual?.stockReservado ?? 0
        if (stock.value < reservado) {
          error.value = `El stock total no puede ser menor que el stock reservado activo (${reservado})`
          return
        }
      }
      if (!permiteDecimales(unidadMedida.value) && !Number.isInteger(stock.value)) {
        error.value = 'Para esta unidad el stock debe ser un número entero'
        return
      }
      if (permiteDecimales(unidadMedida.value) && Math.round(stock.value * 1000) !== stock.value * 1000) {
        error.value = 'El stock admite máximo 3 decimales'
        return
      }
    }

    const payload: Partial<Inventario> = {
      nombre: nombre.value,
      descripcion: descripcion.value,
      precioCosto: Math.round(Number(precioCosto.value)),
      precioVenta: tipo.value === 'ADICION' && precioVenta.value !== null ? Math.round(Number(precioVenta.value)) : null,
      stock: stock.value,
      unidadMedida: unidadMedida.value,
      tipo: tipo.value,
    }

    try {
      if (editandoId.value) {
        await inventarioService.actualizar(editandoId.value, payload)
      } else {
        await inventarioService.crear(payload)
      }
    } catch (e) {
      error.value = e instanceof Error ? e.message : 'Error al guardar el producto'
      return
    }

    await cargarInventario()
    resetForm()
  }

  function editarProducto(producto: Inventario) {
    editandoId.value = producto.id
    nombre.value = producto.nombre
    descripcion.value = producto.descripcion
    precioCosto.value = producto.precioCosto
    precioVenta.value = producto.precioVenta ?? null
    stock.value = producto.stock
    unidadMedida.value = producto.unidadMedida ?? 'UNIDAD'
    tipo.value = producto.tipo ?? 'INSUMO'
  }

  async function eliminarProducto(id: number) {
    error.value = null
    try {
      await inventarioService.eliminar(id)
    } catch (e) {
      error.value = e instanceof Error ? e.message : 'Error al eliminar el producto'
      return
    }
    await cargarInventario()
  }

  async function registrarEntrada(id: number, data: { cantidad: number; costoUnitario: number; motivo?: string }): Promise<boolean> {
    error.value = null
    try {
      await inventarioService.registrarEntrada(id, data)
    } catch (e) {
      error.value = e instanceof Error ? e.message : 'Error al registrar la entrada de stock'
      return false
    }
    await cargarInventario()
    return true
  }

  return {
    productos, loading, error,
    nombre, descripcion, precioCosto, precioVenta, stock, unidadMedida, tipo,
    editandoId, esEdicion,
    cargarInventario, guardarProducto, editarProducto, eliminarProducto, resetForm, registrarEntrada
  }
})
