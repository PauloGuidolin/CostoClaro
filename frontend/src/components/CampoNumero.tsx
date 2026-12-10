import { TextField, type TextFieldProps } from '@mui/material'
import { useEffect, useState } from 'react'

type Props = Omit<TextFieldProps, 'value' | 'onChange' | 'type'> & {
  value: number | null | undefined
  onChange: (valor: number | null) => void
}

const aTexto = (v: number | null | undefined) => (v == null ? '' : String(v).replace('.', ','))
const aNumero = (s: string) => {
  // Con coma, los puntos son separadores de miles ("1.250,5"); sin coma, el punto es decimal ("0.5")
  const limpio = s.includes(',') ? s.trim().replace(/\./g, '').replace(',', '.') : s.trim()
  if (!limpio) return null
  const n = Number(limpio)
  return Number.isFinite(n) ? n : null
}

/**
 * Campo numérico que acepta coma decimal ("0,5") y conserva lo que se está escribiendo (por ejemplo "12,")
 * mientras avisa al padre el valor numérico.
 */
export default function CampoNumero({ value, onChange, ...resto }: Props) {
  const [texto, setTexto] = useState(aTexto(value))

  useEffect(() => {
    // Sincroniza solo si el valor externo cambió de verdad (no mientras se escribe "12,")
    if (aNumero(texto) !== (value ?? null)) setTexto(aTexto(value))
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, [value])

  return (
    <TextField
      {...resto}
      value={texto}
      onChange={(e) => {
        const s = e.target.value.replace(/[^\d.,-]/g, '')
        setTexto(s)
        onChange(aNumero(s))
      }}
      slotProps={{ ...resto.slotProps, htmlInput: { inputMode: 'decimal', ...(resto.slotProps?.htmlInput as object) } }}
    />
  )
}
