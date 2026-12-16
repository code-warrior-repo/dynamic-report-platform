'use client';
import {TextField,MenuItem,Checkbox,FormControlLabel} from '@mui/material';
export const txt=(label,value,onChange,props={})=><TextField label={label} value={value??''} onChange={e=>onChange(e.target.value)} {...props}/>;export const sel=(label,value,onChange,options)=>txt(label,value,onChange,{select:true,children:options.map(([v,l])=><MenuItem key={v} value={v}>{l}</MenuItem>)});export const check=(label,value,onChange,disabled=false)=><FormControlLabel label={label} control={<Checkbox checked={!!value} disabled={disabled} onChange={e=>onChange(e.target.checked)}/>}/>;
