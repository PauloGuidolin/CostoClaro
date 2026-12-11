import { Alert, Box, Button, Card, Checkbox, CircularProgress, FormControlLabel, InputAdornment, MenuItem, Snackbar, TextField, Typography } from '@mui/material'
import { useEffect, useRef, useState } from 'react'
import { useSearchParams } from 'react-router-dom'
import { useAuth } from '../auth/AuthContext'
import { api, ApiError } from '../api/cliente'
import type { Empresa, Parametros } from '../api/tipos'
import Titulo from '../components/Titulo'
import RegistroCambios from '../components/RegistroCambios'

const CONDICIONES = [
  ['RESPONSABLE_INSCRIPTO', 'Responsable inscripto'],
  ['MONOTRIBUTO', 'Monotributo'],
  ['EXENTO', 'Exento'],
]

/** Historia #6: datos de la empresa y parámetros de costeo. */
export default function MiEmpresa() {
  const [params] = useSearchParams()
  const [empresa, setEmpresa] = useState<Empresa | null>(null)
  const [parametros, setParametros] = useState<Parametros | null>(null)
  const [rubros, setRubros] = useState<string[]>([])
  const [errores, setErrores] = useState<Record<string, string>>({})
  const [error, setError] = useState<string | null>(null)
  const [aviso, setAviso] = useState<string | null>(null)
  const [guardando, setGuardando] = useState(false)
  const [recargarRegistro, setRecargarRegistro] = useState(0)

  useEffect(() => {
    Promise.all([api.get<Empresa>('/empresa'), api.get<Parametros>('/empresa/parametros'), api.get<string[]>('/rubros')])
      .then(([e, p, r]) => { setEmpresa(e); setParametros(p); setRubros(r) })
      .catch((e: ApiError) => setError(e.message))
  }, [])

  if (error && !empresa) return <Alert severity="error">{error}</Alert>
  if (!empresa || !parametros) return <CircularProgress />

  const ce = (c: keyof Empresa) => (e: React.ChangeEvent<HTMLInputElement>) => setEmpresa({ ...empresa, [c]: e.target.value })
  const cp = (c: keyof Parametros) => (e: React.ChangeEvent<HTMLInputElement>) =>
    setParametros({ ...parametros, [c]: c === 'criterioProrrateo' ? e.target.value : Number(e.target.value) })

  const guardar = async () => {
    setGuardando(true); setError(null); setErrores({})
    try {
      const [e, p] = await Promise.all([
        api.put<Empresa>('/empresa', empresa),
        api.put<Parametros>('/empresa/parametros', parametros),
      ])
      setEmpresa(e); setParametros(p); setAviso('Cambios guardados'); setRecargarRegistro((n) => n + 1)
    } catch (err) {
      if (err instanceof ApiError) { setError(err.message); setErrores(err.campos) }
    } finally {
      setGuardando(false)
    }
  }

  const num = (c: keyof Parametros, etiqueta: string, sufijo: string) => (
    <TextField
      label={etiqueta} type="number" value={parametros[c]} onChange={cp(c)}
      error={!!errores[c]} helperText={errores[c] || ' '}
      slotProps={{ input: { endAdornment: <InputAdornment position="end">{sufijo}</InputAdornment> } }}
    />
  )

  return (
    <>
      <Titulo titulo="Mi empresa" subtitulo="Datos generales y parámetros de costeo"
        acciones={<Button variant="contained" onClick={guardar} disabled={guardando}>Guardar cambios</Button>} />
      {params.get('bienvenida') && (
        <Alert severity="success" sx={{ mb: 2 }}>¡Bienvenido/a a CostoClaro! Revisá los parámetros de costeo de tu empresa para empezar.</Alert>
      )}
      {error && <Alert severity="error" sx={{ mb: 2 }}>{error}</Alert>}
      <Box sx={{ display: 'grid', gap: 2, gridTemplateColumns: { xs: '1fr', md: '1fr 1fr' }, alignItems: 'start' }}>
        <Card sx={{ p: 2.5 }}>
          <Typography variant="h6" sx={{ mb: 2 }}>Datos generales</Typography>
          <TextField label="Razón social" value={empresa.razonSocial} onChange={ce('razonSocial')} helperText=" " />
          <TextField label="CUIT" value={empresa.cuit} disabled helperText="El CUIT no se puede modificar" />
          <TextField select label="Rubro" value={empresa.rubro} onChange={ce('rubro')} helperText=" " sx={{ mt: 1 }}>
            {rubros.map((r) => <MenuItem key={r} value={r}>{r}</MenuItem>)}
          </TextField>
          <TextField select label="Condición frente al IVA" value={empresa.condicionIva} onChange={ce('condicionIva')} helperText=" ">
            {CONDICIONES.map(([v, t]) => <MenuItem key={v} value={v}>{t}</MenuItem>)}
          </TextField>
          <TextField label="Domicilio" value={empresa.domicilio ?? ''} onChange={ce('domicilio')} helperText=" " />
          <TextField label="Localidad" value={empresa.localidad} onChange={ce('localidad')} helperText=" " />
          <Logo empresa={empresa} alCambiar={(e, msj) => { setEmpresa(e); setAviso(msj) }} alError={setError} />
          <FormControlLabel
            control={<Checkbox checked={empresa.participaIndicadores} onChange={(e) => setEmpresa({ ...empresa, participaIndicadores: e.target.checked })} />}
            label="Participar de los indicadores sectoriales del INTI (datos anónimos)"
          />
        </Card>
        <Card sx={{ p: 2.5 }}>
          <Typography variant="h6" sx={{ mb: 2 }}>Parámetros de costeo</Typography>
          <Box sx={{ display: 'grid', gridTemplateColumns: '1fr 1fr', columnGap: 2 }}>
            {num('precioKwh', 'Precio energía eléctrica', '$/kWh')}
            {num('precioM3Gas', 'Precio gas natural', '$/m³')}
            {num('ivaDefecto', 'IVA por defecto', '%')}
            {num('margenMinimo', 'Margen mínimo aceptable', '%')}
            {num('horasMoMes', 'Horas de mano de obra mensuales', 'h')}
            {num('diasDesactualizado', 'Precio desactualizado después de', 'días')}
          </Box>
          <TextField select label="Criterio de prorrateo de gastos fijos" value={parametros.criterioProrrateo} onChange={cp('criterioProrrateo')}>
            <MenuItem value="HORAS_MO">Por horas de mano de obra directa</MenuItem>
            <MenuItem value="UNIDADES_PRODUCIDAS">Por unidades producidas</MenuItem>
          </TextField>
        </Card>
      </Box>
      <RegistroCambios recargar={recargarRegistro} />
      <Snackbar open={!!aviso} autoHideDuration={3000} onClose={() => setAviso(null)} message={aviso} />
    </>
  )
}

/** Logo que aparece en la lista de precios y en la hoja de costos exportadas (PNG o JPG, hasta 512 KB). */
function Logo({ empresa, alCambiar, alError }: {
  empresa: Empresa; alCambiar: (e: Empresa, mensaje: string) => void; alError: (m: string) => void
}) {
  const { usuario } = useAuth()
  const esAdmin = usuario?.rol === 'ADMIN_EMPRESA'
  const [url, setUrl] = useState<string | null>(null)
  const entrada = useRef<HTMLInputElement>(null)

  useEffect(() => {
    let actual: string | null = null
    if (empresa.tieneLogo) api.imagen('/empresa/logo').then((u) => { actual = u; setUrl(u) })
    else setUrl(null)
    return () => { if (actual) URL.revokeObjectURL(actual) }
  }, [empresa])

  const subir = async (archivo: File | undefined) => {
    if (!archivo) return
    try {
      alCambiar(await api.subir<Empresa>('/empresa/logo', 'archivo', archivo), 'Logo actualizado')
    } catch (e) {
      if (e instanceof ApiError) alError(e.message)
    } finally {
      if (entrada.current) entrada.current.value = ''
    }
  }
  const quitar = async () => {
    try { alCambiar(await api.delete<Empresa>('/empresa/logo'), 'Logo quitado') } catch (e) { if (e instanceof ApiError) alError(e.message) }
  }

  return (
    <Box sx={{ display: 'flex', alignItems: 'center', gap: 2, mb: 2 }}>
      <Box sx={{ width: 96, height: 72, borderRadius: 2, border: 1, borderColor: 'divider', display: 'flex', alignItems: 'center',
        justifyContent: 'center', bgcolor: 'background.default', overflow: 'hidden', flexShrink: 0 }}>
        {url ? <img src={url} alt="Logo de la empresa" style={{ maxWidth: '100%', maxHeight: '100%' }} />
          : <Typography variant="caption" color="text.secondary">Sin logo</Typography>}
      </Box>
      <Box>
        <Typography variant="body2">Logo para los documentos exportados</Typography>
        <Typography variant="caption" color="text.secondary">PNG o JPG, hasta 512 KB</Typography>
        {esAdmin && (
          <Box sx={{ display: 'flex', gap: 1, mt: 0.5 }}>
            <Button size="small" variant="outlined" onClick={() => entrada.current?.click()}>{url ? 'Cambiar' : 'Subir logo'}</Button>
            {url && <Button size="small" color="error" onClick={quitar}>Quitar</Button>}
            <input ref={entrada} type="file" accept="image/png,image/jpeg" hidden onChange={(e) => subir(e.target.files?.[0])} />
          </Box>
        )}
      </Box>
    </Box>
  )
}
