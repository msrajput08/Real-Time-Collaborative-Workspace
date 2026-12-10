import React,{useEffect,useRef,useState} from 'react';
export const statuses=['TODO','IN_PROGRESS','REVIEW','DONE'];
export const priorities=['LOW','MEDIUM','HIGH','URGENT'];
export const statusName={TODO:'To do',IN_PROGRESS:'In progress',REVIEW:'Review',DONE:'Done'};
export const overdue=t=>t.deadline&&t.status!=='DONE'&&t.deadline<new Date().toISOString().slice(0,10);
export function Title({eyebrow,title,description,children}){return <header className="page-title"><div><div className="eyebrow">{eyebrow}</div><h1>{title}</h1>{description&&<p>{description}</p>}</div><div className="actions">{children}</div></header>}
export function Load({resource,children}){if(resource.error)return <div className="notice error" role="alert">{resource.error} <button onClick={resource.reload}>Retry</button></div>;if(resource.loading&&resource.data==null)return <div className="empty">Loading…</div>;return children;}
export function Empty({children}){return <div className="empty">{children}</div>}
export function Field({label,children}){return <label className="field"><span>{label}</span>{children}</label>}
export function Avatar({name='?'}){return <span className="avatar" aria-hidden="true">{name.split(/\s+/).slice(0,2).map(n=>n[0]?.toUpperCase()).join('')}</span>}
export function Modal({title,close,children}){const ref=useRef(null);useEffect(()=>{const d=ref.current;d.showModal();return()=>d.close();},[]);return <dialog ref={ref} onCancel={e=>{e.preventDefault();close();}}><div className="modal-head"><h2>{title}</h2><button className="icon" aria-label="Close" onClick={close}>×</button></div>{children}</dialog>}
export function Form({children,onSubmit,label='Save'}){const [busy,setBusy]=useState(false);return <form onSubmit={async e=>{e.preventDefault();if(busy)return;setBusy(true);try{await onSubmit();}finally{setBusy(false);}}}>{children}<button className="primary" disabled={busy}>{busy?'Saving…':label}</button></form>}
export function TextComposer({placeholder='Write a message…',label='Send',onSend}){const [body,setBody]=useState(''),[busy,setBusy]=useState(false);return <form className="composer" onSubmit={async e=>{e.preventDefault();if(!body.trim()||busy)return;setBusy(true);try{if(await onSend(body.trim()))setBody('');}finally{setBusy(false);}}}><input aria-label={placeholder} placeholder={placeholder} value={body} onChange={e=>setBody(e.target.value)} maxLength={4000} required/><button className="primary" disabled={busy||!body.trim()}>{label}</button></form>}
export const time=v=>v?new Date(v).toLocaleString():'—';
