// Unit + mocked transport integration; no location, network, or real browser needed.
const fs=require('node:fs'),path=require('node:path'),assert=require('node:assert/strict'),vm=require('node:vm');
const html=fs.readFileSync(path.join(__dirname,'../web/index.html'),'utf8');
const source=[...html.matchAll(/<script>([\s\S]*?)<\/script>/g)].map(m=>m[1]).join('\n');
new Function(source);
function extract(name){
 const i=source.indexOf('function '+name+'(');assert.ok(i>=0,name);
 let depth=0;for(let j=source.indexOf('{',i);j<source.length;j++){
  if(source[j]==='{')depth++;
  if(source[j]==='}'&&!--depth)return source.slice(i,j+1);
 }throw Error(name);
}
const code=['validRoom','previewMessage','decodePreview','acceptPreview','initSenderMode'].map(extract).join('\n');
const events=[],packets=[],sent=[],elements=new Map();
const byId=id=>{if(!elements.has(id))elements.set(id,{value:'',textContent:'',classList:{add(){},remove(){}},addEventListener(n,f){this[n]=f}});return elements.get(id)};
let tick,hidden=false;
const room='1234567890abcdef1234567890abcdef';
const ctx=vm.createContext({Date,Math,performance,byId,localPrivacy:{panic:false},window:{addEventListener(){}},location:{protocol:'file:'},localChannel:{postMessage(m){sent.push(m)}},setInterval(fn){tick=fn;return 1},clearInterval(){tick=null},ingestIncomingTelemetry(p,s){packets.push({p,s})}});
vm.runInContext('let lastPreviewAt=-Infinity,previewOnline=false,testing=false,currentRoomId="'+room+'",sendPrivacy=()=>{};'+code,ctx);
const run=s=>vm.runInContext(s,ctx);
assert.equal(run('validRoom("test")'),false);assert.equal(run('validRoom(currentRoomId)'),true);
assert.equal(run('decodePreview({lat:34,lng:-117})'),null);
assert.equal(run('decodePreview({...previewMessage(0),lat:1})'),null);
for(const v of ['-1','720','1.25','NaN','Infinity','"0"'])assert.equal(run('decodePreview(previewMessage('+v+'))'),null);
assert.equal(run('decodePreview(previewMessage(0,true)).private'),true);
for(let n=0;n<720;n++){const p=run('decodePreview(previewMessage('+n+'))');assert.ok(Math.abs(p.lat-34.0458)<.001&&Math.abs(p.lng+118.2518)<.002);}
run('initSenderMode()');byId('btnToggleSender').click();
assert.equal(sent.length,1);assert.equal(sent[0].preview.step,0);assert.equal(sent[0].room,room);
tick();assert.equal(sent[1].preview.step,1);
ctx.message=sent[1].preview;assert.equal(run('acceptPreview(message,1000)'),true);
assert.equal(run('acceptPreview(message,1050)'),false);
assert.equal(packets[0].s,true);assert.ok(Number.isFinite(packets[0].p.lat));
byId('btnToggleSender').click();assert.equal(sent.at(-1).preview.hidden,true);assert.equal(tick,null);
ctx.message=sent.at(-1).preview;assert.equal(run('acceptPreview(message,1060)'),true);assert.equal(packets.at(-1).p.private,true);
for(const forbidden of ['navigator.geolocation','api.open-meteo.com/v1','router.project-osrm.org/route','nominatim.openstreetmap.org/search','fr_home_zone','fr_flossy_room_id'])assert.ok(!source.includes(forbidden),forbidden);
assert.ok(html.includes('name="referrer" content="no-referrer"'));
const manifest=fs.readFileSync(path.join(__dirname,'../android/app/src/main/AndroidManifest.xml'),'utf8');
assert.ok(!manifest.includes('ACCESS_FINE_LOCATION')&&!manifest.includes('ACCESS_BACKGROUND_LOCATION'));
assert.ok(manifest.includes('android:name=".GpsBridgeService" android:enabled="false"'));
console.log('Preview protocol, invalid packets, mock sender/receiver, rate limit, stop/hide, GPS exclusion, Android disable checks passed.');
