import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import type { RamoResponse, DetalleLineaForm } from '../models/ramo.model'
import type { CategoriaRamo } from '../models/categoria-ramo.model'
import type { TipoFlor } from '../models/tipo-flor.model'
import type { ColorFlor } from '../models/color-flor.model'
import type { ReglaConsumo, ReglaConsumoForm, AmbitoConsumo, ReglaConsumoRequest } from '../models/consumo.model'
import type { Inventario } from '../models/inventario.model'
import { ramoService } from '../services/ramo.service'
import { categoriaRamoService } from '../services/categoria-ramo.service'
import { tipoFlorService } from '../services/tipo-flor.service'
import { colorFlorService } from '../services/color-flor.service'
import { consumoService } from '../services/consumo-estandar.service'
import { inventarioService } from '../services/inventario.service'

export const useNegocioStore = defineStore('negocio', () => {

  /* ─── Sección A: Ramos ─── */
  const ramos = ref<RamoResponse[]>([])
  const ramoLoading = ref(false)
  const ramoError = ref<string | null>(null)

  const ramoEditandoId = ref<number | null>(null)
  const ramoFormNombre = ref('')
  const ramoFormPrecio = ref<number | null>(null)
  const ramoFormDescripcion = ref('')
  const ramoFormFoto = ref('')
  const ramoFormIdCategoria = ref<number | null>(null)
  const ramoFormDisponible = ref(true)
  const ramoFormStock = ref<number | null>(null)
  const ramoFormStockReservado = ref(0)
  const ramoFormDetalles = ref<DetalleLineaForm[]>([])
  const ramoFormColoresIds = ref<number[]>([])
  const ramoFormAdicionesIds = ref<number[]>([])
  const ramoFormConsumos = ref<ReglaConsumoForm[]>([])

  const esEdicionRamo = computed(() => ramoEditandoId.value !== null)

  function resetRamoForm() {
    ramoEditandoId.value = null
    ramoFormNombre.value = ''
    ramoFormPrecio.value = null
    ramoFormDescripcion.value = ''
    ramoFormFoto.value = ''
    ramoFormIdCategoria.value = null
    ramoFormDisponible.value = true
    ramoFormStock.value = null
    ramoFormStockReservado.value = 0
    ramoFormDetalles.value = []
    ramoFormColoresIds.value = []
    ramoFormAdicionesIds.value = []
    ramoFormConsumos.value = []
  }

  function agregarLineaDetalle() {
    ramoFormDetalles.value.push({ idTipoFlor: null, idColorFlor: null, cantidad: 1 })
  }

  function eliminarLineaDetalle(index: number) {
    ramoFormDetalles.value.splice(index, 1)
  }

  function reglasFormARequest(reglas: ReglaConsumoForm[]): ReglaConsumoRequest[] {
    return reglas
      .filter(r => r.inventarioInsumoId != null && r.cantidad != null && r.cantidad > 0)
      .map(r => ({
        inventarioInsumoId: r.inventarioInsumoId!,
        cantidad: r.cantidad!,
        descripcion: r.descripcion || undefined,
      }))
  }

  async function cargarRamos() {
    ramoLoading.value = true
    ramoError.value = null
    try {
      ramos.value = await ramoService.listar()
    } catch (e) {
      ramoError.value = e instanceof Error ? e.message : 'Error al cargar ramos'
    } finally {
      ramoLoading.value = false
    }
  }

  async function guardarRamo() {
    ramoLoading.value = true
    ramoError.value = null
    try {
      const detalles = ramoFormDetalles.value
        .filter(d => d.idTipoFlor && d.idColorFlor)
        .map(d => ({ cantidad: d.cantidad, idTipoFlor: d.idTipoFlor!, idColorFlor: d.idColorFlor! }))

      const payload = {
        nombreRamo: ramoFormNombre.value,
        precioRamo: ramoFormPrecio.value!,
        descripcionRamo: ramoFormDescripcion.value,
        fotoRamo: ramoFormFoto.value,
        idCategoriaRamo: ramoFormIdCategoria.value!,
        disponible: ramoFormDisponible.value,
        stock: ramoFormStock.value,
        detallesRamo: detalles,
        coloresIds: ramoFormColoresIds.value,
        adicionesIds: ramoFormAdicionesIds.value,
      }

      const guardado = ramoEditandoId.value
        ? await ramoService.actualizar(ramoEditandoId.value, payload)
        : await ramoService.crear(payload)

      const reglas = reglasFormARequest(ramoFormConsumos.value)
      await consumoService.reemplazar('RAMO', guardado.id, reglas)

      resetRamoForm()
      await cargarRamos()
      await cargarConsumos()
      await cargarInsumos()
    } catch (e) {
      ramoError.value = e instanceof Error ? e.message : 'Error al guardar ramo'
    } finally {
      ramoLoading.value = false
    }
  }

  function editarRamo(ramo: RamoResponse) {
    ramoEditandoId.value = ramo.id
    ramoFormNombre.value = ramo.nombreRamo
    ramoFormPrecio.value = ramo.precioRamo
    ramoFormDescripcion.value = ramo.descripcionRamo
    ramoFormFoto.value = ramo.fotoRamo
    ramoFormIdCategoria.value = ramo.categoria?.id ?? null
    ramoFormDisponible.value = ramo.disponible
    ramoFormStock.value = ramo.stock
    ramoFormStockReservado.value = ramo.stockReservado ?? 0
    ramoFormDetalles.value = ramo.detallesRamo.map(d => ({
      idTipoFlor: d.tipoFlor.id,
      idColorFlor: d.colorFlor.id,
      cantidad: d.cantidad,
    }))
    ramoFormColoresIds.value = (ramo.colores ?? []).map(c => c.id)
    ramoFormAdicionesIds.value = (ramo.adiciones ?? []).map(a => a.inventarioId)
    ramoFormConsumos.value = consumos.value
      .filter(c => c.ramoId === ramo.id)
      .map(c => ({
        inventarioInsumoId: c.inventarioInsumoId,
        cantidad: c.cantidad,
        descripcion: c.descripcion ?? '',
      }))
  }

  async function eliminarRamo(id: number) {
    ramoLoading.value = true
    ramoError.value = null
    try {
      await ramoService.eliminar(id)
      await cargarRamos()
      resetRamoForm()
    } catch (e) {
      ramoError.value = e instanceof Error ? e.message : 'Error al eliminar ramo'
    } finally {
      ramoLoading.value = false
    }
  }

  /* ─── Sección B: Categorías (eventos) ─── */
  const categorias = ref<CategoriaRamo[]>([])
  const catLoading = ref(false)
  const catError = ref<string | null>(null)

  const catFormNombre = ref('')
  const catEditandoId = ref<number | null>(null)

  const esEdicionCat = computed(() => catEditandoId.value !== null)

  function resetCatForm() {
    catEditandoId.value = null
    catFormNombre.value = ''
  }

  async function cargarCategorias() {
    catLoading.value = true
    catError.value = null
    try {
      categorias.value = await categoriaRamoService.listar()
    } catch (e) {
      catError.value = e instanceof Error ? e.message : 'Error al cargar categorías'
    } finally {
      catLoading.value = false
    }
  }

  async function guardarCategoria() {
    catLoading.value = true
    catError.value = null
    try {
      if (catEditandoId.value) {
        await categoriaRamoService.actualizar(catEditandoId.value, { descripcionCategoriaRamo: catFormNombre.value })
      } else {
        await categoriaRamoService.crear({ descripcionCategoriaRamo: catFormNombre.value })
      }
      resetCatForm()
      await cargarCategorias()
      categoriasDisponibles.value = categorias.value
    } catch (e) {
      catError.value = e instanceof Error ? e.message : 'Error al guardar categoría'
    } finally {
      catLoading.value = false
    }
  }

  function editarCategoria(cat: CategoriaRamo) {
    catEditandoId.value = cat.id
    catFormNombre.value = cat.descripcionCategoriaRamo
  }

  async function eliminarCategoria(id: number) {
    catLoading.value = true
    catError.value = null
    try {
      await categoriaRamoService.eliminar(id)
      await cargarCategorias()
      categoriasDisponibles.value = categorias.value
    } catch (e) {
      catError.value = e instanceof Error ? e.message : 'Error al eliminar categoría'
    } finally {
      catLoading.value = false
    }
  }

  /* ─── Sección C: Opciones personalizadas ─── */
  const opcionSeleccionada = ref<'color' | 'flor' | 'base' | null>('flor')

  /* Colores */
  const colores = ref<ColorFlor[]>([])
  const colLoading = ref(false)
  const colError = ref<string | null>(null)

  const colFormNombre = ref('')
  const colEditandoId = ref<number | null>(null)

  const esEdicionCol = computed(() => colEditandoId.value !== null)

  function resetColForm() {
    colEditandoId.value = null
    colFormNombre.value = ''
  }

  async function cargarColores() {
    colLoading.value = true
    colError.value = null
    try {
      colores.value = await colorFlorService.listar()
    } catch (e) {
      colError.value = e instanceof Error ? e.message : 'Error al cargar colores'
    } finally {
      colLoading.value = false
    }
  }

  async function guardarColor() {
    colLoading.value = true
    colError.value = null
    try {
      if (colEditandoId.value) {
        await colorFlorService.actualizar(colEditandoId.value, { descripcionColor: colFormNombre.value })
      } else {
        await colorFlorService.crear({ descripcionColor: colFormNombre.value })
      }
      resetColForm()
      await cargarColores()
      coloresDisponibles.value = colores.value
    } catch (e) {
      colError.value = e instanceof Error ? e.message : 'Error al guardar color'
    } finally {
      colLoading.value = false
    }
  }

  function editarColor(color: ColorFlor) {
    colEditandoId.value = color.id
    colFormNombre.value = color.descripcionColor
  }

  async function eliminarColor(id: number) {
    colLoading.value = true
    colError.value = null
    try {
      await colorFlorService.eliminar(id)
      await cargarColores()
      coloresDisponibles.value = colores.value
    } catch (e) {
      colError.value = e instanceof Error ? e.message : 'Error al eliminar color'
    } finally {
      colLoading.value = false
    }
  }

  /* Flores */
  const flores = ref<TipoFlor[]>([])
  const florLoading = ref(false)
  const florError = ref<string | null>(null)

  const florFormDescripcion = ref('')
  const florFormPrecio = ref<number | null>(null)
  const florFormPorcentaje = ref<number | null>(null)
  const florFormIcono = ref<string | null>(null)
  const florFormIconoColor = ref<string | null>(null)
  const florFormPrecios = ref<Array<{ cantidad: number | null; precio: number | null }>>([])
  const florFormConsumos = ref<ReglaConsumoForm[]>([])
  const florEditandoId = ref<number | null>(null)

  const esEdicionFlor = computed(() => florEditandoId.value !== null)

  function resetFlorForm() {
    florEditandoId.value = null
    florFormDescripcion.value = ''
    florFormPrecio.value = null
    florFormPorcentaje.value = null
    florFormIcono.value = null
    florFormIconoColor.value = null
    florFormPrecios.value = []
    florFormConsumos.value = []
  }

  async function cargarFlores() {
    florLoading.value = true
    florError.value = null
    try {
      flores.value = await tipoFlorService.listar()
    } catch (e) {
      florError.value = e instanceof Error ? e.message : 'Error al cargar flores'
    } finally {
      florLoading.value = false
    }
  }

  async function guardarFlor() {
    florLoading.value = true
    florError.value = null
    try {
      const precios = florFormPrecios.value
        .filter(p => p.cantidad != null && p.cantidad > 0 && p.precio != null && p.precio > 0)
        .map(p => ({ cantidad: p.cantidad!, precio: p.precio! }))

      const payload: Record<string, unknown> = {
        descripcionFlor: florFormDescripcion.value,
        precioUnidad: florFormPrecio.value!,
        porcentajePorMayor: florFormPorcentaje.value!,
        precios,
      }
      if (florFormIcono.value) {
        payload.icono = florFormIcono.value
      }
      if (florFormIconoColor.value) {
        payload.iconoColor = florFormIconoColor.value
      }
      const guardada = florEditandoId.value
        ? await tipoFlorService.actualizar(florEditandoId.value, payload)
        : await tipoFlorService.crear(payload)

      await consumoService.reemplazar('FLOR', guardada.id, reglasFormARequest(florFormConsumos.value))

      resetFlorForm()
      await cargarFlores()
      await cargarConsumos()
      tiposFlorDisponibles.value = flores.value
    } catch (e) {
      florError.value = e instanceof Error ? e.message : 'Error al guardar flor'
    } finally {
      florLoading.value = false
    }
  }

  function editarFlor(flor: TipoFlor) {
    florEditandoId.value = flor.id
    florFormDescripcion.value = flor.descripcionFlor
    florFormPrecio.value = flor.precioUnidad
    florFormPorcentaje.value = flor.porcentajePorMayor
    florFormIcono.value = flor.icono ?? null
    florFormIconoColor.value = flor.iconoColor ?? null
    florFormPrecios.value = (flor.precios ?? []).map(p => ({ cantidad: p.cantidad, precio: p.precio }))
    florFormConsumos.value = consumos.value
      .filter(c => c.tipoFlorId === flor.id)
      .map(c => ({
        inventarioInsumoId: c.inventarioInsumoId,
        cantidad: c.cantidad,
        descripcion: c.descripcion ?? '',
      }))
  }

  async function eliminarFlor(id: number) {
    florLoading.value = true
    florError.value = null
    try {
      await tipoFlorService.eliminar(id)
      await cargarFlores()
      tiposFlorDisponibles.value = flores.value
    } catch (e) {
      florError.value = e instanceof Error ? e.message : 'Error al eliminar flor'
    } finally {
      florLoading.value = false
    }
  }

  /* ─── Datos compartidos para dropdowns ─── */
  const categoriasDisponibles = ref<CategoriaRamo[]>([])
  const tiposFlorDisponibles = ref<TipoFlor[]>([])
  const coloresDisponibles = ref<ColorFlor[]>([])
  const insumos = ref<Inventario[]>([])
  const consumos = ref<ReglaConsumo[]>([])
  const recetaError = ref<string | null>(null)

  async function cargarInsumos() {
    try {
      insumos.value = await inventarioService.listar()
    } catch {
      insumos.value = []
    }
  }

  async function cargarConsumos() {
    try {
      consumos.value = await consumoService.listar()
    } catch {
      consumos.value = []
    }
  }

  async function guardarReceta(ambito: AmbitoConsumo, referenciaId: number | null, reglas: ReglaConsumoForm[]): Promise<boolean> {
    recetaError.value = null
    try {
      await consumoService.reemplazar(ambito, referenciaId, reglasFormARequest(reglas))
      await Promise.all([cargarConsumos(), cargarInsumos()])
      return true
    } catch (e) {
      recetaError.value = e instanceof Error ? e.message : 'Error al guardar la receta de consumo'
      return false
    }
  }

  async function cargarCategoriasDisponibles() {
    categoriasDisponibles.value = await categoriaRamoService.listar()
  }

  async function cargarTiposFlorDisponibles() {
    tiposFlorDisponibles.value = await tipoFlorService.listar()
  }

  async function cargarColoresDisponibles() {
    coloresDisponibles.value = await colorFlorService.listar()
  }

  async function cargarDatosCompartidos() {
    const [cats, tipos, cols] = await Promise.all([
      categoriaRamoService.listar(),
      tipoFlorService.listar(),
      colorFlorService.listar(),
    ])
    categoriasDisponibles.value = cats
    tiposFlorDisponibles.value = tipos
    coloresDisponibles.value = cols
  }

  const categoriasVisibles = computed(() =>
    categorias.value.filter(c => !/personalizado/i.test(c.descripcionCategoriaRamo))
  )

  const categoriasDisponiblesVisibles = computed(() =>
    categoriasDisponibles.value.filter(c => !/personalizado/i.test(c.descripcionCategoriaRamo))
  )

  const ramosVisibles = computed(() =>
    ramos.value.filter(r => r.disponible !== false)
      .filter(r => !r.categoria || !/personalizado/i.test(r.categoria.descripcionCategoriaRamo))
  )

  async function cargarTodo() {
    await Promise.all([
      cargarRamos(),
      cargarCategorias(),
      cargarColores(),
      cargarFlores(),
      cargarDatosCompartidos(),
      cargarInsumos(),
      cargarConsumos(),
    ])
  }

  return {
    ramos, ramoLoading, ramoError,
    ramoEditandoId, ramoFormNombre, ramoFormPrecio, ramoFormDescripcion,
    ramoFormFoto, ramoFormIdCategoria, ramoFormDisponible, ramoFormStock, ramoFormStockReservado, ramoFormDetalles,
    ramoFormColoresIds, ramoFormAdicionesIds, ramoFormConsumos,
    esEdicionRamo,
    resetRamoForm, agregarLineaDetalle, eliminarLineaDetalle,
    cargarRamos, guardarRamo, editarRamo, eliminarRamo,

    categorias, catLoading, catError,
    catFormNombre, catEditandoId, esEdicionCat,
    resetCatForm,
    cargarCategorias, guardarCategoria, editarCategoria, eliminarCategoria,

    opcionSeleccionada,
    colores, colLoading, colError,
    colFormNombre, colEditandoId, esEdicionCol,
    resetColForm,
    cargarColores, guardarColor, editarColor, eliminarColor,
    flores, florLoading, florError,
    florFormDescripcion, florFormPrecio, florFormPorcentaje, florFormIcono, florFormIconoColor, florFormPrecios, florFormConsumos,
    florEditandoId, esEdicionFlor,
    resetFlorForm,
    cargarFlores, guardarFlor, editarFlor, eliminarFlor,

    categoriasDisponibles, tiposFlorDisponibles, coloresDisponibles, insumos, consumos, recetaError,
    categoriasVisibles, categoriasDisponiblesVisibles, ramosVisibles,
    cargarDatosCompartidos, cargarTodo,
    cargarInsumos, cargarConsumos, guardarReceta, reglasFormARequest,
    cargarCategoriasDisponibles, cargarTiposFlorDisponibles, cargarColoresDisponibles,
  }
})
