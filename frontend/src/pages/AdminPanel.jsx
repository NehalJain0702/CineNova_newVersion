import { useState } from 'react';
import axios from 'axios';
const BASE = import.meta.env.VITE_API_URL || 'http://localhost:8080/api';
const fields = {
 movies:[['title','Movie title'],['genre','Genre'],['description','Description'],['posterURL','Poster image URL'],['status','Status (Now Showing)'],['duration','Duration (minutes)','number'],['rating','Rating','number']],
 theatres:[['name','Theatre name'],['address','Address']],
 screens:[['theatreId','Theatre ID','number'],['name','Screen name']],
 seats:[['screenId','Screen ID','number'],['seatNumber','Seat number (A1)'],['seatType','Seat type (REGULAR/PREMIUM/RECLINER)'],['price','Price','number']],
 shows:[['movieId','Movie ID','number'],['screenId','Screen ID','number'],['startTime','Start time','datetime-local'],['endTime','End time','datetime-local']]
};
export default function AdminPanel(){
 const [user,setUser]=useState('');const [password,setPassword]=useState('');const [tab,setTab]=useState('movies');const [values,setValues]=useState({});const [catalog,setCatalog]=useState(null);const [message,setMessage]=useState('');const [busy,setBusy]=useState(false);
 const config=()=>({headers:{Authorization:'Basic '+btoa(user+':'+password)}});
 async function refresh(){try{const r=await axios.get(BASE+'/admin/catalog',config());setCatalog(r.data);setMessage('Catalog refreshed');}catch(e){setMessage(e.response?.data?.message||'Could not load catalog. Check admin credentials and backend.');}}
 async function save(e){e.preventDefault();setBusy(true);setMessage('');try{
 const payload={};for(const [key,,type] of fields[tab]){const value=values[key];if(value!==undefined&&value!=='')payload[key]=type==='number'?Number(value):value;}
 const r=await axios.post(BASE+'/admin/'+tab,payload,config());setMessage('Saved successfully: '+JSON.stringify(r.data));setValues({});await refresh();
 }catch(e){setMessage(e.response?.data?.detail||e.response?.data?.message||'Save failed. Check values and backend logs.');}finally{setBusy(false);}}
 return <div className="max-w-4xl mx-auto p-6 space-y-6"><h1 className="text-3xl font-bold">CineNova Admin</h1><p>Manage real MySQL records. Add theatre → screen → seats; then add a movie and its show. Credentials are used only for requests and are not saved.</p>
 <div className="grid md:grid-cols-2 gap-3"><input className="border rounded p-3 text-black" placeholder="ADMIN_USER" value={user} onChange={e=>setUser(e.target.value)}/><input className="border rounded p-3 text-black" type="password" placeholder="ADMIN_PASSWORD" value={password} onChange={e=>setPassword(e.target.value)}/></div>
 <button className="rounded bg-blue-600 text-white px-4 py-2" onClick={refresh}>Load database catalog</button>
 <div className="flex flex-wrap gap-2">{Object.keys(fields).map(k=><button key={k} onClick={()=>{setTab(k);setValues({});setMessage('')}} className={'rounded px-4 py-2 '+(tab===k?'bg-blue-600 text-white':'bg-gray-200 text-black')}>{k}</button>)}</div>
 <form onSubmit={save} className="space-y-3"><h2 className="text-xl font-semibold">Add {tab.slice(0,-1)}</h2>{fields[tab].map(([key,label,type])=><label key={key} className="block"><span className="block mb-1">{label}</span><input className="w-full border rounded p-3 text-black" type={type||'text'} step={type==='number'?'any':undefined} value={values[key]??''} onChange={e=>setValues(v=>({...v,[key]:e.target.value}))}/></label>)}<button disabled={busy||!user||!password} className="rounded bg-green-700 text-white px-5 py-2 disabled:opacity-50">{busy?'Saving...':'Save to MySQL'}</button></form>
 {message&&<p role="status" className="p-3 border rounded">{message}</p>}
 {catalog&&<section className="space-y-3"><h2 className="text-xl font-semibold">Database records (use these IDs)</h2>{Object.entries(catalog).map(([name,items])=><div key={name}><h3 className="font-bold">{name} ({items.length})</h3><pre className="overflow-auto text-xs p-3 rounded bg-gray-100 text-black">{JSON.stringify(items,null,2)}</pre></div>)}</section>}
 </div>;
}
