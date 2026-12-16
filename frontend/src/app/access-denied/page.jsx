'use client';
import {Stack,Typography,Button} from '@mui/material';
import Shell from '../../components/layout/Shell.jsx';
export default function AccessDenied(){return <Shell><Stack alignItems="center" spacing={2} sx={{p:6}}><Typography component="h1" variant="h4">403 — Access Denied</Typography><Typography>You do not have permission to access this page.</Typography><Button href="/" variant="contained">Back to Report Portal</Button></Stack></Shell>}
