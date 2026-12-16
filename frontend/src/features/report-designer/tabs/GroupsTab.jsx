'use client';
import {Box,Button,Checkbox,FormControlLabel,Paper,Radio,Stack,Typography} from '@mui/material';
import {txt,sel,check} from '../formControls.jsx';
import {api,query,formatLabel} from '../../../services/apiClient.js';
export default function GroupsTab({config,update}) {
  return (<Stack spacing={2}>{config.groups.map((g,i)=><Paper key={g.id} variant="outlined" sx={{p:2}}><Stack direction={{xs:'column',md:'row'}} spacing={1}>{txt('Group label',g.label,v=>update({groups:config.groups.map((x,j)=>j===i?{...x,label:v}:x)}))}{txt('Order',g.order,v=>update({groups:config.groups.map((x,j)=>j===i?{...x,order:Number(v)}:x)}),{type:'number'})}{sel('Columns',String(g.columns),v=>update({groups:config.groups.map((x,j)=>j===i?{...x,columns:Number(v)}:x)}),[1,2,3,4].map(n=>[String(n),String(n)]))}<Button color="error" onClick={()=>{let fields=Object.fromEntries(Object.entries(config.fields).map(([k,v])=>[k,v.groupId===g.id?{...v,groupId:null}:v]));update({groups:config.groups.filter(x=>x.id!==g.id),fields})}}>Delete</Button></Stack></Paper>)}<Button onClick={()=>update({groups:[...config.groups,{id:crypto.randomUUID(),label:'New group',order:config.groups.length*10,columns:2}]})}>Add group</Button></Stack>);
}
