'use strict';
const featureState={key:null,data:null,pending:null,slotPage:0,dialogDrafts:new Map(),petCountDrafts:new Map(),petSearches:new Map(),petDetailPages:new Map()};
const featureNames={skills:'技能與天賦',inventory:'背包逐格編輯',souls:'靈魂與紀錄',advanced:'進階實驗'};
function expEnabled(){return $('experimental').checked;}
function rowAt(path){return state.doc.rows.find(r=>r.path===path&&!r.removed);}
function rootRaw(field){return featureState.data?.roots.find(r=>r.field===field)?.raw;}
function smallJson(field,fallback=[]){try{return JSON.parse(rootRaw(field));}catch{return fallback;}}
function samples(kind,compatible=true){return featureState.data.samples.filter(s=>s.kind===kind&&(!compatible||s.version===state.doc.version));}
function actionButton(text,handler,primary=false){const b=element('button',text,primary?'primary':'');b.type='button';b.onclick=()=>run(handler);return b;}
function card(title,note){const section=element('section',undefined,'feature-card');section.append(element('h3',title));if(note)section.append(element('p',note,'feature-note'));$('featurePanel').append(section);return section;}
function operation(title,note,fields,submit,submitText=tr('更新草稿'),draftScope=title){
  const key=state.doc.id+'|'+draftScope+(fields.some(f=>Number.isInteger(f.rangeValue))?'|'+state.doc.revision:''),draft=featureState.dialogDrafts.get(key)||{},box=$('operationFields'),inputs={},descriptions=[],searches=[];box.replaceChildren();
  const settings=element('div',undefined,'operation-settings'),selection=element('div',undefined,'operation-selection');settings.setAttribute('role','group');settings.setAttribute('aria-label',tr('操作設定'));
  for(const field of fields){
    const target=field.type==='boolean'&&(Number.isInteger(field.rangeValue)||field.key.startsWith('select'));
    const label=element('label',undefined,field.type==='boolean'?'operation-check':'operation-field'),caption=element('span',trMessage(field.label));let input;
    if(field.type==='select'){input=element('select');for(const option of field.options){const node=element('option',option.label);node.value=option.value;node.disabled=!!option.disabled;input.append(node);}}
    else if(field.type==='raw'){input=element('textarea');input.rows=field.rows||6;input.spellcheck=false;}
    else{input=element('input');input.type=field.type==='boolean'?'checkbox':field.type==='number'?'number':'text';if(field.min!==undefined)input.min=field.min;if(field.max!==undefined)input.max=field.max;if(field.type==='number')input.step=field.step||'1';}
    input.id='op-'+field.key;input.setAttribute('aria-label',field.label);input.required=!!field.required;
    if(field.type==='boolean')input.checked=draft[field.key]??field.value??false;
    else input.value=draft[field.key]??field.value??(field.type==='select'?field.options.find(o=>!o.disabled)?.value:'')??'';
    if(field.type==='select'&&!field.options.some(o=>String(o.value)===input.value&&!o.disabled))input.value=field.options.find(o=>!o.disabled)?.value??'';
    if(field.searchable){label.className+=' operation-wide';const searchLabel=element('label',field.searchLabel,'operation-wide'),search=element('input'),status=element('small',undefined,'feature-note');search.type='search';search.setAttribute('aria-label',field.searchLabel);search.placeholder=field.searchLabel;search.id='op-'+field.key+'-search';searchLabel.append(search,status);settings.append(searchLabel);searches.push({field,input,search,status});}
    if(field.type==='boolean')label.append(input,caption);else label.append(caption,input);if(field.describe){const node=element('small',undefined,'condition-description');label.append(node);descriptions.push({field,input,node});}if(field.hint)label.append(element('small',trMessage(field.hint)));(target?selection:settings).append(label);inputs[field.key]=input;
  }
  if(settings.children.length)box.append(settings);
  if(selection.children.length){const group=element('fieldset',undefined,'operation-selection-group');group.append(element('legend',tr('選擇項目')),selection);box.append(group);}
  const values=()=>Object.fromEntries(fields.map(f=>[f.key,f.type==='boolean'?inputs[f.key].checked:inputs[f.key].value]));
  let selectionStatus;const refresh=()=>{const current=values();for(const d of descriptions)d.node.textContent=d.field.describe(d.input.value,current);if(selectionStatus)selectionStatus();};
  selectionStatus=renderBatchRange(box,fields,inputs,refresh);
  for(const input of Object.values(inputs)){input.oninput=refresh;input.onchange=refresh;}
  for(const {field,input,search,status} of searches){
    const filter=()=>{const query=search.value.trim().toLowerCase(),previous=input.value,options=field.options.filter(o=>(o.searchText||o.label).toLowerCase().includes(query));
      if(/^\d+$/.test(query))options.sort((a,b)=>(String(b.value)===query?1:0)-(String(a.value)===query?1:0));
      input.replaceChildren();for(const option of options){const node=element('option',option.label);node.value=option.value;node.disabled=!!option.disabled;input.append(node);}
      input.value=options.some(o=>String(o.value)===previous)?previous:options.find(o=>!o.disabled)?.value??'';status.textContent=tr('符合條件的效果: ')+options.length;refresh();
    };search.oninput=filter;search.onsearch=filter;search.value='';filter();
  }
  refresh();$('operationTitle').textContent=title;$('operationNote').textContent=trMessage(note);$('operationError').textContent='';$('operationForm').querySelector('[type=submit]').textContent=submitText;
  const close=()=>{featureState.dialogDrafts.set(key,values());$('operationDialog').close();};$('operationClose').onclick=close;$('operationCancel').onclick=close;$('operationDialog').oncancel=e=>{e.preventDefault();close();};
  $('operationForm').onsubmit=e=>{e.preventDefault();run(async()=>{try{await submit(values());featureState.dialogDrafts.delete(key);$('operationDialog').close();}catch(error){$('operationError').textContent=error.message;}});};$('operationDialog').showModal();(searches[0]?.search||inputs[fields[0]?.key])?.focus();
}
function batchRangeFields(fields,from,to){
  const selectable=fields.filter(f=>Number.isInteger(f.rangeValue));
  const first=Number(from),last=Number(to),min=Math.min(...selectable.map(f=>f.rangeValue)),max=Math.max(...selectable.map(f=>f.rangeValue));
  if(!selectable.length||String(from).trim()===''||String(to).trim()===''||!Number.isInteger(first)||!Number.isInteger(last)||first>last||first<min||last>max)throw Error(tr('範圍需為畫面顯示的整數, 起始值不可大於結束值或超出可選範圍'));
  const selected=selectable.filter(f=>f.rangeValue>=first&&f.rangeValue<=last);
  if(!selected.length)throw Error(tr('範圍內沒有可選項目'));
  return selected;
}
function renderBatchRange(box,fields,inputs,refresh){
  const selectable=fields.filter(f=>Number.isInteger(f.rangeValue));if(!selectable.length)return;
  const panel=element('fieldset',undefined,'batch-range'),legend=element('legend',tr('範圍選擇')+' / '+(selectable[0].rangeLabel||tr('顯示序號')));
  const controls=element('div',undefined,'batch-range-controls'),min=Math.min(...selectable.map(f=>f.rangeValue)),max=Math.max(...selectable.map(f=>f.rangeValue));
  const make=(text,value)=>{const label=element('label',text),input=element('input');input.type='number';input.min=min;input.max=max;input.step='1';input.value=String(value);input.setAttribute('aria-label',text);label.append(input);controls.append(label);return input;};
  const from=make(tr('起始值'),min),to=make(tr('結束值'),max),actions=element('div',undefined,'batch-range-actions'),status=element('small'),error=element('small',undefined,'error');error.setAttribute('role','alert');status.setAttribute('aria-live','polite');
  const update=()=>{status.textContent=tr('已選取 ')+selectable.filter(f=>inputs[f.key].checked).length+' / '+selectable.length;};
  const apply=mode=>{try{const selected=new Set(batchRangeFields(selectable,from.value,to.value).map(f=>f.key));for(const f of selectable){if(mode==='only')inputs[f.key].checked=selected.has(f.key);else if(selected.has(f.key))inputs[f.key].checked=mode==='add';}error.textContent='';refresh();}catch(e){error.textContent=e.message;}};
  for(const [label,mode]of [[tr('只選此範圍'),'only'],[tr('加入此範圍'),'add'],[tr('取消此範圍'),'remove']])actions.append(actionButton(label,()=>apply(mode)));
  for(const [label,checked]of [[tr('全選'),true],[tr('全不選'),false]])actions.append(actionButton(label,()=>{for(const f of selectable)inputs[f.key].checked=checked;error.textContent='';refresh();}));
  panel.append(legend,element('small',tr('依下方顯示的 ID 或序號選取, 包含起始與結束值. 只會選取清單內已有的項目.')),controls,actions,status,error);box.prepend(panel);update();return update;
}
async function commitOperation(op){state.doc=await api('operate',{revision:state.doc.revision,operation:{...op,experimental:expEnabled()}});featureState.key=null;draw();notice(tr('草稿已更新. 可在修改清單檢查或還原.'));}
async function editScalar(path,raw){state.doc=await api('edit',{revision:state.doc.revision,edits:[{path,raw}],experimental:expEnabled()});featureState.key=null;draw();notice(tr('草稿已更新.'));}
function renderFeaturePanel(){
  const key=state.doc.id+':'+state.doc.revision;$('contextNote').textContent=tr('修改會先保存在草稿. 請檢查修改清單後再匯出或套用.');$('rowCount').textContent='';
  if(featureState.key===key&&featureState.data){paintFeature();return;}
  $('featurePanel').replaceChildren(element('p',tr('正在讀取可編輯項目...')));
  if(featureState.pending===key)return;featureState.pending=key;
  api('options').then(data=>{if(!state.doc||state.doc.id+':'+state.doc.revision!==key)return;featureState.key=key;featureState.data=data;featureState.pending=null;paintFeature();}).catch(error=>{featureState.pending=null;notice(error.message,true);});
}
function paintFeature(){if(!['skills','inventory','souls','advanced'].includes(state.tab))return;$('featurePanel').replaceChildren();({skills:renderSkills,inventory:renderInventory,souls:renderSouls,advanced:renderAdvanced})[state.tab]();}
$('experimental').onchange=()=>{if(['advanced'].includes(state.tab)&&featureState.data)paintFeature();};
function renderSkills(){
  const section=card(tr('技能經驗'),tr('調整技能經驗. 等級由遊戲依經驗值計算.'));
  const current=smallJson('skills').slice().sort((a,b)=>a.skillID-b.skillID),ids=[...new Set(samples('skill',false).map(s=>JSON.parse(s.raw).skillID))].sort((a,b)=>a-b);
  const batchSkills=actionButton(tr('批次設定既有技能經驗'),async()=>operation(tr('批次技能經驗'),tr('只調整目前已存在的技能. 0 可用來重設經驗.'),[{key:'value',label:tr('經驗'),type:'number',value:'0',min:0,max:2147483647},...current.map(s=>({key:'select'+s.skillID,label:'ID '+s.skillID+' / '+gameName('skills',s.skillID),type:'boolean',value:true,rangeValue:s.skillID,rangeLabel:tr('技能 ID')}))],v=>{const selected=current.filter(s=>v['select'+s.skillID]).map(s=>s.skillID);if(!selected.length)throw Error(tr('請至少勾選一個項目'));return commitOperation({action:'skill-all',value:v.value,ids:selected});}));batchSkills.disabled=!current.length;section.append(batchSkills);
  for(const id of ids){const template=samples('skill').find(s=>JSON.parse(s.raw).skillID===id),entry=current.find(s=>s.skillID===id);const row=element('div',undefined,'feature-row');row.append(element('div','ID '+id+' / '+gameName('skills',id)),element('code',entry?tr('經驗 ')+entry.value:tr('尚未加入')));const button=actionButton(entry?tr('修改'):tr('新增'),async()=>operation('ID '+id+' / '+gameName('skills',id),tr('來源: ')+template.source+' / v'+template.version,[{key:'value',label:tr('經驗'),type:'number',value:String(entry?.value??0),min:0,max:2147483647}],v=>commitOperation({action:'skill',id,value:v.value})));button.disabled=!template;row.append(button);if(!template)row.append(element('small',tr('此版本無來源模板')));section.append(row);}
  const balances=featureState.data.talentBalances||[];
  const caution=card(tr('天賦配點注意事項'),tr('已分配點數超過技能可用點數時, 遊戲可能在開啟該天賦頁後重設配點. 若要避免重設, 請讓剩餘點數至少為 0. 修改器可儲存超額配點, 但無法阻止遊戲重設.'));caution.classList.add('talent-caution');
  const talents=card(tr('天賦樹'),tr('調整各節點的配點. 可用點數依技能經驗估算, 滿級每棵樹最多 25 點. 超額配點不會自動扣除.'));
  const currentTalents=smallJson('skillTalentTreeDatas');const defs=featureState.data.talents.length?featureState.data.talents:samples('talent').map(t=>{const raw=JSON.parse(t.raw);return {id:raw.skillTreeID,name:'ID '+raw.skillTreeID,nodes:raw.points.map((_,i)=>tr('節點 ')+i)};});
  if(!featureState.data.talents.length)talents.append(element('p',tr('未找到本機遊戲的天賦定義. 目前僅顯示同版本存檔中已知的節點, 可能不完整.')));
  talents.append(actionButton(tr('批量設定天賦配點'),async()=>operation(tr('批量設定天賦配點'),tr('將勾選天賦樹的所有節點設為指定點數. 超額配點可能被遊戲重設.'),[{key:'points',label:tr('每個節點的點數'),type:'number',min:0,max:5,value:'0'},...defs.map(d=>({key:'select'+d.id,rangeValue:d.id,rangeLabel:tr('天賦樹 ID'),label:'ID '+d.id+' / '+gameName('skills',d.id,d.name),type:'boolean',value:false}))],v=>commitMany(defs.filter(d=>v['select'+d.id]).map(d=>({action:'talent',id:d.id,raw:JSON.stringify(d.nodes.map(()=>Number(v.points)))}))))));
  const seen=new Set();for(const def of defs){const id=def.id;if(seen.has(id))continue;seen.add(id);const max=def.nodes.length,entry=currentTalents.find(t=>t.skillTreeID===id),balance=balances.find(b=>b.id===id);const row=element('div',undefined,'feature-row');const label=element('div','ID '+id+' / '+gameName('skills',id,def.name));if(balance)label.append(element('small',tr('已配 ')+balance.spent+tr(' / 估算可用 ')+balance.budget+tr(' / 剩餘 ')+balance.remaining+(balance.remaining<0?tr(' (超額配點, 有重設風險)'):'')));row.append(label,element('code',entry?entry.points.join(' / '):tr('尚未加入')));
    row.append(actionButton(entry?tr('配點'):tr('新增天賦樹'),async()=>operation(tr('天賦樹 ')+gameName('skills',id,def.name),tr('共 ')+max+tr(' 個節點. 若剩餘點數為負數, 遊戲可能在開啟天賦頁後重設此樹.'),def.nodes.map((name,i)=>({key:'p'+i,label:'['+i+'] '+gameName('talents',name,name),type:'number',value:String(entry?.points[i]??0),min:0,max:5})),v=>commitOperation({action:'talent',id,raw:JSON.stringify(Array.from({length:max},(_,i)=>Number(v['p'+i])))}))));talents.append(row);
  }
}
function renderInventory(){renderSlots();}
function pager(page,pages,change){const nav=element('div',undefined,'feature-pager');const prev=actionButton(tr('上一頁'),async()=>change(page-1)),next=actionButton(tr('下一頁'),async()=>change(page+1));prev.disabled=page===0;next.disabled=page+1>=pages;nav.append(prev,element('span',(page+1)+' / '+pages),next);return nav;}
function renderSlots(){
  const inv=smallJson('inventory'),names=smallJson('inventoryObjectNames'),locks=smallJson('lockedObjects');const section=card(tr('背包逐格編輯'),tr('選擇物品格以調整物品 ID, 數量, 變體或鎖定. 空格僅供查看. 格號包含背包與裝備位置.'));const pages=Math.max(1,Math.ceil(inv.length/20));featureState.slotPage=Math.min(featureState.slotPage,pages-1);
  for(let i=featureState.slotPage*20;i<Math.min(inv.length,(featureState.slotPage+1)*20);i++){const item=inv[i],row=element('div',undefined,'feature-row'),name=element('div','#'+i+' / '+(item.objectID?(names[i]||'ID '+item.objectID):tr('空格')));name.append(element('small','ID '+item.objectID+tr(' / 數量 ')+item.amount+tr(' / 變體 ')+item.variation+' / '+(locks[i]?tr('已鎖定'):tr('未鎖定'))));row.append(name);
    if(item.objectID){row.append(actionButton(tr('編輯屬性'),async()=>operation(tr('物品格 ')+i+tr(' 屬性'),tr('變體可能影響物品狀態, 修改前需啟用進階實驗編輯.'),[{key:'amount',label:tr('數量'),type:'number',value:String(item.amount),min:1,max:2147483647},{key:'variation',label:tr('變體'),type:'number',value:String(item.variation),min:-2147483648,max:2147483647},{key:'locked',label:tr('鎖定物品格'),type:'boolean',value:!!locks[i]}],v=>commitOperation({action:'item-properties',slot:i,...v}))));}else row.append(element('small',tr('空格無物品可修改')));
    if(item.objectID)row.append(actionButton(tr('修改物品 ID'),async()=>{
      if(!expEnabled())throw Error(tr('此操作需先開啟進階實驗選項'));
      operation(tr('物品格 ')+i+' / '+tr('修改物品 ID'),tr('更換 ID 時會清除舊物品名稱及附加資料, 並將變體歸零. 數量預設為 1. 請使用遊戲有效的正整數 ID; 特殊物品可能需要額外資料才能正常使用.'),[
        {key:'objectID',label:tr('物品 ID'),type:'number',value:String(item.objectID),min:1,max:2147483647},
        {key:'amount',label:tr('數量'),type:'number',value:'1',min:1,max:2147483647}
      ],v=>commitOperation({action:'item-id',slot:i,...v}));
    }));
    section.append(row);
  }section.append(pager(featureState.slotPage,pages,p=>{featureState.slotPage=p;paintFeature();}));
}

function renderSouls(){
  const section=card(tr('靈魂能力'),tr('候選來自同版本存檔, 尚未取得的也可加入. 移除會同步移除停用狀態, 解鎖旗標依擁有清單更新.'));const owned=smallJson('collectedSouls'),disabled=smallJson('disabledSoulPowers');
  section.append(actionButton(tr('批量設定靈魂'),async()=>operation(tr('批量設定靈魂'),tr('只套用到勾選的靈魂.'),[{key:'mode',label:tr('操作'),type:'select',value:'enable',options:[{value:'enable',label:tr('擁有並啟用')},{value:'disable',label:tr('擁有但停用')},{value:'remove',label:tr('移除')}]},...featureState.data.souls.map(id=>({key:'select'+id,rangeValue:id,rangeLabel:tr('靈魂 ID'),label:'ID '+id+' / '+gameName('souls',id),type:'boolean',value:false}))],v=>commitMany(featureState.data.souls.filter(id=>v['select'+id]).map(id=>({action:'soul',id,owned:v.mode!=='remove',enabled:v.mode==='enable'}))))));
  for(const id of featureState.data.souls){const row=element('div',undefined,'feature-row');row.append(element('div','ID '+id+' / '+gameName('souls',id)),element('span',owned.includes(id)?disabled.includes(id)?tr('已擁有 / 停用'):tr('已擁有 / 啟用'):tr('尚未擁有')));row.append(actionButton(owned.includes(id)?tr('移除'):tr('加入'),async()=>commitOperation({action:'soul',id,owned:!owned.includes(id),enabled:true})));if(owned.includes(id))row.append(actionButton(disabled.includes(id)?tr('啟用'):tr('停用'),async()=>commitOperation({action:'soul',id,owned:true,enabled:disabled.includes(id)})));section.append(row);}
  if(!featureState.data.souls.length)section.append(element('p',tr('此版本沒有已見靈魂來源.')));
  const records=card(tr('教學與發現紀錄'),tr('勾選角色的教學與發現紀錄. 此紀錄與成就及地圖探索分開保存.'));
  for(const [field,label,ids]of [['completedTutorials',tr('教學完成紀錄'),featureState.data.tutorials],['discoveredBiomes',tr('已發現生態域'),featureState.data.biomes]]){const row=element('div',undefined,'feature-row');row.append(element('div',label),element('span',smallJson(field).length+tr(' 筆')));row.append(actionButton(tr('編輯紀錄'),async()=>operation(label,tr('勾選要保留的已知紀錄 ID.'),ids.map(id=>({key:String(id),rangeValue:id,rangeLabel:'ID',label:'ID '+id,type:'boolean',value:smallJson(field).includes(id)})),v=>commitOperation({action:'record',field,raw:JSON.stringify(ids.filter(id=>v[String(id)]))}))));records.append(row);}
  records.append(actionButton(tr('編輯已發現物件清單'),async()=>operation(tr('已發現物件'),tr('實驗原始 JSON 清單. 不會生成任何背包物品.'),[{key:'raw',label:tr('已發現物件 JSON'),type:'raw',value:rootRaw('discoveredObjects2')||'[]',rows:12}],v=>commitOperation({action:'advanced-root',field:'discoveredObjects2',raw:v.raw}))));
  const outro=rowAt('/hasPlayedOutro');if(outro)records.append(actionButton(tr('編輯結局播放旗標'),async()=>openEdit(outro)));
}

function renderAdvanced(){
  $('contextNote').textContent=tr('進階修改可能受遊戲版本影響. 修改世界資訊不會重建地形或自動完成 Boss 流程.');
  if(!expEnabled()){card(tr('進階實驗尚未啟用'),tr('請勾選上方的進階實驗開關, 再操作角色模式, 狀態效果, 寵物或世界進階欄位.'));return;}
  if(state.doc.kind==='character')renderCharacterAdvanced();else renderWorldAdvanced();
}
function renderCharacterAdvanced(){
  const mode=card(tr('角色模式'),tr('0 一般, 1 硬核, 2 休閒. 休閒只開放目前已核對的 version 18. 創造角色的存檔分區與角色模式不同, 此處不提供推測的創造類型.'));const type=rowAt('/characterType');if(type)mode.append(actionButton(tr('修改角色模式'),async()=>openEdit(type)));
  const conditions=card(tr('狀態效果'),tr('從固定目錄新增狀態效果, 可修改數值及持續時間, 不需角色已有此效果. 計時值保留原始語意.'));
  const conditionIds=featureState.data.conditionCatalogIds||[];
  const addCondition=actionButton(tr('新增狀態效果'),async()=>{
    if(!conditionIds.length)throw Error(tr('此版本尚未支援固定狀態效果目錄'));
    operation(tr('新增狀態效果'),tr('直接從固定目錄新增效果. 可依 ID 或中英文名稱搜尋, 並設定原始數值與持續時間. 同類效果是否疊加依遊戲規則.'),[
      {key:'id',label:tr('狀態效果'),type:'select',required:true,searchable:true,searchLabel:tr('搜尋效果 ID 或名稱'),value:String(conditionIds[0]),options:conditionIds.map(id=>({value:String(id),label:'ID '+id+' / '+gameName('conditions',id),searchText:'ID '+id+' '+(GAME_NAMES.conditions[id]?.zh||'')+' '+(GAME_NAMES.conditions[id]?.en||'')})),describe:(id,v)=>id===''?tr('沒有符合的效果, 請調整搜尋'):conditionDetailText(id,{Value:v.Value,Duration:v.Duration,Timer:'0'})},
      {key:'Value',label:tr('效果數值'),type:'number',value:'1',min:-2147483648,max:2147483647,hint:tr('輸入原始整數. 部分效果的遊戲顯示值為原始值 / 10, 請參考上方預覽.')},
      {key:'Duration',label:tr('持續時間'),type:'text',value:'60',hint:tr('單位為秒. 可輸入 Infinity 代表無限時長.')},
      {key:'count',label:tr('新增筆數'),type:'number',value:'1',min:1,max:64}
    ],v=>{if(!v.id)throw Error(tr('請選擇固定目錄中的有效狀態 ID'));return commitMany(Array.from({length:boundedCount(v.count,64)},()=>({action:'condition',mode:'add',id:Number(v.id),Value:v.Value,Duration:v.Duration})));});
  });
  addCondition.disabled=!conditionIds.length;conditions.append(addCondition);
  if(!conditionIds.length)conditions.append(element('p',tr('此版本尚未支援固定狀態效果目錄'),'feature-note'));
  renderConditionCatalog(conditions);
  // Keep non-finite values as text; parsing them in browser JSON would lose the save dialect.
  const conditionRows=state.doc.rows.filter(r=>/^\/conditionsList\/\d+\/Id$/.test(r.path)&&!r.removed);
  conditions.append(actionButton(tr('批量修改狀態效果'),async()=>operation(tr('批量修改狀態效果'),tr('僅修改勾選的欄位與效果. 相同種類的效果不保證疊加.'),[
    {key:'setValue',label:tr('修改效果數值'),type:'boolean',value:false},{key:'Value',label:tr('效果數值'),type:'text',value:'0'},
    {key:'setDuration',label:tr('修改持續時間'),type:'boolean',value:false},{key:'Duration',label:tr('持續時間'),type:'text',value:'Infinity'},
    {key:'setTimer',label:tr('修改計時值'),type:'boolean',value:false},{key:'Timer',label:tr('計時值'),type:'text',value:'0'},
    ...conditionRows.map(r=>({key:'select'+r.path.split('/')[2],rangeValue:Number(r.path.split('/')[2]),rangeLabel:tr('效果序號'),label:'#'+r.path.split('/')[2]+' / '+gameName('conditions',r.raw),hint:conditionDetailText(r.raw,{Value:rowAt(r.path.replace('/Id','/Value'))?.raw,Duration:rowAt(r.path.replace('/Id','/Duration'))?.raw,Timer:rowAt(r.path.replace('/Id','/Timer'))?.raw}),type:'boolean',value:false}))
  ],v=>{const values={};for(const key of ['Value','Duration','Timer'])if(v['set'+key])values[key]=v[key];if(!Object.keys(values).length)throw Error(tr('請至少選擇一個要修改的欄位'));return commitMany(conditionRows.filter(r=>v['select'+r.path.split('/')[2]]).map(r=>({action:'condition',mode:'edit',index:Number(r.path.split('/')[2]),...values})));})));
  for(const r of conditionRows){const index=Number(r.path.split('/')[2]),get=k=>rowAt('/conditionsList/'+index+'/'+k)?.raw??'0';const row=element('div',undefined,'feature-row');row.append(element('div','#'+index+' / ID '+r.raw+' / '+gameName('conditions',r.raw)),element('code',conditionFieldName('Value')+' '+get('Value')+' / '+conditionFieldName('Duration')+' '+get('Duration')));row.append(conditionDetails(r.raw,{Value:get('Value'),Duration:get('Duration'),Timer:get('Timer')}));row.append(actionButton(tr('編輯效果'),async()=>operation(tr('狀態效果 #')+index,tr('單位與計時語意依遊戲, 保留原始數字與 Infinity.'), ['Value','Duration','Timer'].map(key=>({key,label:conditionFieldName(key),type:'text',value:get(key)})),v=>commitOperation({action:'condition',mode:'edit',index,...v}))));row.append(actionButton(tr('刪除效果'),async()=>commitOperation({action:'condition',mode:'remove',index})));conditions.append(row);}
  const pets=card(tr('寵物屬性'),tr('調整現有寵物的天賦與皮膚. 可編輯項目依存檔資料而定.'));
  for(const pet of featureState.data.pets){pets.append(element('h4',tr('寵物物品格 ')+pet.slot));renderPetTalents(pets,pet);for(const field of pet.fields){if(field.key.endsWith('/Points')&&(pet.talents||[]).some(g=>field.key.startsWith(g.key+'/')))continue;const row=element('div',undefined,'feature-row');row.append(element('div',trMessage(field.label)),element('code',field.raw));row.append(actionButton(tr('編輯寵物欄位'),async()=>{if(field.type==='skin'){const itemId=smallJson('inventory')[pet.slot].objectID;const skinSamples=featureState.data.skins.filter(s=>s.version===state.doc.version&&s.itemId===itemId);operation(tr('寵物皮膚格 ')+pet.slot,tr('選擇已知且適用於此類寵物的皮膚.'),[{key:'raw',label:tr('皮膚模板'),type:'select',options:skinSamples.map(s=>({value:s.raw,label:s.source+' / '+s.raw}))}],v=>commitOperation({action:'pet',slot:pet.slot,key:field.key,raw:v.raw}));}else operation(tr('寵物格 ')+pet.slot+' '+field.key,field.hint,[{key:'raw',label:trMessage(field.label),type:'number',value:field.raw,min:0,max:field.key.endsWith('/Points')?1:2147483647}],v=>commitOperation({action:'pet',slot:pet.slot,key:field.key,raw:v.raw}));}));pets.append(row);}}
  if(!featureState.data.pets.length)pets.append(element('p',tr('此角色尚無可識別的寵物附加資料. 只提供目前角色既有寵物的屬性編輯.')));
}

function renderPetTalents(section,pet){
  const limit=featureState.data.petTalentLimit??4096;
  const options=featureState.data.petTalentOptions||[];
  for(const group of pet.talents||[]){
    const total=group.entries.length,active=group.entries.filter(e=>e.points>0).length;
    section.append(element('p',tr('詞條 ')+total+tr(' 筆 / 已啟用 ')+active+tr(' 筆. 遊戲天賦頁只顯示前 9 格; 額外詞條與跨類型增益可能不顯示或無效. 效果強度由遊戲決定, 無法自訂倍率. 遊戲內重設天賦可能清除啟用狀態. 套用後, 下次進入世界將重新載入角色存檔的完整背包.')));
    const showEdit=(entry)=>{
      const choices=options.map(o=>({value:o.id,label:petName(o)}));
      if(!choices.some(c=>c.value===entry.id))choices.unshift({value:entry.id,label:tr('目前未識別詞條 / ')+entry.id});
      operation(tr('修改寵物詞條 #')+(entry.index+1),tr('選擇遊戲已有的增益種類. 部分種類只對特定寵物有效; 重複詞條是否疊加依遊戲規則.'),[
        {key:'id',label:tr('增益種類'),type:'select',options:choices,value:entry.id},
        {key:'active',label:tr('啟用詞條'),type:'boolean',value:entry.points>0}
      ],v=>commitOperation({action:'pet-talent',slot:pet.slot,key:group.key,mode:'edit',index:entry.index,id:v.id,points:v.active?1:0}));
    };
    section.append(element('h5',tr('原有天賦格')));
    for(const entry of group.entries.filter(e=>e.index<9)){const row=element('div',undefined,'feature-row');const option=options.find(o=>o.id===entry.id),label=element('div','#'+(entry.index+1)+' / '+(option?petName(option):tr('未識別詞條')));label.append(element('small',tr('原有天賦格')));row.append(label,element('span',entry.points>0?tr('已啟用'):tr('未啟用')),actionButton(tr('修改詞條'),async()=>showEdit(entry)));section.append(row);}
    renderPetExtraCounts(section,pet,group,options,showEdit);
    const removable=group.entries.filter(e=>e.index>=9);
    const clear=actionButton(tr('清空額外詞條'),async()=>{
      if(await confirmAction(tr('清空所有額外詞條?'),tr('將刪除 ')+removable.length+tr(' 筆額外詞條. 前 9 格維持原樣, 可在修改清單還原草稿.'),tr('清空額外詞條')))await commitOperation({action:'pet-talent',slot:pet.slot,key:group.key,mode:'clear'});
    });clear.disabled=!removable.length;section.append(clear);
    section.append(element('small',tr('本工具每隻寵物最多編輯 ')+limit+tr(' 筆詞條.')));
  }
}

function petExtraGroups(group,options){
  const byId=new Map(options.map(o=>[o.id,{option:o,entries:[],active:0}]));
  for(const entry of group.entries.filter(e=>e.index>=9)){
    if(!byId.has(entry.id))byId.set(entry.id,{option:{id:entry.id,name:tr('未識別詞條'),sourceName:'Unknown'},entries:[],active:0});
    const row=byId.get(entry.id);row.entries.push(entry);if(entry.points>0)row.active++;
  }
  return [...byId.values()];
}
function petCountNumber(raw,max){const n=Number(raw);if(String(raw).trim()===''||!Number.isInteger(n)||n<0||n>max)throw Error(tr('筆數需為允許範圍內的非負整數'));return n;}
function renderPetExtraCounts(section,pet,group,options,showEdit){
  const limit=featureState.data.petTalentLimit??4096,baseCount=Math.min(9,group.entries.length),max=limit-baseCount;
  const scope=[state.doc.id,state.doc.sourceHash||'',pet.slot,group.key].join('|');
  const panel=element('section',undefined,'pet-count-panel'),rows=petExtraGroups(group,options),controls=[];
  panel.append(element('h5',tr('額外詞條分組')),element('p',tr('筆數僅計算第 10 格起的額外詞條. 前 9 格維持個別控制. 調整後請更新草稿, 再匯出或套用存檔.'),'feature-note'));
  const search=element('input');search.type='search';search.value=featureState.petSearches.get(scope)||'';search.placeholder=tr('搜尋增益名稱或 ID');search.setAttribute('aria-label',tr('搜尋增益名稱或 ID'));panel.append(search);
  const tools=element('div',undefined,'pet-count-tools'),summary=element('span'),applyAll=actionButton(tr('更新全部筆數草稿'),async()=>submit(controls));tools.append(summary,applyAll);panel.append(tools);
  const list=element('div',undefined,'pet-count-list');panel.append(list);section.append(panel);
  const getValue=c=>{const total=petCountNumber(c.total.value,max),activeCount=petCountNumber(c.active.value,total);return {id:c.stats.option.id,total,activeCount};};
  const changed=(c,v)=>v.total!==c.stats.entries.length||v.activeCount!==c.stats.active;
  const refresh=()=>{let pending=0,total=0,valid=true;for(const c of controls){try{const v=getValue(c);total+=v.total;const dirty=changed(c,v);c.apply.disabled=!dirty;c.active.max=String(v.total);c.inactive.textContent=String(v.total-v.activeCount);if(dirty)pending++;}catch{valid=false;c.apply.disabled=false;c.inactive.textContent='-';}}summary.textContent=tr('額外總筆數: ')+(valid?total:'-')+' / '+max;applyAll.disabled=!pending&&valid;};
  async function submit(selected){
    const updates=selected.map(c=>({c,value:getValue(c)})).filter(x=>changed(x.c,x.value));if(!updates.length)throw Error(tr('目前沒有筆數變更'));
    const removed=updates.reduce((sum,x)=>sum+Math.max(0,x.c.stats.entries.length-x.value.total),0);
    if(removed&&!await confirmAction(tr('調整額外詞條筆數?'),tr('將刪除 ')+removed+tr(' 筆額外詞條. 前 9 格維持原樣, 可在修改清單還原草稿.'),tr('更新草稿')))return;
    await commitOperation({action:'pet-talent',slot:pet.slot,key:group.key,mode:'set-counts',counts:updates.map(x=>x.value)});
    for(const {c}of updates)featureState.petCountDrafts.delete(c.draftKey);
  }
  for(const stats of rows){
    const card=element('div',undefined,'pet-count-row'),name=element('div',petName(stats.option),'pet-count-name'),id=stats.option.id;
    const originals=group.entries.filter(e=>e.index<9&&e.id===id).length;if(originals)name.append(element('small',tr('原有格筆數: ')+originals));
    if(stats.option.sourceName==='Unknown'||stats.option.sourceName==='存檔已知詞條')name.append(element('code',id));
    const draftKey=[state.doc.id,state.doc.sourceHash||'',pet.slot,group.key,id].join('|'),saved=featureState.petCountDrafts.get(draftKey);
    const draft=saved&&saved.baseTotal===stats.entries.length&&saved.baseActive===stats.active?saved:null;if(saved&&!draft)featureState.petCountDrafts.delete(draftKey);
    const field=(label,value)=>{const box=element('label',label),input=element('input');input.type='number';input.min=0;input.max=max;input.step='1';input.value=String(value);input.setAttribute('aria-label',petName(stats.option)+' / '+label);box.append(input);card.append(box);return input;};
    card.append(name);const total=field(tr('額外筆數'),draft?.total??stats.entries.length),active=field(tr('啟用筆數'),draft?.activeCount??stats.active),inactive=element('span'),inactiveBox=element('div',tr('未啟用筆數'),'pet-count-inactive');inactiveBox.append(inactive);card.append(inactiveBox);
    const c={stats,total,active,inactive,draftKey,apply:null};c.apply=actionButton(tr('更新草稿'),async()=>submit([c]));card.append(c.apply);controls.push(c);
    const remember=()=>{featureState.petCountDrafts.set(draftKey,{baseTotal:stats.entries.length,baseActive:stats.active,total:total.value,activeCount:active.value});refresh();};
    total.oninput=()=>{const n=Number(total.value);if(total.value.trim()!==''&&Number.isInteger(n)&&n>=0&&Number(active.value)>n)active.value=String(n);remember();};active.oninput=remember;
    const details=element('details',undefined,'pet-count-details'),body=element('div');details.append(element('summary',tr('展開個別明細')+' ('+stats.entries.length+')'),body);const remembered=featureState.petDetailPages.get(draftKey)||{open:false,page:0};let page=remembered.page;
    const draw=()=>{body.replaceChildren();const pages=Math.max(1,Math.ceil(stats.entries.length/50));page=Math.min(page,pages-1);featureState.petDetailPages.set(draftKey,{open:true,page});for(const entry of stats.entries.slice(page*50,page*50+50)){
      const row=element('div',undefined,'feature-row');row.append(element('div','#'+(entry.index+1)+' / '+petName(stats.option)),element('span',entry.points>0?tr('已啟用'):tr('未啟用')),actionButton(tr('修改詞條'),async()=>showEdit(entry)),actionButton(entry.points>0?tr('停用'):tr('啟用'),async()=>commitOperation({action:'pet-talent',slot:pet.slot,key:group.key,mode:'edit',index:entry.index,id:entry.id,points:entry.points>0?0:1})));body.append(row);
    }if(pages>1)body.append(pager(page,pages,next=>{page=next;draw();}));};
    details.ontoggle=()=>{if(details.open)draw();else{featureState.petDetailPages.set(draftKey,{open:false,page});body.replaceChildren();}};if(stats.entries.length){card.append(details);if(remembered.open){details.open=true;draw();}}else featureState.petDetailPages.delete(draftKey);list.append(card);c.searchText=(petName(stats.option)+' '+stats.option.name+' '+stats.option.sourceName+' '+id).toLowerCase();c.card=card;
  }
  search.oninput=()=>{featureState.petSearches.set(scope,search.value);const q=search.value.trim().toLowerCase();for(const c of controls)c.card.hidden=!c.searchText.includes(q);};search.oninput();refresh();
}

function renderWorldAdvanced(){
  const section=card(state.doc.kind==='generation'?tr('世界生成參數'):tr('世界資訊與進度'),tr('修改前後差異會保留. 修改 seed, 生成參數或旗標不代表 world.gzip 地形/實體進度已同步, 也不保證未探索區域會套用新值.'));
  if(state.doc.kind==='generation'){
    const search=element('input');search.setAttribute('aria-label',tr('搜尋生成參數'));search.placeholder=tr('搜尋參數路徑');section.append(search);const list=element('div');section.append(list);const drawParams=()=>{list.replaceChildren();const rows=state.doc.rows.filter(r=>r.editable&&r.path.toLowerCase().includes(search.value.toLowerCase()));for(const row of rows.slice(0,60)){const line=element('div',undefined,'feature-row');line.append(element('code',row.path),element('code',row.raw),actionButton(tr('編輯參數'),async()=>openEdit(row)));list.append(line);}if(rows.length>60)list.append(element('p',tr('共 ')+rows.length+tr(' 項, 先顯示 60 項, 請搜尋縮小範圍或使用完整資料分頁.')));};search.oninput=drawParams;drawParams();return;
  }
  const editable=state.doc.rows.filter(r=>r.editable&&!['/name','/mode'].includes(r.path));for(const row of editable){const line=element('div',undefined,'feature-row');line.append(element('code',row.path),element('span',row.raw),actionButton(tr('編輯資訊'),async()=>openEdit(row)));section.append(line);}
  const allowed=['activatedCrystals','worldGenerationSettings','viewedContentBundles','activatedContentBundleAddresses','activatedContentBundles'];
  for(const field of allowed){const raw=rootRaw(field);if(raw===undefined)continue;const row=element('div',undefined,'feature-row');row.append(element('code',field));row.append(actionButton(tr('編輯結構'),async()=>operation(tr('世界 ')+field,tr('只改此資訊欄位, 不操作 world.gzip. 64 位元識別碼請保持原始整數文字. 不保證可完成或回退進度.'),[{key:'raw',label:field+tr(' 原始 JSON'),type:'raw',value:raw,rows:10}],v=>commitOperation({action:'advanced-root',field,raw:v.raw}))));section.append(row);}
  section.append(element('p',tr('生成參數檔案可在左側世界清單中選擇 worldgenparams/*.json. 創造世界沒有此檔案時不會自行生成.')));
}

function boundedCount(raw,max){const n=Number(raw);if(!Number.isInteger(n)||n<1||n>max)throw Error(tr('數量超出可用範圍'));return n;}
async function commitMany(operations){if(!operations.length)throw Error(tr('請至少勾選一個項目'));const petOnly=operations.every(op=>op.action==='pet-talent'),limit=petOnly?4096:128;if(operations.length>limit)throw Error(tr(petOnly?'每次寵物批量操作最多 4096 筆':'每次批量操作最多 128 筆'));return commitOperation({action:'multi',operations});}

function conditionFieldName(key){return {Value:tr('效果數值'),Duration:tr('持續時間'),Timer:tr('計時值')}[key]||key;}
function conditionDetailText(id,values={}){
  const info=CONDITION_INFO[String(id)],english=I18N.language==='en',lines=[];
  if(!info)return tr('尚無此 ID 的效果定義. 原始數值仍會保留.');
  lines.push(tr('主要屬性: ')+(info.effect?(english?info.effectName.en:info.effectName.zh):tr('特殊觸發或無直接彙總屬性, 需依遊戲邏輯判定')));
  const raw=values.Value,hasValue=raw!==undefined&&raw!==null&&Number.isFinite(Number(raw));
  let displayed=tr('效果數值');
  if(hasValue){let n=Number(raw);if(info.skipShowingSignInfrontOfValue)n=Math.abs(n);displayed=info.showDecimal?(n/10).toFixed(1):String(n);if(info.showAsDamageDeviation)displayed=tr('由遊戲換算的傷害範圍');}
  const description=english?info.description.en:info.description.zh;
  lines.push(tr('作用說明: ')+(description?description.replace(/\{0\}/g,displayed).replace(/\{\d+\}/g,tr('其他遊戲參數')):gameName('conditions',id)+tr(' (詳細倍率與觸發條件尚未取得)')));
  if(raw!==undefined){lines.push(conditionFieldName('Value')+': '+raw+(info.showDecimal?' / '+tr('顯示數值: ')+displayed+tr(' (原始值 / 10)'):''));}
  else if(info.showDecimal)lines.push(tr('數值單位: 遊戲顯示值為原始 Value / 10'));
  if(values.Duration!==undefined)lines.push(conditionFieldName('Duration')+': '+(String(values.Duration)==='Infinity'?tr('無限時長 (仍可被遊戲清除)'):values.Duration+tr(' 秒 (原始持續時間)')));
  if(values.Timer!==undefined)lines.push(conditionFieldName('Timer')+': '+values.Timer+tr(' (原始計時值, 不是剩餘時間預估)'));
  const flags=[info.isPermanent?tr('永久效果旗標'):tr('非永久效果旗標'),info.isNegative?tr('負面效果旗標'):tr('未標記為負面效果'),info.isUnique?tr('唯一效果旗標'):tr('非唯一效果旗標'),info.isAdditiveWithSelf?tr('允許同類直接累加'):tr('未允許同類直接累加')];
  if(info.isInheritedByProjectiles)flags.push(tr('投射物繼承'));
  if(info.overrideIfRemainingValueIsHigher)flags.push(tr('剩餘數值較高時覆寫'));
  lines.push(tr('定義規則: ')+flags.join(' / '));
  return lines.join('\n');
}
function conditionDetails(id,values){const details=element('details',undefined,'condition-details');details.append(element('summary',tr('效果詳情')),element('p',conditionDetailText(id,values),'condition-description'));return details;}
function renderConditionCatalog(section){
  const catalog=element('details',undefined,'condition-catalog');catalog.append(element('summary',tr('狀態效果說明目錄')));
  const search=element('input');search.placeholder=tr('搜尋名稱、ID 或增益');search.setAttribute('aria-label',search.placeholder);const list=element('div');catalog.append(search,list);section.append(catalog);
  const draw=()=>{list.replaceChildren();const query=search.value.trim().toLowerCase(),ids=Object.keys(CONDITION_INFO).filter(id=>[id,gameName('conditions',id),conditionDetailText(id)].join(' ').toLowerCase().includes(query));
    list.append(element('p',tr('符合條件的效果: ')+ids.length+tr(' 筆, 顯示前 40 筆. 請搜尋縮小範圍.'),'feature-note'));
    for(const id of ids.slice(0,40)){const details=conditionDetails(id);details.children[0].textContent='ID '+id+' / '+gameName('conditions',id);list.append(details);}
  };search.oninput=draw;catalog.ontoggle=()=>{if(catalog.open)draw();};
}
