import { createTheme, responsiveFontSizes } from '@mui/material/styles'

// Paleta de la propuesta: verde CostoClaro + ámbar de acento.
export const theme = responsiveFontSizes(createTheme({
  palette: {
    primary: { main: '#0E7C66', dark: '#0B3B33', light: '#3FA58C', contrastText: '#fff' },
    secondary: { main: '#E0A030', contrastText: '#0B3B33' },
    background: { default: '#F3F6F5', paper: '#fff' },
    text: { primary: '#1f2a28', secondary: '#56625f' },
    error: { main: '#C0392B' },
    warning: { main: '#B7791F' },
  },
  shape: { borderRadius: 8 },
  typography: {
    fontFamily: 'Inter, "Segoe UI", Roboto, Arial, sans-serif',
    h4: { fontWeight: 700, color: '#0B3B33' },
    h5: { fontWeight: 700, color: '#0B3B33' },
    h6: { fontWeight: 600, color: '#0B3B33' },
    button: { textTransform: 'none', fontWeight: 600 },
  },
  components: {
    // En pantallas chicas, el contenido ancho (tablas) se desliza de costado dentro de la tarjeta en vez de apretarse.
    MuiCard: { defaultProps: { variant: 'outlined' }, styleOverrides: { root: { overflowX: 'auto' } } },
    MuiTableCell: { styleOverrides: { root: { '@media (max-width: 899.95px)': { whiteSpace: 'nowrap' } } } },
    MuiDialog: { styleOverrides: { paper: { '@media (max-width: 599.95px)': { margin: 12, width: 'calc(100% - 24px)', maxHeight: 'calc(100% - 24px)' } } } },
    MuiTextField: { defaultProps: { size: 'small', fullWidth: true } },
    MuiButton: { defaultProps: { disableElevation: true } },
  },
}))
