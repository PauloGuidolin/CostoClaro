// Formatos argentinos para importes, números y fechas.

const PESOS = new Intl.NumberFormat('es-AR', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
const NUMERO = new Intl.NumberFormat('es-AR', { maximumFractionDigits: 6 })

/** 1234.5 → "1.234,50" */
export const pesos = (n: number | null | undefined) => (n == null || Number.isNaN(n) ? '—' : PESOS.format(n))

/** 0.001 → "0,001" */
export const numero = (n: number | null | undefined) => (n == null || Number.isNaN(n) ? '—' : NUMERO.format(n))

/** "2026-12-02" → "02/12/2026" */
export const fecha = (iso: string | null | undefined) => {
  if (!iso) return '—'
  const [a, m, d] = iso.slice(0, 10).split('-')
  return `${d}/${m}/${a}`
}

/** Fecha de hoy en formato yyyy-mm-dd (zona horaria local). */
export const hoyIso = () => {
  const h = new Date()
  return `${h.getFullYear()}-${String(h.getMonth() + 1).padStart(2, '0')}-${String(h.getDate()).padStart(2, '0')}`
}

/** Compara textos sin distinguir mayúsculas ni tildes (para búsquedas). */
export const normalizar = (s: string | null | undefined) =>
  (s ?? '').normalize('NFD').replace(/[̀-ͯ]/g, '').toLowerCase()
