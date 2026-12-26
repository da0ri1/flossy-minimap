// Offline checks run the actual tracking functions from the shipped HTML.
const fs = require('node:fs');
const path = require('node:path');
const assert = require('node:assert/strict');
const html = fs.readFileSync(path.join(__dirname, '../web/index.html'), 'utf8');
const source = [...html.matchAll(/<script>([\s\S]*?)<\/script>/g)].map(m => m[1]).join('\n');
assert.ok(source.length > 1000);
new Function(source);
function extract(name) {
  const first = source.indexOf('function ' + name + '(');
  assert.ok(first >= 0, name);
  let depth = 0;
  for (let i = source.indexOf('{',first); i < source.length; ++i) {
    if (source[i] === '{') depth++;
    if (source[i] === '}' && --depth === 0) return source.slice(first, i + 1);
  }
  throw Error(name);
}
const names = ['tracker','compass','course','acceptFix','headingFor','shortestAngleDelta','advanceCamera','poiDistance','gridPoint','newRoom'];
const check = (v, label) => assert.ok(v,label);
const run = new Function('check','byId',names.map(extract).join('\n') + '\n' + `let renderLat=0,renderLng=0,targetLat=0,targetLng=0,renderHeading=0,targetHeading=0,renderZoom=17,targetZoom=17,motion=tracker();

const t=tracker(),fix=(stamp,lat,speed,accuracy,course)=>acceptFix(t,{stamp,lat,lng:-118,speed,accuracy,course},stamp);
fix(1000,34,0,5,null);
for(let i=1;i<=30;i++)fix(1000+i*100,34+Math.sin(i)*.00001,0,i%2?65:6,null);
check(t.fix.lat===34 && t.locked,'indoor');
fix(5000,34.000015,1.6,5,90);for(let i=0;i<20;i++){compass(t,i%2?270:5,5000+i*30);check(headingFor(t,5000+i*30)===90,'course')}
fix(8000,34.00015,5,5,null);check(headingFor(t,8000)===0,'running bearing');
fix(9000,34.000151,0,5,null);check(t.locked && t.fix.lat===34.00015,'stop');
const u=tracker();compass(u,0,0);check(!compass(u,170,30),'spike');compass(u,2,60);check(u.angle===0,'noise');
for(let i=1;i<=36;i++)compass(u,(i*10)%360,60+i*33);
check(u.angle===0,'full turn');
const turns=[30,60,120].map(hz=>{renderHeading=355;targetHeading=5;let arc=0;for(let i=0;i<hz;i++){const old=renderHeading;advanceCamera(1/hz);arc+=Math.abs(shortestAngleDelta(old,renderHeading));}check(arc>9.9&&arc<=10.001,'wrap');return arc});
check(newRoom()!==newRoom(),'unique rooms');check(gridPoint(34.12345,-118)[0]!==34.12345,'grid');return turns;
`);
console.log('Tracking checks passed. Degrees traveled at 30/60/120 Hz:',run(check,()=>({value:35})));
