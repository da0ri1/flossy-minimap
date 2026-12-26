// Real browser smoke test of the local synthetic sender/overlay integration.
const {spawn,spawnSync}=require('node:child_process'),http=require('node:http'),fs=require('node:fs'),os=require('node:os'),path=require('node:path'),assert=require('node:assert/strict');
const browser=process.env.BROWSER_PATH||(process.platform==='win32'?path.join(process.env['ProgramFiles(x86)']||'C:/Program Files (x86)','Microsoft/Edge/Application/msedge.exe'):'chromium');
const version=spawnSync(browser,['--version'],{encoding:'utf8',timeout:5000});
if(version.error||version.status!==0){console.error('Browser unavailable: set BROWSER_PATH to a working Chrome, Edge or Chromium executable.');process.exit(1)}
const html=fs.readFileSync(path.join(__dirname,'../web/index.html'));
const server=http.createServer((req,res)=>{res.setHeader('Content-Type','text/html');res.end(html)});
const profile=fs.mkdtempSync(path.join(os.tmpdir(),'flossy-preview-'));
const sleep=ms=>new Promise(r=>setTimeout(r,ms));
let proc, sockets=[];
async function until(fn,description,timeout=10000){
 const end=Date.now()+timeout;
 do{try{const v=await fn();if(v)return v}catch{}await sleep(100)}while(Date.now()<end);
 throw Error('Timed out: '+description);
}
async function connect(url){
 const ws=new WebSocket(url);sockets.push(ws);
 await new Promise((resolve,reject)=>{ws.onopen=resolve;ws.onerror=reject});
 let i=0;const pending=new Map();
 ws.onmessage=e=>{const m=JSON.parse(e.data);if(pending.has(m.id)){const q=pending.get(m.id);pending.delete(m.id);m.error?q.reject(Error(m.error.message)):q.resolve(m.result)}};
 return (method,params={})=>new Promise((resolve,reject)=>{const id=++i;pending.set(id,{resolve,reject});ws.send(JSON.stringify({id,method,params}));setTimeout(()=>{if(pending.delete(id))reject(Error('CDP timeout: '+method))},5000).unref()});
}
(async()=>{
 await new Promise(r=>server.listen(0,'127.0.0.1',r));
 const origin='http://127.0.0.1:'+server.address().port;
 proc=spawn(browser,['--headless=new','--disable-sync','--no-first-run','--no-default-browser-check','--disable-extensions','--disable-background-timer-throttling','--disable-renderer-backgrounding','--remote-debugging-port=0','--user-data-dir='+profile,'--host-resolver-rules=MAP * ~NOTFOUND, EXCLUDE localhost','about:blank'],{stdio:'ignore'});
 const port=await until(()=>fs.readFileSync(path.join(profile,'DevToolsActivePort'),'utf8').split('\n')[0],'browser launch');
 const room='1234567890abcdef1234567890abcdef';
 async function page(mode){
  const tab=await(await fetch('http://127.0.0.1:'+port+'/json/new?about:blank',{method:'PUT'})).json();
  const call=await connect(tab.webSocketDebuggerUrl);await call('Page.enable');await call('Runtime.enable');
  await call('Page.addScriptToEvaluateOnNewDocument',{source:"Object.defineProperty(navigator,'onLine',{get:()=>false});Object.defineProperty(navigator,'geolocation',{get(){throw Error('Unexpected geolocation access')}});"});
  await call('Page.navigate',{url:origin+'/?mode='+mode+'#room='+room});
  const ev=async expression=>{const r=await call('Runtime.evaluate',{expression,returnByValue:true,awaitPromise:true});if(r.exceptionDetails)throw Error(r.exceptionDetails.exception?.description||'JS error');return r.result.value};
  await until(()=>ev("document.readyState==='complete' && typeof currentRoomId!=='undefined'"),mode+' load');
  return ev;
 }
 const overlay=await page('overlay'),sender=await page('sender');
 await sender("document.getElementById('btnToggleSender').click()");
 await until(()=>overlay("document.getElementById('obsLinkBadge').textContent==='SIMULATED · PREVIEW'"),'fixture received');
 await sender("document.getElementById('btnToggleSender').click()");
 await until(()=>overlay("document.getElementById('obsLinkBadge').textContent.includes('PRIVATE')"),'preview hidden');
 assert.ok(await sender("document.getElementById('senderStatus').textContent.includes('stopped')"));
 console.log('Browser smoke test passed: local synthetic pairing and stop/hide.');
})().catch(e=>{console.error(e);process.exitCode=1}).finally(()=>{for(const ws of sockets)ws.close();proc?.kill();server.close();setTimeout(()=>fs.rmSync(profile,{recursive:true,force:true,maxRetries:3,retryDelay:300}),1000).unref()});
