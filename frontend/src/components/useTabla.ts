import { useMemo, useState } from 'react'

export type Direccion = 'asc' | 'desc'

/**
 * Ordenamiento por columna y paginación del lado del cliente (historia #8, criterios 1 y 4).
 * `valores` indica, para cada columna ordenable, qué valor de la fila se compara.
 */
export function useTabla<T, C extends string>(filas: T[], valores: Record<C, (f: T) => string | number | boolean | null>, inicial: C, porPagina = 10) {
  const [orden, setOrden] = useState<C>(inicial)
  const [direccion, setDireccion] = useState<Direccion>('asc')
  const [pagina, setPagina] = useState(0)

  const ordenadas = useMemo(() => {
    const obtener = valores[orden]
    const copia = [...filas]
    copia.sort((a, b) => {
      const va = obtener(a), vb = obtener(b)
      let r: number
      if (va == null) r = 1
      else if (vb == null) r = -1
      else if (typeof va === 'string' && typeof vb === 'string') r = va.localeCompare(vb, 'es', { sensitivity: 'base' })
      else r = Number(va) - Number(vb)
      return direccion === 'asc' ? r : -r
    })
    return copia
    // valores es un objeto literal estable en la práctica; se ordena cuando cambian filas, columna o dirección
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [filas, orden, direccion])

  const paginaSegura = Math.min(pagina, Math.max(0, Math.ceil(ordenadas.length / porPagina) - 1))

  return {
    ordenadas,
    visibles: ordenadas.slice(paginaSegura * porPagina, (paginaSegura + 1) * porPagina),
    orden,
    direccion,
    pagina: paginaSegura,
    porPagina,
    ordenarPor: (c: C) => {
      if (c === orden) setDireccion(direccion === 'asc' ? 'desc' : 'asc')
      else { setOrden(c); setDireccion('asc') }
    },
    setPagina,
  }
}
