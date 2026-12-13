'use client';
import {ThemeProvider,createTheme,CssBaseline} from '@mui/material';
const theme=createTheme({palette:{primary:{main:'#4f46e5'},secondary:{main:'#0d9488'},background:{default:'#f1f5f9',paper:'#fff'},text:{primary:'#1e293b'},success:{main:'#15803d'}},shape:{borderRadius:8},typography:{fontFamily:'Arial,sans-serif',button:{textTransform:'none'}},components:{MuiPaper:{defaultProps:{elevation:0}},MuiTextField:{defaultProps:{size:'small',fullWidth:true}},MuiButton:{defaultProps:{disableElevation:true}}}});
export default function Providers({children}){return <ThemeProvider theme={theme}><CssBaseline/>{children}</ThemeProvider>}
