import { Alert, Card, CardContent } from '@mui/material'
import { useEffect, useState } from 'react'
import { api, ApiError } from '../api/cliente'
import type { Observacion } from '../api/tipos'
import ListaObservaciones from '../components/ListaObservaciones'
import Titulo from '../components/Titulo'

/** Historia #29, criterio 5: el asesor ve si cada empresa ya atendió sus observaciones. */
export default function ObservacionesAsesor() {
  const [lista, setLista] = useState<Observacion[]>([])
  const [error, setError] = useState<string | null>(null)

  useEffect(() => { api.get<Observacion[]>('/asesor/observaciones').then(setLista).catch((e: ApiError) => setError(e.message)) }, [])

  return (
    <>
      <Titulo titulo="Observaciones" subtitulo="Lo que les recomendaste a las empresas y si ya lo atendieron" />
      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}
      <Card><CardContent><ListaObservaciones lista={lista} mostrarEmpresa /></CardContent></Card>
    </>
  )
}
