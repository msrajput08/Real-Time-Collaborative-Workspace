import React,{createContext,useContext,useEffect,useState,useCallback,useRef} from 'react';
import {Client} from '@stomp/stompjs';import {get,post,token,errorText} from './api';
const Ctx=createContext(null);
export function Provider({children}){
 const [user,setUser]=useState(null),[ready,setReady]=useState(false),[spaces,setSpaces]=useState([]),[unread,setUnread]=useState(0),[seq,setSeq]=useState(0),[connection,setConnection]=useState('offline'),[toast,setToast]=useState('');
 const notify=useCallback(message=>setToast(message),[]),refresh=useCallback(()=>setSeq(s=>s+1),[]);
 useEffect(()=>{if(!toast)return;const t=setTimeout(()=>setToast(''),4500);return()=>clearTimeout(t);},[toast]);
 useEffect(()=>{const expire=()=>{setUser(null);setSpaces([]);setUnread(0);};window.addEventListener('relay-expired',expire);
  if(token())get('/profile').then(setUser).catch(()=>{}).finally(()=>setReady(true));else setReady(true);
  return()=>window.removeEventListener('relay-expired',expire);
 },[]);
 const login=useCallback(session=>{sessionStorage.setItem('relay-token',session.token);setUser(session.user);refresh();},[refresh]);
 const logout=useCallback(async()=>{try{await post('/auth/logout');}catch{}finally{sessionStorage.removeItem('relay-token');setUser(null);setSpaces([]);setUnread(0);}},[]);
 useEffect(()=>{if(!user)return;let live=true;Promise.all([get('/workspaces'),get('/notifications/unread')]).then(([s,n])=>{if(live){setSpaces(s);setUnread(n.count);}}).catch(e=>{if(live)notify(errorText(e));});return()=>{live=false;};},[user,seq,notify]);
 const key=spaces.map(s=>s.id).sort((a,b)=>a-b).join(',');
 const uid=user?.id, authToken=token();
 useEffect(()=>{
  if(!uid||!authToken){setConnection('offline');return;}
  let active=true;let pending=null;const seen=new Set();const onMessage=msg=>{try{const e=JSON.parse(msg.body);if(seen.has(e.eventId))return;seen.add(e.eventId);if(seen.size>500)seen.delete(seen.values().next().value);if(pending===null)pending=setTimeout(()=>{pending=null;if(active)refresh();},40);}catch{}};
  const client=new Client({brokerURL:(location.protocol==='https:'?'wss:':'ws:')+'//'+location.host+'/ws',connectHeaders:{Authorization:'Bearer '+authToken},reconnectDelay:3000,heartbeatIncoming:10000,heartbeatOutgoing:10000,
   onConnect:()=>{if(!active)return;setConnection('live');client.subscribe('/user/queue/notifications',onMessage);key.split(',').filter(Boolean).forEach(id=>client.subscribe('/topic/workspaces/'+id,onMessage));refresh();},
   onWebSocketClose:()=>{if(active)setConnection('reconnecting');},onStompError:()=>{if(active)setConnection('reconnecting');}});
  setConnection('connecting');client.activate();return()=>{active=false;if(pending!==null)clearTimeout(pending);client.deactivate();};
 },[uid,authToken,key,refresh]);
 return <Ctx.Provider value={{user,ready,spaces,unread,seq,connection,toast,notify,refresh,login,logout,setUser}}>{children}</Ctx.Provider>;
}
export const useApp=()=>useContext(Ctx);
export function useData(url,initial=null,live=true){
 const {seq}=useApp(),[data,setData]=useState(initial),[error,setError]=useState(''),[loading,setLoading]=useState(true);const serial=useRef(0);
 const reload=useCallback(async()=>{if(!url)return;const n=++serial.current;try{const d=await get(url);if(n===serial.current){setData(d);setError('');}return d;}catch(e){if(n===serial.current)setError(errorText(e));}finally{if(n===serial.current)setLoading(false);}},[url]);
 useEffect(()=>{setData(initial);setError('');setLoading(true);reload();return()=>{serial.current++;};},[url,reload]);
 useEffect(()=>{if(live)reload();},[seq,live,reload]);
 return {data,error,loading,reload,setData};
}
export async function action(fn,app,message='Saved'){try{const result=await fn();app.refresh();if(message)app.notify(message);return {ok:true,result};}catch(e){app.notify(errorText(e));app.refresh();return {ok:false};}}
