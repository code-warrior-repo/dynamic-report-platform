'use client';
import {Box,Button,Checkbox,FormControlLabel,Paper,Radio,Stack,Typography} from '@mui/material';
import {txt,sel,check} from '../formControls.jsx';
import {api,query,formatLabel} from '../../../services/apiClient.js';
export default function GeneralTab({raw,config,update,groups,history,dirty,action,id}) {
  return (<Stack spacing={2}>{txt('Report name',config.name??raw.name,v=>update({name:v}))}{txt('Description',config.description??raw.description,v=>update({description:v}),{multiline:true})}{txt('Category',config.category??raw.category,v=>update({category:v}))}{sel('Catalog group',config.catalogGroupId||'',v=>update({catalogGroupId:v||null}),[['','Use category'],...groups.map(g=>[g.id,g.label])])}<Typography color="text.secondary">{raw.method} {raw.path}</Typography><Typography fontWeight={600}>Publication history</Typography>{history.map(h=><Stack key={h.version} direction="row" alignItems="center" spacing={2}><Typography flex={1}>{h.version} · {h.action} · {h.timestamp}</Typography>{h.snapshot&&<Button onClick={()=>!dirty&&confirm('Restore revision?')&&action(()=>api('/api/admin/rollback'+query(id)+'&version='+h.version,'POST'))}>Rollback</Button>}</Stack>)}</Stack>);
}
