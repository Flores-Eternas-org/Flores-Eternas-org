export function redondearPrecio(valor: number | null | undefined): number {
  const numero = Number(valor)
  return Number.isFinite(numero) ? Math.round(numero) : 0
}

export function formatoPrecio(valor: number | null | undefined): string {
  return new Intl.NumberFormat('es-CO', { minimumFractionDigits: 0, maximumFractionDigits: 0 }).format(redondearPrecio(valor))
}

export function sanitizar(texto: string, maxLength: number = 200): string {
  return texto.trim().slice(0, maxLength)
}
