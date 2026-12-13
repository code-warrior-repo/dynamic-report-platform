import {AppRouterCacheProvider} from '@mui/material-nextjs/v15-appRouter';
import Providers from '../theme/Providers';
export const metadata={title:'Report Platform',description:'Enterprise reporting'};
export default function RootLayout({children}){return <html lang="en"><body><AppRouterCacheProvider><Providers>{children}</Providers></AppRouterCacheProvider></body></html>}
