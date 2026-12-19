import assert from 'node:assert/strict';
const origin = process.env.BASE_URL || 'http://localhost:8080';
let cookie = '', csrf = '';
async function api(route, method='GET', data, status=200) {
  const form = data instanceof URLSearchParams;
  const headers = {cookie, 'X-CSRF-TOKEN': csrf};
  if (data && !form) headers['Content-Type']='application/json';
  const r = await fetch(origin+'/api/'+route, {
    method, headers, body: form ? data : JSON.stringify(data), redirect:'manual'
  });
  const set = r.headers.get('set-cookie');
  if(set) cookie=set.split(';')[0];
  assert.equal(r.status,status,method+' '+route+' returned '+r.status);
  return r.json().catch(()=>null);
}
const page = await fetch(origin);
assert.equal(page.status,200);
assert.match(await page.text(),/Folio Press/);
assert.equal((await api('prints')).length,6);
csrf=(await api('session')).csrf;
assert.equal((await api('cart/dusk','PUT',{quantity:2})).total,2598);
await api('cart/dusk','PUT',{quantity:11},400);
assert.equal((await api('orders','POST',undefined,201)).total,2598);
await api('orders','POST',undefined,400);
assert.equal((await api('orders')).length,1);
const account={username:'reader_'+Date.now(),password:'temporary-demo-only'};
await api('register','POST',account,201);
await api('login','POST',new URLSearchParams(account),204);
const loggedIn=await api('session');
assert.equal(loggedIn.username,account.username);
csrf=loggedIn.csrf;
assert.equal((await api('orders')).length,0);
await api('cart/fig','PUT',{quantity:1});
await api('logout','POST',undefined,204);
csrf=(await api('session')).csrf;
await api('login','POST',new URLSearchParams(account),204);
assert.equal((await api('session')).cart.total,1199);
console.log('Store smoke checks passed.');
