import axios from 'axios';
export const api=axios.create({baseURL:'/api',timeout:15000});
export function token(){return sessionStorage.getItem('relay-token');}
api.interceptors.request.use(config=>{const t=token();if(t)config.headers.Authorization='Bearer '+t;return config;});
api.interceptors.response.use(r=>r,e=>{if(e.response?.status===401&&token()){sessionStorage.removeItem('relay-token');window.dispatchEvent(new Event('relay-expired'));}return Promise.reject(e);});
export const get=(url,params)=>api.get(url,{params}).then(r=>r.data);
export const post=(url,data)=>api.post(url,data).then(r=>r.data);
export const put=(url,data)=>api.put(url,data).then(r=>r.data);
export const del=(url,params)=>api.delete(url,{params}).then(r=>r.data);
export const patch=(url,data)=>api.patch(url,data).then(r=>r.data);
export function errorText(e){return e.response?.data?.message|| (e.response?.status===403?'You do not have permission.':e.response?.status===409?'This record changed. Refresh and try again.':e.message||'Something went wrong');}
export const upload=(url,file)=>{const form=new FormData();form.append('file',file);return post(url,form);};
export async function download(url,name){const r=await api.get(url,{responseType:'blob'});const obj=URL.createObjectURL(r.data);const a=document.createElement('a');a.href=obj;a.download=name;a.click();setTimeout(()=>URL.revokeObjectURL(obj),1000);}
