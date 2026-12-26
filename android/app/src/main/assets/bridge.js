document.getElementById('senderView')?.classList.add('nativeHud');
(() => {
  if (window.__pushNativeTelemetry) return;
  const watches = new Map(), singles = new Set();
  let id = 0, last = null;
  const geo = {
    watchPosition(ok) { const key = ++id; watches.set(key, ok); if (last) ok(last); return key; },
    clearWatch(key) { watches.delete(key); },
    getCurrentPosition(ok, fail, opts = {}) {
      if (last && Date.now() - last.timestamp <= (opts.maximumAge || 0)) return ok(last);
      const pending = {ok}; singles.add(pending);
      if (Number.isFinite(opts.timeout)) pending.timer = setTimeout(() => {
        if (singles.delete(pending) && fail) fail({code:3,message:'GPS timeout'});
      }, opts.timeout);
    }
  };
  Object.defineProperty(navigator,'geolocation',{value:geo,configurable:true});
  window.__pushNativeTelemetry = (lat,lng,acc,speed,heading,stamp,course) => {
    if (Number.isFinite(lat) && Number.isFinite(lng) && (!last || last.timestamp !== stamp)) {
      last = {coords:{latitude:lat,longitude:lng,accuracy:acc,speed,heading:course,altitude:null,altitudeAccuracy:null},timestamp:stamp};
      for (const cb of watches.values()) cb(last);
      for (const p of singles) {clearTimeout(p.timer); singles.delete(p); p.ok(last);}
    }
    if (Number.isFinite(heading)) {
      const event = new Event('deviceorientationabsolute');
      Object.assign(event,{absolute:true,alpha:(360-heading+360)%360,beta:0,gamma:0});
      window.dispatchEvent(event);
    }
    const link = document.getElementById('senderLinkState')?.textContent || '';
    const state = document.getElementById('senderStatus')?.dataset.locationState;
    return state ? link + '|' + state : link;
  };
})();