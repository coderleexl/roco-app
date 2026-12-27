const {test}=require('node:test');
const assert=require('node:assert/strict');
const fs=require('node:fs');
const vm=require('node:vm');
const source=fs.readFileSync(require.resolve('../app/src/main/assets/compatibility/game-control.js'),'utf8');
function install({origin='https://web2.17roco.qq.com',movie='https://res.17roco.qq.com/main.swf',reload=()=>Promise.resolve(),ready=2,viewWorks=true,child=false,path='/',mainiframe=null,setTimeoutFn=null}={}) {
  const sent=[],events={};let receiver,disconnect,interval,cleared=0,closed=0,calls=0,connections=0;
  const config={url:movie};
  Object.defineProperty(config,'parameters',{get(){throw Error('must not read authentication');}});
  const api={readyState:ready,loadedConfig:config,reload(...args){assert.equal(args.length,0);calls++;return reload();}};
  const player={wrappedJSObject:{ruffle:()=>api}};
  const port={postMessage:m=>sent.push(m),onMessage:{addListener:f=>receiver=f},onDisconnect:{addListener:f=>disconnect=f},disconnect(){closed++;}};
  const window={location:{origin,pathname:path,reload(){throw Error('document reload forbidden');}},setInterval(f){interval=f;return 7;},clearInterval(id){assert.equal(id,7);cleared++;},addEventListener:(type,f)=>events[type]=f};
  if (setTimeoutFn) window.setTimeout = setTimeoutFn;
  window.top=child?{}:window;
  const document={baseURI:origin+'/',querySelectorAll:()=>[player],getElementById:id=>id==='mainiframe'?mainiframe:null};
  const browser={runtime:{connectNative(name){assert.equal(name,'time_casket_game_control');connections++;return port;}}};
  let viewCalls=0,exits=0;
  const createTimeCasketGameView=()=>({enterGame:()=>{viewCalls++;return viewWorks&&(origin==='https://17roco.qq.com'||api.readyState===2);},exit:()=>exits++});
  vm.runInNewContext(source,{window,document,browser,URL,Promise,createTimeCasketGameView});
  return {window,sent,api,request:(message={kind:'reload'})=>receiver(message),events,tick:()=>interval(),disconnect:()=>disconnect(),get calls(){return calls;},get connections(){return connections;},get cleared(){return cleared;},get closed(){return closed;},get viewCalls(){return viewCalls;},get exits(){return exits;}};
}
test('refresh invokes only ready main Ruffle API without exporting parameters or navigating',async()=>{
  const env=install();assert.equal(env.sent[0].ready,true);
  env.request();await Promise.resolve();
  assert.equal(env.calls,1);assert.equal(env.sent.at(-1).kind,'reloaded');
  assert(!JSON.stringify(env.sent).includes('url'));
  env.events.pagehide();assert.equal(env.closed,1);assert.equal(env.cleared,1);
});
test('manual reload gives Ruffle the last validated quality even if it arrived before main was ready',async()=>{
  const env=install({ready:0});
  env.api.config={quality:'medium'};
  const loaded=env.api.loadedConfig;
  loaded.quality='high';
  loaded.preferredRenderer='wgpu-webgl';
  env.request({kind:'perf',quality:'low',dprCap:1,diagnostics:false});
  env.api.readyState=2;
  env.tick();
  env.request({kind:'perf',quality:'invalid'});
  assert.equal(env.calls,0);
  assert.equal(loaded.quality,'high');
  const applied=[];
  const reload=env.api.reload;
  env.api.reload=(...args)=>{
    // Ruffle 0.7.1 reload calls load(loadedConfig), whose options take priority.
    applied.push({...env.api.config,...env.api.loadedConfig}.quality);
    return reload(...args);
  };
  env.request();await Promise.resolve();
  assert.deepEqual(applied,['low']);
  assert.equal(env.api.loadedConfig,loaded);
  assert.equal(loaded.preferredRenderer,'wgpu-webgl');
  env.request({kind:'perf',quality:'high'});
  env.request();await Promise.resolve();
  assert.deepEqual(applied,['low','high']);
  assert.equal(env.calls,2);
  assert(!JSON.stringify(env.sent).includes('parameters'));
});
test('reload keeps the movie quality without a valid preference and fails safely for immutable options',async()=>{
  const env=install();
  env.api.loadedConfig.quality='high';
  env.request({kind:'perf',quality:'unknown'});
  env.request();await Promise.resolve();
  assert.equal(env.api.loadedConfig.quality,'high');
  Object.freeze(env.api.loadedConfig);
  env.request({kind:'perf',quality:'low'});
  env.request();await Promise.resolve();
  assert.equal(env.calls,1);
  assert.equal(env.sent.at(-1).kind,'reload-failed');
  env.request({kind:'perf',quality:'high'});
  env.request();await Promise.resolve();
  assert.equal(env.calls,2);
  assert.equal(env.sent.at(-1).kind,'reloaded');
});
test('native phase telemetry sends validated counters once and never arbitrary fields',()=>{
  const env=install();env.window.__timeCasketEngineSignals={traceAttached:1,configsLoaded:2,loginInitialized:'SECRET',directoryRequests:1001,traceErrors:0,ioErrors:2,httpErrors:1,missingSocketProxy:0,
    scriptErrors:3,unsupportedFeatures:4,nullObjectErrors:1,undefinedAccessErrors:2,streamErrors:-1,fontWarnings:'SECRET',bitmapDrawErrors:1,cookie:'SECRET'};
  env.window.__timeCasketHttpState={httpBridgeAttempt:3,httpBridgeComplete:2,httpBridgeFailed:-1,httpBridgeUnavailable:'SECRET',
    httpBridgeProbeAttempt:4,httpBridgeProbeAccepted:2,httpBridgeProbeRejected:1,httpBridgeProbeFailed:1,httpBridgeProbeLimited:0,httpBridgeHttpErrors:1,url:'SECRET'};
  env.tick();const signal=env.sent.at(-1);assert.equal(signal.kind,'signals');
  assert.deepEqual(Object.keys(signal.values).sort(),['bitmapDrawErrors','configsLoaded','httpBridgeAttempt','httpBridgeComplete','httpBridgeHttpErrors',
    'httpBridgeProbeAccepted','httpBridgeProbeAttempt','httpBridgeProbeFailed','httpBridgeProbeLimited','httpBridgeProbeRejected',
    'httpErrors','ioErrors','missingSocketProxy','nullObjectErrors','scriptErrors','traceAttached','traceErrors','undefinedAccessErrors','unsupportedFeatures']);
  assert(!JSON.stringify(signal).includes('SECRET'));
  const before=env.sent.length;env.tick();assert.equal(env.sent.length,before);
});
test('other origins, movies and unready players cannot become refresh targets',()=>{
  const foreign=install({origin:'https://evil.example'});assert.equal(foreign.connections,0);
  for(const options of [{movie:'https://evil.example/main.swf'},{movie:'https://res.17roco.qq.com/preloader.swf'},{ready:0}]) {
    const env=install(options);assert.equal(env.sent[0].ready,false);env.request();assert.equal(env.calls,0);assert.equal(env.sent.at(-1).kind,'reload-unavailable');
  }
});
test('pending reload is not duplicated and failures allow another request',async()=>{
  let reject;const env=install({reload:()=>new Promise((_,r)=>reject=r)});
  env.request();env.request();assert.equal(env.calls,1);
  reject(Error('SECRET'));await Promise.resolve();assert.equal(env.sent.at(-1).kind,'reload-failed');
  env.request();assert.equal(env.calls,2);assert(!JSON.stringify(env.sent).includes('SECRET'));
  env.disconnect();assert.equal(env.cleared,1);
});

test('standalone game view waits for the main movie and restores presentation without reloading',()=>{
  const env=install({ready:0});env.request({kind:'game-view',enabled:true});assert.equal(env.viewCalls,1);
  env.api.readyState=2;env.tick();assert.equal(env.viewCalls,2);
  assert(env.sent.some(m=>m.kind==='game-view-state'&&m.enabled===true));
  env.request({kind:'game-view',enabled:false});assert.equal(env.sent.at(-1).enabled,false);
  assert.equal(env.calls,0);assert(env.exits>0);
  assert(!JSON.stringify(env.sent).includes('parameters'));
});

test('homepage presents the game/login window before main is ready and cannot reload its preloader',()=>{
  const env=install({origin:'https://17roco.qq.com',movie:'https://res.17roco.qq.com/preloader.swf'});
  assert.equal(env.sent[0].ready,false);
  env.request({kind:'game-view',enabled:true});
  assert(env.sent.some(m=>m.kind==='game-view-state'&&m.enabled===true));
  env.request();assert.equal(env.calls,0);assert.equal(env.sent.at(-1).kind,'reload-unavailable');
  env.request({kind:'game-view',enabled:false});assert(env.exits>0);
});

test('child game scripts retain reload capability but never compete with the top presentation owner',async()=>{
  const env=install({child:true});env.request({kind:'game-view',enabled:true});assert.equal(env.viewCalls,0);
  env.request();await Promise.resolve();assert.equal(env.calls,1);
  assert.equal(install({origin:'https://17roco.qq.com',child:true}).connections,0);
  assert.equal(install({origin:'https://17roco.qq.com',path:'/other'}).connections,0);
});

test('invalid presentation commands and failed page presentation never report fullscreen',()=>{
  const env=install({viewWorks:false});env.request({kind:'game-view',enabled:'SECRET'});assert.equal(env.viewCalls,0);
  env.request({kind:'game-view',enabled:true});assert.equal(env.viewCalls,1);
  assert(!env.sent.some(m=>m.kind==='game-view-state'&&m.enabled===true));
  assert.equal(env.sent.at(-1).kind,'game-view-failed');
  const before=env.sent.length;env.tick();assert.equal(env.sent.length,before);
  env.events.pagehide();assert(env.exits>0);assert.equal(env.calls,0);
});

test('audio mute, focus, perf settings and diagnostics suppression work safely',()=>{
  const env=install();
  env.api.volume=1;
  env.api.config={quality:'medium'};
  let perfArgs=null;
  env.window.__timeCasketApplyPerf=(q,d,diag)=>{perfArgs=[q,d,diag];};
  env.request({kind:'audio',muted:true,volume:0.8});
  assert.equal(env.api.volume,0);
  env.request({kind:'audio',muted:false,volume:0.6});
  assert.equal(env.api.volume,0.6);
  env.request({kind:'perf',quality:'low',dprCap:1,diagnostics:false});
  assert.deepEqual(perfArgs,['low',1,false]);
  assert.equal(env.api.config.quality,'low');
  env.window.__timeCasketEngineSignals={traceAttached:1};
  const before=env.sent.length;
  env.tick();
  assert.equal(env.sent.length,before);
});

test('qq-callback updates only homepage mainiframe and accepts only exact ssl.ptlogin2.qq.com/jump',()=>{
  const frame={tagName:'IFRAME',src:'//17roco.qq.com/login.html',getAttribute(k){return k==='src'?this.src:null;}};
  const env=install({origin:'https://17roco.qq.com',movie:'https://res.17roco.qq.com/preloader.swf',mainiframe:frame});
  env.request({kind:'qq-callback',url:'https://evil.example/jump?a=1'});
  assert.equal(frame.src,'//17roco.qq.com/login.html');
  env.request({kind:'qq-callback',url:'https://ssl.ptlogin2.qq.com/jump?code=ok'});
  assert.equal(frame.src,'https://ssl.ptlogin2.qq.com/jump?code=ok');

  // Cold-start homepage: wait until homepage populates initial src before writing callback
  const timers=[];
  const coldFrame={tagName:'IFRAME',src:'',getAttribute(k){return k==='src'?this.src:null;}};
  const coldEnv=install({origin:'https://17roco.qq.com',movie:'https://res.17roco.qq.com/preloader.swf',mainiframe:coldFrame,setTimeoutFn:fn=>timers.push(fn)});
  coldEnv.request({kind:'qq-callback',url:'https://ssl.ptlogin2.qq.com/jump?code=cold'});
  assert.equal(coldFrame.src,'');
  assert.equal(timers.length,1);
  coldFrame.src='//17roco.qq.com/default.html?1';
  timers.shift()();
  assert.equal(coldFrame.src,'https://ssl.ptlogin2.qq.com/jump?code=cold');
});

test('cold QQ return waits for the frame, expires without navigation and cancels when leaving',()=>{
  for (const stop of ['timeout','disconnect','pagehide']) {
    const timers=[];
    const frame={tagName:'IFRAME',src:'',getAttribute(){return this.src;}};
    const env=install({origin:'https://17roco.qq.com',mainiframe:frame,setTimeoutFn:fn=>timers.push(fn)});
    env.request({kind:'qq-callback',url:'https://ssl.ptlogin2.qq.com/jump?code=SECRET'});
    if (stop==='disconnect') env.disconnect();
    if (stop==='pagehide') env.events.pagehide();
    if (stop!=='timeout') frame.src='/default.html';
    for (let i=0;timers.length && i<110;i++) timers.shift()();
    assert.equal(timers.length,0);
    assert.equal(frame.src,stop==='timeout'?'':'/default.html');
    assert.equal(env.sent.filter(m=>m.kind==='qq-frame-unavailable').length,stop==='timeout'?1:0);
    assert(!JSON.stringify(env.sent).includes('SECRET'));
  }
});
