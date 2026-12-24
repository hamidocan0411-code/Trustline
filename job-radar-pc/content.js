// WhatsApp Web DOM değişebilir; yalnızca ekranda yüklenmiş mesajları tarar.
const sent=new Set();
function scan(){
 const chatTitle=document.querySelector("header span[title]")?.getAttribute("title")||"WhatsApp";
 const nodes=document.querySelectorAll("#main [data-testid='msg-container'], #main .message-in, #main .message-out");
 for(const node of nodes){
  const text=(node.innerText||"").trim();if(text.length<15)continue;
  const sig=text.slice(0,500);if(sent.has(sig))continue;sent.add(sig);
  chrome.runtime.sendMessage({type:"RADAR_CANDIDATE",payload:{text,chat:chatTitle,url:location.href}});
 }
 if(sent.size>1500){const keep=[...sent].slice(-700);sent.clear();keep.forEach(x=>sent.add(x));}
}
let timer;const observer=new MutationObserver(()=>{clearTimeout(timer);timer=setTimeout(scan,500);});
observer.observe(document.documentElement,{childList:true,subtree:true});setTimeout(scan,1500);
