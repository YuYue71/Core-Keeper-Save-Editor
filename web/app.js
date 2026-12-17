'use strict';
const $ = id => document.getElementById(id);
const state = {catalog:null, doc:null, kind:'character', tab:'basic', page:0, busy:false, edit:null, drafts:new Map()};
const labels = {Value:'效果數值',Duration:'持續時間',Timer:'計時值',characterType:'角色模式',hasPlayedOutro:'結局播放旗標',iconIndex:'世界圖示',bossesKilled:'Boss 擊殺紀錄','@name':'角色名稱',name:'名稱',coinAmount:'古代金幣',health:'目前生命',maxHealth:'最大生命 (上次保存值)',mode:'世界模式',value:'技能經驗',amount:'物品數量'};
const modes = {'0':'一般 Standard','1':'困難 Hard','2':'創造 Creative','4':'休閒 Casual'};
let token = location.hash.slice(1) || sessionStorage.getItem('ck-session');
if(token){sessionStorage.setItem('ck-session',token);history.replaceState(null,'',location.pathname);}
function notice(message,error=false){$('notice').textContent=message;$('notice').classList.toggle('error',error);}
const editorLifetime=(()=>{
  const clientId=crypto.randomUUID();let sequence=0,stopped=false,timer;
  const payload=action=>({token:token||'',clientId,sequence:++sequence,action});
  const pulse=()=>{if(stopped)return;fetch('/api/lifecycle',{method:'POST',headers:{'Content-Type':'application/json'},body:JSON.stringify(payload('heartbeat')),keepalive:true}).catch(()=>{});};
  const start=()=>{stopped=false;pulse();clearInterval(timer);timer=setInterval(pulse,15000);};
  const stop=()=>{stopped=true;clearInterval(timer);};
  window.addEventListener('pagehide',()=>{if(stopped)return;stop();const body=JSON.stringify(payload('close'));if(!navigator.sendBeacon('/api/lifecycle',new Blob([body],{type:'application/json'})))fetch('/api/lifecycle',{method:'POST',headers:{'Content-Type':'application/json'},body,keepalive:true}).catch(()=>{});});
  window.addEventListener('pageshow',event=>{if(event.persisted)start();});
  document.addEventListener('visibilitychange',()=>{if(!document.hidden)pulse();});
  start();return {stop};
})();
async function api(route,body){
  const response=await fetch('/api/'+route,{method:body===undefined?'GET':'POST',headers:{'X-Session-Token':token||'','Content-Type':'application/json'},...(body===undefined?{}:{body:JSON.stringify(body)})});
  const result=await response.json();if(!response.ok)throw Error(trMessage(result.error)||tr('操作失敗'));for(const key of ['message','error'])if(result[key])result[key]=trMessage(result[key]);return result;
}
async function run(task){if(state.busy)return;state.busy=true;document.body.setAttribute('aria-busy','true');try{await task();}catch(error){notice(error.message,true);}finally{state.busy=false;document.body.removeAttribute('aria-busy');}}
function element(tag,text,cls){const e=document.createElement(tag);if(text!==undefined)e.textContent=text;if(cls)e.className=cls;return e;}
function confirmAction(title,text,ok=tr('確認')){
  $('confirmTitle').textContent=title;$('confirmText').textContent=text;$('confirmOk').textContent=ok;
  return new Promise(resolve=>{const dialog=$('confirmDialog');const done=value=>{dialog.close();$('confirmForm').onsubmit=null;$('confirmCancel').onclick=null;dialog.oncancel=null;resolve(value);};$('confirmForm').onsubmit=e=>{e.preventDefault();done(true);};$('confirmCancel').onclick=()=>done(false);dialog.oncancel=e=>{e.preventDefault();done(false);};dialog.showModal();});
}
function useSelect(row){return row.type==='boolean'||['/mode','/characterType'].includes(row.path);}
function configureSelect(row){const values=row.type==='boolean'?{'true':tr('是 / true'),'false':tr('否 / false')}:row.path==='/characterType'?{'0':tr('0 - 一般'),'1':tr('1 - 硬核'),'2':tr('2 - 休閒')}:modes;$('editMode').replaceChildren(...Object.entries(values).map(([value,text])=>{const option=element('option',tr(text));option.value=value;return option;}));$('editMode').setAttribute('aria-label',title(row));}
async function discardIfNeeded(){
  if(!state.doc?.changeCount)return true;
  if(!await confirmAction(tr('捨棄目前草稿?'),tr('目前修改尚未套用. 若需要保留, 請取消後先匯出副本.'),tr('捨棄草稿')))return false;
  state.doc=await api('reset',{revision:state.doc.revision,path:''});featureState.petCountDrafts.clear();return true;
}
function drawFiles(){
  const box=$('files');box.replaceChildren();const files=state.catalog.files.filter(f=>(state.kind==='world'?f.kind!=='character':f.kind==='character'));$('fileCount').textContent=files.length;
  for(const f of files){const b=element('button',undefined,'file'+(state.doc?.id===f.id?' selected':''));b.append(element('strong',f.name),element('small',f.file+' / '+(f.kind==='generation'?tr('生成參數'):'v'+(f.version??'?'))+(f.mode===undefined||f.mode===null?'':' / '+(tr(modes[String(f.mode)])||f.mode))));if(f.error){b.append(element('small',f.error,'error'));b.disabled=true;}
    b.onclick=()=>run(async()=>{if(state.doc?.id===f.id)return;if(!await discardIfNeeded())return;state.doc=await api('open',{id:f.id});state.tab='basic';state.page=0;$('search').value='';$('editableOnly').checked=false;draw();notice(tr('已載入 ')+f.name+tr('. 修改先留在草稿.'));});box.append(b);}
  if(!files.length)box.append(element('p',tr('沒有這種類型的存檔.')));
  $('characters').classList.toggle('active',state.kind==='character');$('worlds').classList.toggle('active',state.kind==='world');
}
function valueText(row,raw=row.raw){if(/^\/(collectedSouls|disabledSoulPowers)\/\d+$/.test(row.path))return raw+' / '+gameName('souls',raw);if(/^\/conditionsList\/\d+\/Id$/.test(row.path))return raw+' / '+gameName('conditions',raw);if(/\/(skillID|skillTreeID)$/.test(row.path))return raw+' / '+gameName('skills',raw);try{const v=JSON.parse(raw);if(row.path==='/characterType')return raw+' - '+({'0':tr('一般'),'1':tr('硬核'),'2':tr('休閒')}[raw]||tr('未知'));if(row.path==='/mode')return raw+' - '+(tr(modes[raw])||tr('未知模式'));return typeof v==='string'?v:raw;}catch{return raw;}}
function title(row){
  if(row.path.match(/^\/skills\/\d+\/skillID$/))return tr('技能識別碼');
  if(row.path.match(/^\/inventory\/\d+\/(objectID|variation|variationUpdateCount)$/))return tr('物品格 ')+row.path.split('/')[2]+' / '+row.path.split('/').at(-1);
  if(row.path.startsWith('/inventory/'))return tr('欄位 ')+row.path.split('/')[2]+' / '+(row.hint.split(' / ')[1]?.split('. ')[0]||tr('物品數量'));
  if(row.path.startsWith('/skills/'))return gameName('skills',rowAt(row.path.replace('/value','/skillID'))?.raw)+tr(' / 經驗');
  const tail=row.path.split('/').at(-1);return tr(labels[tail]||tail);
}
function rowsForTab(){
  let rows=state.doc.rows;
  if(state.tab==='basic')rows=rows.filter(r=>['/@name','/name','/mode','/coinAmount','/health','/maxHealth','/characterType','/hasPlayedOutro'].includes(r.path));

  if(state.tab==='skills')rows=rows.filter(r=>/^\/skills\/\d+\/value$/.test(r.path));
  if(state.tab==='inventory')rows=rows.filter(r=>/^\/inventory\/\d+\/amount$/.test(r.path)&&r.editable);
  if(state.tab==='changes')rows=rows.filter(r=>r.changed);
  const q=$('search').value.trim().toLowerCase();return rows.filter(r=>(!$('editableOnly').checked||r.editable)&&(!q||[r.path,r.raw,r.hint,title(r)].some(x=>x.toLowerCase().includes(q))));
}
function draw(){
  drawFiles();$('empty').hidden=!!state.doc;$('editor').hidden=!state.doc;if(!state.doc)return;
  const file=state.catalog.files.find(f=>f.id===state.doc.id);const nameRow=state.doc.rows.find(r=>r.path==='/name'||r.path==='/@name');
  $('docName').textContent=nameRow?valueText(nameRow):(file?.name||state.doc.id);$('docId').textContent=state.doc.id;$('docKind').textContent=state.doc.kind==='generation'?tr('GENERATION / 生成參數'):state.doc.kind==='world'?tr('WORLD INFO / 世界資訊'):tr('CHARACTER / 角色資料');$('dirty').textContent=state.doc.changeCount+tr(' 個欄位已修改');$('saveState').textContent=state.doc.changeCount?tr('有 ')+state.doc.changeCount+tr(' 個欄位尚未套用'):tr('與載入版本一致');$('apply').disabled=!state.doc.changeCount;$('resetAll').disabled=!state.doc.changeCount;
  document.querySelectorAll('[data-tab]').forEach(b=>{const active=b.dataset.tab===state.tab;b.classList.toggle('active',active);b.setAttribute('aria-selected',String(active));b.hidden=state.doc.kind!=='character'&&['skills','inventory','souls'].includes(b.dataset.tab);});
  const featureTab=['skills','inventory','souls','advanced'].includes(state.tab);$('featurePanel').hidden=!featureTab;$('fields').hidden=featureTab;$('pagination').hidden=featureTab;$('search').disabled=featureTab;$('editableOnly').disabled=featureTab;if(featureTab){renderFeaturePanel();return;}
  const notes={basic:state.doc.kind==='world'?tr('模式只修改世界資訊, 不會重新生成地形. 創造與一般模式切換尚未經遊戲載入驗證.'):tr('最大生命是上次保存的計算結果, 遊戲會依基礎生命與加成重算. 要提高上限, 請在進階實驗的狀態效果調整已知生命加成. 直接修改目前生命也可能受登入生命比例影響.'),skills:tr('value 是技能經驗, 並非畫面顯示的等級. 可在技能與天賦頁調整配點.'),inventory:tr('只調整既有物品數量. 物品 ID, 變體與附加資料保留原值. 遊戲的實際堆疊限制需另行驗證.'),all:tr('完整列出純量欄位, 使用 JSON Pointer 路徑. 未確認用途的欄位維持唯讀. 所有未修改內容保留原始格式.'),changes:tr('比較載入時的原值與草稿新值. 可逐項或全部還原, 套用前會自動備份原檔.')};$('contextNote').textContent=notes[state.tab];
  const rows=rowsForTab(),size=35,pages=Math.max(1,Math.ceil(rows.length/size));state.page=Math.min(state.page,pages-1);$('rowCount').textContent=rows.length+tr(' 個欄位');$('pageInfo').textContent=(state.page+1)+' / '+pages;$('prev').disabled=!state.page;$('next').disabled=state.page+1>=pages;
  const box=$('fields');box.replaceChildren();
  for(const row of rows.slice(state.page*size,(state.page+1)*size)){
    const line=element('div',undefined,'field'+(row.changed?' changed':''));const label=element('div',title(row),'field-name');label.append(element('code',row.path,'field-path'));const value=element('div',undefined,'field-value');if(row.changed)value.append(element('span',valueText(row,row.original),'old'));value.append(element('span',valueText(row)));value.title=row.raw;
    const actions=element('div',undefined,'field-actions');if(row.editable){const edit=element('button',tr('編輯'));edit.setAttribute('aria-label',tr('編輯 ')+row.path);edit.onclick=()=>openEdit(row);actions.append(edit);}else actions.append(element('span',tr('唯讀'),'readonly'));
    if(row.changed){const reset=element('button',tr('還原'));reset.onclick=()=>run(async()=>{state.doc=await api('reset',{revision:state.doc.revision,path:row.path});featureState.petCountDrafts.clear();draw();notice(tr('已還原欄位草稿.'));});actions.append(reset);}line.append(label,value,actions);box.append(line);
  }
  if(!rows.length)box.append(element('div',state.tab==='changes'?tr('目前沒有修改.'):tr('沒有符合條件的欄位.'),'no-results'));
}
function openEdit(row){
  state.edit=row;$('editTitle').textContent=title(row);$('editPath').textContent=row.path;$('editHint').textContent=trMessage(row.hint);$('editError').textContent='';const mode=useSelect(row);$('editValue').hidden=mode;$('editMode').hidden=!mode;configureSelect(row);
  $('editValue').type='text';$('editValue').inputMode=row.type==='number'?'numeric':'text';$('editValue').value=state.drafts.get(state.doc.id+row.path)??valueText(row);$('editMode').value=state.drafts.get(state.doc.id+row.path)??row.raw;$('editDialog').showModal();(mode?$('editMode'):$('editValue')).focus();
}
function closeEdit(){if(state.edit)state.drafts.set(state.doc.id+state.edit.path,useSelect(state.edit)?$('editMode').value:$('editValue').value);$('editDialog').close();}
$('editForm').onsubmit=e=>{e.preventDefault();run(async()=>{const row=state.edit;try{let raw=useSelect(row)?$('editMode').value:row.type==='string'?JSON.stringify($('editValue').value):$('editValue').value.trim();if(row.type==='number'&&!/^-?(0|[1-9]\d*)(\.\d+)?([eE][+-]?\d+)?$/.test(raw))throw Error(tr('請輸入有效數字'));state.doc=await api('edit',{revision:state.doc.revision,edits:[{path:row.path,raw}],experimental:$('experimental').checked});state.drafts.delete(state.doc.id+row.path);$('editDialog').close();draw();notice(tr('草稿已更新, 原始檔案尚未變更.'));}catch(error){$('editError').textContent=error.message;}});};
$('closeEdit').onclick=closeEdit;$('cancelEdit').onclick=closeEdit;$('editDialog').addEventListener('cancel',e=>{e.preventDefault();closeEdit();});
document.querySelectorAll('[data-tab]').forEach(b=>b.onclick=()=>{state.tab=b.dataset.tab;state.page=0;draw();});
$('search').oninput=()=>{state.page=0;draw();};$('editableOnly').onchange=()=>{state.page=0;draw();};$('prev').onclick=()=>{state.page--;draw();};$('next').onclick=()=>{state.page++;draw();};
for(const [id,kind]of [['characters','character'],['worlds','world']])$(id).onclick=()=>{state.kind=kind;drawFiles();};
$('refresh').onclick=()=>run(async()=>{if(!await discardIfNeeded())return;const old=state.doc?.id;state.catalog=await api('catalog');state.doc=null;if(old&&state.catalog.files.some(f=>f.id===old&&!f.error))state.doc=await api('open',{id:old});draw();notice(tr('已重新掃描並載入磁碟上的最新資料.'));});
$('loadRoot').onclick=()=>run(async()=>{if(!await discardIfNeeded())return;state.catalog=await api('root',{root:$('root').value});state.doc=null;$('root').value=state.catalog.root;draw();notice(tr('已載入帳號資料夾.'));});
$('resetAll').onclick=()=>run(async()=>{if(!await confirmAction(tr('還原全部草稿?'),tr('這會移除目前所有尚未套用的修改, 原始存檔不受影響.'),tr('還原草稿')))return;state.doc=await api('reset',{revision:state.doc.revision,path:''});featureState.petCountDrafts.clear();state.drafts.clear();draw();notice(tr('已還原全部草稿.'));});
$('export').onclick=()=>run(async()=>{const r=await api('save',{revision:state.doc.revision,apply:false});notice(r.message+' / '+r.path);});
$('apply').onclick=()=>run(async()=>{const mode=state.doc.rows.find(r=>r.path==='/mode'&&r.changed);let text=tr('將自動備份, 再寫入 ')+state.doc.id+tr('.\n請確認已關閉遊戲與伺服器, 並暫停 Steam 雲端同步.');if(state.doc.inventoryReload)text+=tr('\n下次進入世界將以這份角色存檔的完整背包為準. 請確認背包內容是要保留的版本.');if((state.doc.talentBalances||[]).some(b=>b.remaining<0))text+=tr('\n部分天賦已超額配點. 遊戲可能在開啟對應天賦頁後重設配點. 若要避免重設, 請先將剩餘點數調整至至少 0.');if(mode)text+=tr('\n世界模式: ')+valueText(mode,mode.original)+' -> '+valueText(mode)+tr('. 模式轉換需進遊戲驗證.');if(!await confirmAction(tr('備份並套用 ')+state.doc.changeCount+tr(' 個欄位?'),text,tr('備份並套用')))return;const r=await api('save',{revision:state.doc.revision,apply:true});state.doc=r.document;state.catalog=await api('catalog');draw();notice(r.message+' / '+r.path);});
$('backups').onclick=()=>run(async()=>{
  const r=await api('backups');const list=$('backupList');list.replaceChildren();for(const b of r.backups){const row=element('div',undefined,'backup-row'),text=element('div',b.id);text.append(element('small',new Date(b.time).toLocaleString(I18N.language==='en'?'en-US':'zh-TW')));const button=element('button',tr('還原'));button.onclick=()=>run(async()=>{if(state.doc?.changeCount){notice(tr('請先匯出並還原目前草稿, 再執行備份還原.'),true);return;}state.doc=await api('open',{id:b.id});state.kind=state.doc.kind;draw();$('backupDialog').close();if(!await confirmAction(tr('還原此備份?'),tr('目標: ')+b.id+tr('\n備份時間: ')+new Date(b.time).toLocaleString(I18N.language==='en'?'en-US':'zh-TW')+tr('\n現有版本會先備份, 再還原所選版本.'),tr('備份現況並還原')))return;const result=await api('restore',{key:b.key,expectedHash:state.doc.sourceHash});state.doc=result.document;state.catalog=await api('catalog');draw();notice(result.message);});row.append(text,button);list.append(row);}if(!r.backups.length)list.append(element('p',tr('目前沒有備份. 首次套用修改後會自動建立.')));$('backupDialog').showModal();
});
$('closeBackups').onclick=()=>$('backupDialog').close();
$('quit').onclick=()=>run(async()=>{if(!await confirmAction(tr('結束編輯器?'),state.doc?.changeCount?tr('尚未套用的草稿將不會保存. 請先匯出需要保留的資料.'):tr('這會關閉本機編輯器服務.'),tr('結束')))return;await api('quit',{});editorLifetime.stop();state.doc=null;$('editor').hidden=true;$('empty').hidden=false;notice(tr('編輯器已關閉. 可以關閉此分頁, 下次請重新執行啟動器.'));document.querySelectorAll('button').forEach(b=>b.disabled=true);});
window.addEventListener('beforeunload',e=>{if(state.doc?.changeCount){e.preventDefault();e.returnValue='';}});
run(async()=>{const preferences=await api('preferences');I18N.language=preferences.language==='en'?'en':'zh-TW';applyStaticLanguage();state.catalog=await api('catalog');$('root').value=state.catalog.root;for(const path of state.catalog.candidates||[]){const option=element('option');option.value=path;$('accountPaths').append(option);}draw();notice(state.catalog.message||tr('請選擇角色或世界存檔.'));});

$('language').onchange=()=>run(async()=>{
  const chosen=$('language').value,previous=I18N.language;
  try{await api('preferences',{language:chosen});I18N.language=chosen;applyStaticLanguage();draw();notice(I18N.language==='en'?'Language updated.':'語言已更新.');}
  catch(error){$('language').value=previous;throw error;}
});
