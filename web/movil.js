// Ubicación y copia sin conexión en la versión web (iPhone, ordenador)
(function(){
  if(location.search==='?demo'){var s=document.createElement('script');s.src='demo.js';document.body.appendChild(s)}
  var id=null;
  function ver(){
    if(location.search==='?demo')return;
    if(!navigator.geolocation){window.onNoLoc&&onNoLoc();return}
    if(id!==null)navigator.geolocation.clearWatch(id);
    id=navigator.geolocation.watchPosition(function(p){var c=p.coords;
      window.onLoc&&onLoc(c.latitude,c.longitude,c.speed||0,c.heading===null||isNaN(c.heading)?-1:c.heading)},
      function(){window.onNoLoc&&onNoLoc()},{enableHighAccuracy:true,maximumAge:10000,timeout:20000});
  }
  var n=0,t=setInterval(function(){if(window.onLoc||n++>100){clearInterval(t);ver()}},100);
  document.addEventListener('visibilitychange',function(){
    if(document.hidden){if(id!==null)navigator.geolocation.clearWatch(id);id=null}else{window.onResume&&onResume();ver()}});
  if('serviceWorker'in navigator)navigator.serviceWorker.register('sw.js');
})();
