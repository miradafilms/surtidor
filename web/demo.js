// Demostración de la página de presentación: la app se maneja sola, con los precios del momento
(function(){
  if(location.search!=='?demo'||matchMedia('(prefers-reduced-motion:reduce)').matches)return;
  var $=function(s){return document.querySelector(s)},rows=function(s){return document.querySelectorAll(s)},off=false,seen=true,stop=false;
  var ir=window.scrollTo.bind(window);window.scrollTo=function(a,b){if(typeof a!=='object')ir(a,b)}; // el desplazamiento lo lleva la demostración
  var d=document.createElement('div');d.style.cssText='position:fixed;left:0;top:0;width:46px;height:46px;margin:-23px 0 0 -23px;border-radius:50%;background:rgba(16,17,20,.38);border:3px solid #fff;box-shadow:0 2px 10px rgba(0,0,0,.4);z-index:9;opacity:0;pointer-events:none';document.body.appendChild(d);
  var X=300,Y=600,Z=1,O=0;function pon(){d.style.transform='translate('+X+'px,'+Y+'px) scale('+Z+')';d.style.opacity=O}
  function anda(ms,f){return new Promise(function(ok){var t=0,p=null;(function q(n){if(p!==null&&!off&&seen&&!stop)t+=Math.min(60,n-p);p=n;var k=Math.min(1,t/ms);if(f)f(k<.5?4*k*k*k:1-Math.pow(-2*k+2,3)/2);k<1?requestAnimationFrame(q):ok()})(performance.now());requestAnimationFrame(function(){})})}
  function espera(ms){return anda(ms)}
  function di(s){parent!==window&&parent.postMessage({surtidor:s},location.origin)}
  function a(x,y){var x0=X,y0=Y,o0=O;return anda(650,function(e){X=x0+(x-x0)*e;Y=y0+(y-y0)*e;O=Math.max(o0,e);pon()})}
  function centro(el){var r=el.getBoundingClientRect();return[r.left+r.width/2,r.top+r.height/2]}
  function pulsa(){return anda(130,function(e){Z=1-.28*e;pon()}).then(function(){return anda(170,function(e){Z=.72+.28*e;pon()})})}
  function toca(el,hacer){var c=centro(el);return a(c[0],c[1]).then(pulsa).then(function(){if(hacer!==false)el.click()})}
  function baja(y){var y0=pageYOffset;return anda(900,function(e){ir(0,y0+(y-y0)*e)})}
  function esconde(){return anda(300,function(e){O=1-e;pon()})}
  function km(v){var k=$('#k');k.value=v;k.dispatchEvent(new Event('input',{bubbles:true}))}
  function pasoKm(){var r=$('#k').getBoundingClientRect(),f=function(v){return r.left+12+(r.width-24)*(v-10)/140},y=r.top+r.height/2,ult=60;
    return a(f(60),y).then(function(){return anda(1500,function(e){var v=60+90*e;X=f(v);Z=.8;pon();v=Math.round(v/10)*10;if(v!==ult){ult=v;km(v)}})}).then(function(){Z=1;pon()})}
  function vuelta(){
    di('Se abre y ya ves la que más te compensa');
    return espera(2800).then(function(){di('Eliges tu carburante');return toca(rows('#fuel button')[2])}).then(function(){return espera(1900)})
    .then(function(){di('Dices cuántos kilómetros te quedan');return pasoKm()}).then(function(){return espera(1700)})
    .then(function(){di('Comparas las de tu zona');return esconde()}).then(function(){return baja($('.sheet').offsetTop-20)}).then(function(){return espera(1100)})
    .then(function(){return toca(rows('#list .row')[2])}).then(function(){return espera(350)}).then(esconde)
    .then(function(){di('Al pinchar una, ves qué carburantes tiene y cuánto pagas de más');return baja(0)}).then(function(){return espera(3000)})
    .then(function(){di('Y te lleva hasta ella');return toca($('.go'),false)}).then(function(){return espera(1700)}).then(esconde)
    .then(function(){rows('#fuel button')[0].click();km(60);di('');window.fin&&window.fin()}).then(function(){return espera(700)}).then(vuelta)}
  addEventListener('message',function(e){if(e.origin===location.origin&&e.data&&'pausa'in e.data)stop=e.data.pausa});
  if('IntersectionObserver'in window&&!window.rodaje)new IntersectionObserver(function(v){seen=v[v.length-1].isIntersecting}).observe(document.body);
  var n=setInterval(function(){if($('.fu')&&rows('#list .row').length>3){clearInterval(n);vuelta()}},150);
})();
