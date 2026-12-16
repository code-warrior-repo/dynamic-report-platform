import {AppRouterCacheProvider} from '@mui/material-nextjs/v15-appRouter';
import AuthGuard from '../features/auth/AuthGuard.jsx';
import Providers from '../theme/Providers.jsx';
export const metadata={title:'Report Platform',description:'Enterprise reporting'};
export default function RootLayout({children}){return <html lang="en"><body><AppRouterCacheProvider><Providers><AuthGuard>{children}</AuthGuard></Providers></AppRouterCacheProvider></body></html>}
