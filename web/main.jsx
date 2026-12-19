import React, {useState, useEffect, useRef} from 'react';
import {createRoot} from 'react-dom/client';
import './style.css';

const art = import.meta.glob('./*.jpg', {eager:true, import:'default'});
const money = value => '₹' + value.toLocaleString('en-IN');
const empty = {lines:[], total:0};

async function api(path, method='GET', data, token) {
  const form = data instanceof URLSearchParams;
  const headers = token ? {'X-CSRF-TOKEN': token} : {};
  if (data && !form) headers['Content-Type'] = 'application/json';
  const response = await fetch('/api/' + path, {
    method, headers, body: form ? data : JSON.stringify(data)
  });
  const result = await response.json().catch(() => null);
  if (!response.ok) {
    if (response.status === 401) throw Error('Check your username and password.');
    if (response.status === 403) throw Error('Session expired. Refresh this page to continue.');
    throw Error(result?.error || 'Could not complete that action. Please try again.');
  }
  return result;
}

function Frame({print}) {
  return <div className={'wall '+print.id}><div className="frame">
    <img src={art['./'+print.id+'.jpg']} alt={print.alt}/>
  </div></div>;
}

function Sheet({title,close,children}) {
  const dialog=useRef(null);
  useEffect(()=>{dialog.current.showModal();},[]);
  return <dialog ref={dialog} onCancel={e=>{e.preventDefault();close()}}
    onClick={e=>{if(e.target===dialog.current)close()}} aria-label={title}>
    <section className="sheet"><div className="row"><h2>{title}</h2>
      <button className="symbol" onClick={close} aria-label="Close">×</button></div>
      {children}</section>
  </dialog>;
}

function App() {
  const [prints,setPrints]=useState([]);
  const [session,setSession]=useState({cart:empty});
  const [category,setCategory]=useState('All prints');
  const [q,setQ]=useState('');
  const [sort,setSort]=useState('Featured');
  const [panel,setPanel]=useState('');
  const [selected,setSelected]=useState();
  const [orders,setOrders]=useState([]);
  const [receipt,setReceipt]=useState();
  const [busy,setBusy]=useState(false);
  const [error,setError]=useState('');
  const {cart,csrf,username}=session;
  const open=name=>{setError('');setPanel(name)};
  async function run(action){
    if(busy)return;
    setBusy(true);setError('');
    try { await action() } catch(e) { setError(e.message) }
    finally { setBusy(false) }
  }
  function load(){
    run(async()=>{
      const [catalog,state]=await Promise.all([api('prints'),api('session')]);
      setPrints(catalog); setSession(state);
    });
  }
  useEffect(load,[]);
  const qty=p=>cart.lines.find(l=>l.print.id===p.id)?.quantity||0;
  const count=cart.lines.reduce((a,l)=>a+l.quantity,0);
  const products=prints.filter(p=>(category==='All prints'||category===p.category)
    &&(p.title+' '+p.category).toLowerCase().includes(q.toLowerCase().trim()));
  if(sort!=='Featured') products.sort((a,b)=>(sort==='Price: low to high'?1:-1)*(a.price-b.price));
  function change(p,n,show=false){
    run(async()=>{
      const cart=await api('cart/'+p.id,'PUT',{quantity:n},csrf);
      setSession(s=>({...s,cart}));if(show)open('Bag');
    });
  }
  function checkout(){
    run(async()=>{
      const order=await api('orders','POST',undefined,csrf);
      setReceipt(order); setSession(s=>({...s,cart:empty}));open('Order confirmed');
    });
  }
  function signIn(e){
    e.preventDefault();
    const data=Object.fromEntries(new FormData(e.currentTarget));
    run(async()=>{
      if(panel==='Create account')await api('register','POST',data,csrf);
      await api('login','POST',new URLSearchParams(data),csrf);
      setSession(await api('session'));open('Account');
    });
  }
  const history=()=>run(async()=>{setOrders(await api('orders'));open('Orders')});
  const add=p=><button className="solid" disabled={busy||qty(p)>=10}
    onClick={()=>change(p,qty(p)+1,true)}>{qty(p)>=10?'Maximum in bag':'Add to bag · '+money(p.price)}</button>;
  const problem=error&&<p className="error" role="alert">{error}</p>;
  return <>
    <header><nav><a href="#" className="brand"><b>✳</b> Folio Press</a>
      <div className="navlinks">
        <button onClick={()=>open(username?'Account':'Sign in')}>{username||'Sign in'}</button>
        <button className="bag" onClick={()=>open('Bag')}>Bag <span>{count}</span></button>
      </div>
    </nav></header>
    <main>
      <div className="hero"><div className="copy">
        <h1>Art for the<br/><em>everyday.</em></h1>
        <p>Original A3 prints, inspired by Indian landscapes, botanical forms and bold colour.</p>
        <a className="solid" href="#collection">Explore prints <span>↓</span></a>
      </div><img className="scene" src={art['./horizon.jpg']} alt="A golden sun rising over rolling hills"/></div>
      <section id="collection">
        <div className="row tools"><h2>The collection</h2>
          <div className="search"><input type="search" value={q} onChange={e=>setQ(e.target.value)} placeholder="Search prints" aria-label="Search prints"/>
          <select value={sort} onChange={e=>setSort(e.target.value)} aria-label="Sort prints">
            {['Featured','Price: low to high','Price: high to low'].map(s=><option key={s}>{s}</option>)}
          </select></div>
        </div>
        <div className="filters">{['All prints','Landscape','Abstract','Botanical'].map(c=>
          <button key={c} aria-pressed={category===c} onClick={()=>setCategory(c)}>{c}</button>)}</div>
        {!panel&&problem}
        {!prints.length?(busy?<p>Loading prints…</p>:<button className="solid" onClick={load}>Retry</button>):
          products.length===0?<p>No matching prints. <button className="link" onClick={()=>{setCategory('All prints');setQ('')}}>Clear filters</button></p>:
          <div className="grid">{products.map(p=><article key={p.id}>
            <button className="card" aria-label={'View '+p.title} onClick={()=>{setSelected(p);open(p.title)}}><Frame print={p}/></button>
            <div className="row"><div><h3>{p.title}</h3><span>{money(p.price)}</span></div>
              <button className="plus" aria-label={'Add '+p.title+' to bag'} disabled={busy||qty(p)>=10} onClick={()=>change(p,qty(p)+1,true)}>+</button>
            </div></article>)}</div>}
      </section>
    </main>
    <footer><span>Folio Press · Portfolio demo by Shobhit Gupta</span><button className="link" onClick={history}>Order history</button></footer>
    {panel&&<Sheet key={panel} title={panel} close={()=>{if(!busy)open('')}}>
      {problem}
      {panel===selected?.title&&<><Frame print={selected}/><p>{selected.alt}.</p><p>A3 · 29.7 × 42 cm · Unframed</p>{add(selected)}</>}
      {panel==='Bag'&&(count===0?<><p>Your bag is empty.</p><button className="solid" onClick={()=>open('')}>Browse prints</button></>:<>
        {cart.lines.map(({print:p,quantity:n,subtotal})=><div className="line" key={p.id}>
          <img src={art['./'+p.id+'.jpg']} alt=""/><div><strong>{p.title}</strong><div className="stepper">
            <button aria-label={'Decrease '+p.title} disabled={busy} onClick={()=>change(p,n-1)}>−</button>{n}
            <button aria-label={'Increase '+p.title} disabled={busy||n>=10} onClick={()=>change(p,n+1)}>+</button></div>
            <button className="link" disabled={busy} onClick={()=>change(p,0)}>Remove</button></div>
          <strong>{money(subtotal)}</strong></div>)}
        <div className="row total"><strong>Total</strong><strong>{money(cart.total)}</strong></div>
        <p>Demo checkout only. No payment or delivery.</p>
        <button className="solid" disabled={busy} onClick={checkout}>Place demo order</button>
        <button className="link" onClick={()=>open('')}>Continue browsing</button></>)}
      {panel==='Order confirmed'&&<><p>Demo order #{receipt.id.slice(0,8)} · {money(receipt.total)}</p><p>{receipt.summary}</p>
        <button className="solid" onClick={history}>View orders</button></>}
      {panel==='Orders'&&<>{!orders.length&&<p>No demo orders in this account or session.</p>}
        {orders.map(o=><div className="order" key={o.id}><strong>#{o.id.slice(0,8)} · {money(o.total)}</strong><p>{o.summary}</p>
        <small>{new Date(o.placedAt).toLocaleString()}</small></div>)}</>}
      {panel==='Account'&&<><p>Signed in as {username}</p><button className="solid" onClick={history}>Order history</button>
        <button className="link" disabled={busy} onClick={()=>run(async()=>{await api('logout','POST',undefined,csrf);setSession(await api('session'));open('')})}>Sign out</button></>}
      {['Sign in','Create account'].includes(panel)&&<form onSubmit={signIn}>
        <p>Use a made-up username and a unique demo password. Demo data may reset.</p>
        {count>0&&<p>Signing in switches to a separate account bag. Finish your guest order first to keep it.</p>}
        <label>Username<input name="username" autoComplete="username" required pattern="[a-z0-9_]{3,24}" title="3–24 lowercase letters, numbers or underscores"/></label>
        <small>3–24 lowercase letters, numbers or underscores</small>
        <label>Password<input type="password" name="password" autoComplete={panel==='Sign in'?'current-password':'new-password'} required minLength={10} maxLength={64}/></label>
        <small>10–64 printable ASCII characters</small>
        <button className="solid" disabled={busy}>{panel}</button>
        <button type="button" className="link" onClick={()=>open(panel==='Sign in'?'Create account':'Sign in')}>{panel==='Sign in'?'Create account':'Sign in instead'}</button>
      </form>}
    </Sheet>}
  </>;
}
createRoot(document.getElementById('root')).render(<App/>);
