'use client';
import {useEffect,useState} from 'react';
import {Box,Button,Paper,Stack,TextField,Typography,Alert} from '@mui/material';
import {login,mockMode} from '../../services/apiClient.js';
import {destination} from './authRoutes.mjs';
export default function LoginPage(){
  const [name,N]=useState(''),[password,P]=useState(''),[error,E]=useState(''),[busy,B]=useState(false),[expired,X]=useState(false);
  useEffect(()=>X(new URLSearchParams(location.search).get('expired')==='1'),[]);
  async function submit(e){e.preventDefault();if(busy)return;B(true);E('');try{await login(name,password);P('');location.replace(destination(new URLSearchParams(location.search).get('next')));}catch(e){E(e.message);P('');B(false);}}
  return <Box sx={{minHeight:'100vh',display:'flex',flexDirection:'column'}}><Box component="header" sx={{bgcolor:'#14243c',color:'white',p:2}}><Typography variant="h6" sx={{width:'80%',mx:'auto'}}>▥ Report Platform</Typography></Box><Box component="main" sx={{flex:1,display:'grid',placeItems:'center',p:3}}><Paper sx={{p:4,width:'100%',maxWidth:400,border:'1px solid #e2e8f0'}}><Stack component="form" spacing={2} onSubmit={submit}><Typography component="h1" variant="h4" fontWeight={700}>Welcome back</Typography><Typography color="text.secondary">Sign in to access Report Platform</Typography>{expired&&<Alert severity="warning">Session expired. Sign in again.</Alert>}{error&&<Alert severity="error">{error}</Alert>}<TextField label="Username" autoComplete="username" required value={name} onChange={e=>N(e.target.value)} disabled={busy}/><TextField label="Password" type="password" autoComplete="current-password" required value={password} onChange={e=>P(e.target.value)} disabled={busy}/><Button type="submit" variant="contained" disabled={busy}>{busy?'Signing in…':'Sign in'}</Button>{mockMode&&<Typography variant="caption">Mock accounts: admin / admin-demo or reporter / user-demo</Typography>}</Stack></Paper></Box><Box component="footer" sx={{bgcolor:'#14243c',color:'white',p:2}}><Typography variant="caption">Report Platform · V4.24</Typography></Box></Box>;
}
