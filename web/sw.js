const C='surtidor-13',F=['./','index.html','movil.js','f500.ttf','f700.ttf','f800.ttf','f900.ttf','icono.png','app.webmanifest'];
self.addEventListener('install',e=>e.waitUntil(caches.open(C).then(c=>c.addAll(F)).then(()=>self.skipWaiting())));
self.addEventListener('activate',e=>e.waitUntil(caches.keys().then(k=>Promise.all(k.filter(x=>x!==C).map(x=>caches.delete(x)))).then(()=>self.clients.claim())));
self.addEventListener('fetch',e=>{
  const u=new URL(e.request.url);if(e.request.method!=='GET'||u.origin!==location.origin||/\/info\//.test(u.pathname))return; // la presentación y el APK no se guardan
  const f=u.pathname.split('/').pop(),P=new URL('precios.json',self.registration.scope).href;
  // «cache.json» = última copia guardada; «live» y «seed.json» = red
  if(f==='cache.json')e.respondWith(caches.match(P).then(r=>r||new Response('',{status:404})));
  else if(f==='live'||f==='seed.json'||f==='precios.json')e.respondWith(fetch(P,{cache:'no-cache'}).then(r=>{if(r.ok){const k=r.clone();caches.open(C).then(c=>c.put(P,k))}return r}));
  else e.respondWith(fetch(e.request.url,{cache:'no-cache',credentials:'same-origin'}).then(r=>{if(r.ok){const k=r.clone();caches.open(C).then(c=>c.put(e.request,k))}return r}).catch(()=>caches.match(e.request,{ignoreSearch:true})));
});
