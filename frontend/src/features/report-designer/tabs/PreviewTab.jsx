'use client';
import {Box,Button,Checkbox,FormControlLabel,Paper,Radio,Stack,Typography} from '@mui/material';
import {txt,sel,check} from '../formControls.jsx';
import {api,query,formatLabel} from '../../../services/apiClient.js';
import Fields,{validate} from '../../../renderers/Fields.jsx';
export default function PreviewTab({effective,values,onChange,config,setError,setMessage}) {
  return (<Stack spacing={2}><Fields report={effective} values={values} onChange={onChange} preview/><Typography>Default download: {formatLabel(config.defaultFormat)}</Typography><Button onClick={()=>{let err=validate(effective,values);setError(err);if(!err)setMessage('Preview values valid')}}>Validate preview</Button></Stack>);
}
