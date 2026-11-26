/* Marca o item do sumario conforme a rolagem e fecha o sumario no mobile ao navegar. Sem cookies, sem storage. */
(function(){
  var toc=document.querySelector('.toc');
  if(!toc)return;
  var links=[].slice.call(toc.querySelectorAll('a'));
  var map={};links.forEach(function(a){map[a.getAttribute('href').slice(1)]=a});
  var secs=[].slice.call(document.querySelectorAll('.doc section[id]'));
  if('IntersectionObserver' in window){
    var io=new IntersectionObserver(function(es){
      es.forEach(function(e){
        if(e.isIntersecting){links.forEach(function(a){a.classList.remove('on')});var a=map[e.target.id];if(a)a.classList.add('on')}
      });
    },{rootMargin:'-140px 0px -65% 0px'});
    secs.forEach(function(s){io.observe(s)});
  }
  links.forEach(function(a){a.addEventListener('click',function(){if(window.innerWidth<900)toc.removeAttribute('open')})});
  if(window.innerWidth>=900)toc.setAttribute('open','');
})();
