export function parseCantidad(valor: string | number | null | undefined): number | null {
  if (valor === null || valor === undefined) return null
  if (typeof valor === 'number') return Number.isFinite(valor) ? valor : null

  const texto = valor.trim().replace(',', '.')
  if (!texto) return null

  const fraccion = texto.match(/^(\d+(?:\.\d+)?)\s*\/\s*(\d+(?:\.\d+)?)$/)
  if (fraccion) {
    const numerador = Number(fraccion[1])
    const denominador = Number(fraccion[2])
    if (!Number.isFinite(numerador) || !Number.isFinite(denominador) || denominador === 0) {
      return null
    }
    return Math.round((numerador / denominador) * 1000) / 1000
  }

  const numero = Number(texto)
  return Number.isFinite(numero) ? numero : null
}

export function formatearCantidad(valor: number | null | undefined): string {
  if (valor === null || valor === undefined || !Number.isFinite(valor)) return ''
  return new Intl.NumberFormat('es-CO', { maximumFractionDigits: 3 }).format(valor)
}
