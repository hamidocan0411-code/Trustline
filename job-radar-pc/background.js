const DEFAULTS={enabled:true,minPrice:0,minPerKm:0,keywords:["kurye","evrak","paket","dosya","koli","acil"],excluded:[],pickupDistricts:[],deliveryDistricts:[],seen:[]};
chrome.runtime.onInstalled.addListener(async()=>{const s=await chrome.storage.local.get("settings");if(!s.settings)await chrome.storage.local.set({settings:DEFAULTS,jobs:[]});});
chrome.runtime.onMessage.addListener((msg,sender,sendResponse)=>{if(msg.type!=="RADAR_CANDIDATE")return;processCandidate(msg.payload).then(sendResponse);return true;});
async function processCandidate(p){
 const data=await chrome.storage.local.get(["settings","jobs"]);const cfg={...DEFAULTS,...(data.settings||{})};
 if(!cfg.enabled)return {accepted:false,reason:"paused"};
 const text=String(p.text||"").replace(/\s+/g," ").trim();if(text.length<15)return {accepted:false,reason:"short"};
 const low=text.toLocaleLowerCase("tr-TR");
 if(cfg.excluded.some(x=>x&&low.includes(x.toLocaleLowerCase("tr-TR"))))return {accepted:false,reason:"excluded"};
 if(cfg.keywords.length&&!cfg.keywords.some(x=>low.includes(x.toLocaleLowerCase("tr-TR"))))return {accepted:false,reason:"keyword"};
 const priceMatches=[...text.matchAll(/(?:₺|tl)\s?([\d.]+)|([\d.]+)\s?(?:₺|tl)/gi)];
 const prices=priceMatches.map(m=>Number((m[1]||m[2]).replace(/\./g,""))).filter(Number.isFinite);
 const price=prices.length?Math.max(...prices):null;
 if(price!==null&&price<Number(cfg.minPrice||0))return {accepted:false,reason:"price"};
 const key=hash(text);const seen=new Set(cfg.seen||[]);if(seen.has(key))return {accepted:false,reason:"duplicate"};
 const job={id:key,text,price,chat:p.chat||"WhatsApp sohbeti",receivedAt:Date.now(),url:p.url||"https://web.whatsapp.com/"};
 const jobs=[job,...(data.jobs||[])].slice(0,200);const nextSeen=[key,...(cfg.seen||[])].slice(0,500);
 await chrome.storage.local.set({jobs,settings:{...cfg,seen:nextSeen}});
 await chrome.notifications.create(key,{type:"basic",iconUrl:"icon.svg",title:price===null?"Yeni olası kurye işi":"Yeni iş ilanı • "+price+" TL",message:text.slice(0,180),priority:2});
 return {accepted:true,job};
}
function hash(s){let h=2166136261;for(let i=0;i<s.length;i++){h^=s.charCodeAt(i);h=Math.imul(h,16777619);}return (h>>>0).toString(16);}

chrome.notifications.onClicked.addListener(async()=>{const tabs=await chrome.tabs.query({url:"https://web.whatsapp.com/*"});if(tabs.length){await chrome.tabs.update(tabs[0].id,{active:true});if(tabs[0].windowId!==undefined)await chrome.windows.update(tabs[0].windowId,{focused:true});}else{await chrome.tabs.create({url:"https://web.whatsapp.com/"});}});
