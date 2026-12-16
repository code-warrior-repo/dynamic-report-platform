'use client';
import {useState,useEffect} from 'react';
import {TextField} from '@mui/material';
export default function JsonEditor({label,value,change}){const [text,T]=useState(value==null?'':JSON.stringify(value)),[bad,B]=useState(false);useEffect(()=>{T(value==null?'':JSON.stringify(value));B(false)},[JSON.stringify(value)]);return <TextField label={label} multiline value={text} error={bad} helperText={bad?'Invalid JSON; previous value retained':''} onChange={e=>{T(e.target.value);try{change(e.target.value.trim()?JSON.parse(e.target.value):null);B(false)}catch{B(true)}}}/>}
