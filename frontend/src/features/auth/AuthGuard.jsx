'use client';
import {createContext,useContext,useEffect,useState} from 'react';
import {Box,Button,Stack,Alert,CircularProgress} from '@mui/material';
import {api} from '../../services/apiClient.js';
import {destination,pageKind,loginUrl} from './authRoutes.mjs';
const AuthContext=createContext(null);
export const useSession=()=>useContext(AuthContext);
export default function AuthGuard({children}) {
  const [state,setState]=useState({ready:false,user:null,error:''});
  const [attempt,retry]=useState(0);
  useEffect(()=>{
    let active=true,sequence=0;
    const kind=pageKind(window.location.pathname);
    function redirect(path){if(active)window.location.replace(path);}
    function anonymous(expired=false){
      if(kind==='login')setState({ready:true,user:null,error:''});
      else redirect(loginUrl(kind==='admin'?'/admin/':'/',expired));
    }
    async function check(){
      const current=++sequence;
      try{
        const user=await api('/api/session');
        if(!active||current!==sequence)return;
        if(!user?.username)throw Error('Invalid session response');
        if(kind==='login'){redirect(destination(new URLSearchParams(location.search).get('next')));return;}
        if(kind==='admin'&&!user.admin){redirect('/access-denied/');return;}
        setState({ready:true,user,error:''});
      }catch(e){
        if(!active||current!==sequence)return;
        if(e.status===401)anonymous();else setState({ready:false,user:null,error:'Unable to verify your session. Please retry.'});
      }
    }
    function expired(){sequence++;anonymous(true);}
    function restored(e){if(e.persisted){setState({ready:false,user:null,error:''});check();}}
    window.addEventListener('portal-session-expired',expired);
    window.addEventListener('pageshow',restored);
    check();
    return()=>{active=false;window.removeEventListener('portal-session-expired',expired);window.removeEventListener('pageshow',restored);};
  },[attempt]);
  if(state.error)return <Stack alignItems="center" spacing={2} sx={{p:6}}><Alert severity="error">{state.error}</Alert><Button onClick={()=>{setState({ready:false,user:null,error:''});retry(n=>n+1);}}>Retry</Button></Stack>;
  if(!state.ready)return <Box role="status" aria-label="Checking session" sx={{p:6,textAlign:'center'}}><CircularProgress/></Box>;
  return <AuthContext.Provider value={state.user}>{children}</AuthContext.Provider>;
}
