'use client';
import {Box,Button,Checkbox,FormControlLabel,Paper,Radio,Stack,Typography} from '@mui/material';
import {txt,sel,check} from '../formControls.jsx';
import {api,query,formatLabel} from '../../../services/apiClient.js';
export default function FormatsTab({raw,config,update}) {
  return (<Stack spacing={1}><Typography>Enable supported formats and choose one default.</Typography>{raw.formats.map(fmt=><Stack key={fmt} direction="row" alignItems="center"><Typography flex={1}>{formatLabel(fmt)} · {fmt}</Typography>{check('Enabled',config.formats.includes(fmt),v=>{let next=v?[...config.formats,fmt]:config.formats.filter(x=>x!==fmt);update({formats:next,defaultFormat:next.includes(config.defaultFormat)?config.defaultFormat:next[0]})},config.formats.length===1&&config.formats.includes(fmt))}<FormControlLabel label="Default" control={<Radio checked={config.defaultFormat===fmt} disabled={!config.formats.includes(fmt)} onChange={()=>update({defaultFormat:fmt})}/>}/></Stack>)}</Stack>);
}
