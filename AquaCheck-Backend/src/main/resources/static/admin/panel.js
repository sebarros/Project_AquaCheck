'use strict';
const $=id=>document.getElementById(id);
const data={faenas:[],buzos:[],centros:[],alertas:[]};
const titles={faenas:'Faenas e historial',buzos:'Gestión de buzos',centros:'Centros de cultivo',alertas:'Alertas de seguridad'};
let tab='faenas', generation=0, selected=null, visibleFaenas=[], detailExport=null, diverEditing=null, savingDiver=false, catalogAvailable=false;
let visibleBuzos=[], deletingDiver=false, diverToDelete=null;
const categories={BASICO:'Básico',INTERMEDIO:'Intermedio',PROFESIONAL:'Profesional'};
const api='/api/v1';
function el(tag,text,cls){const n=document.createElement(tag);if(text!==undefined)n.textContent=String(text??'—');if(cls)n.className=cls;return n;}
function date(v){if(!v)return '—';const d=new Date(v);return Number.isNaN(d.getTime())?String(v):d.toLocaleString('es-CL');}
function center(id){return data.centros.find(c=>c.id===id)?.nombre??`Centro ${id??'—'}`;}
function diver(id){return data.buzos.find(b=>b.id===id)?.nombre??`Buzo ${id??'—'}`;}
function state(f){switch(f.evaluacion?.resultado){case 'CUMPLE':return f.cerrado&&f.evaluacion.aprobado?['Verde · apto para la faena','verde']:['Sin aprobación','pendiente'];case 'OBSERVADO':return ['Amarillo · revisión','amarillo'];case 'REQUIERE_REVISION':return ['Rojo · bloqueo','rojo'];default:return ['Sin evaluar','pendiente'];}}
function tag(label,cls){return el('span',label,'tag '+cls);}
async function get(path){const r=await fetch(api+path,{cache:'no-store',credentials:'same-origin'});if(!r.ok)throw new Error(`HTTP ${r.status}`);return r.json();}
function table(headers,rows){if(!rows.length)return el('p','No hay registros para mostrar.','empty');const t=el('table'),h=el('thead'),hr=el('tr');headers.forEach(v=>hr.append(el('th',v)));h.append(hr);t.append(h);const b=el('tbody');rows.forEach(row=>{const tr=el('tr');row.forEach(v=>{const td=el('td');td.append(v instanceof Node?v:document.createTextNode(String(v??'—')));tr.append(td);});b.append(tr);});t.append(b);return t;}
function action(label,fn){const b=el('button',label);b.addEventListener('click',fn);return b;}
function render(){ $('sectionTitle').textContent=titles[tab];$('filter').hidden=tab!=='faenas';const q=$('search').value.toLocaleLowerCase('es');const filter=$('filter').value;let rows,headers;const match=v=>JSON.stringify(v).toLocaleLowerCase('es').includes(q);
$('diverFilter').hidden=tab!=='buzos';$('exportDivers').hidden=tab!=='buzos';$('newDiver').hidden=tab!=='buzos';$('newDiver').disabled=!catalogAvailable; $('exportCsv').hidden=tab!=='faenas';if(tab==='faenas'){headers=['Faena / centro','Fecha','Supervisor','Estado','Detalle'];visibleFaenas=[...data.faenas].sort((a,b)=>String(b.creada).localeCompare(String(a.creada))).filter(f=>match([f,center(f.datos?.centroId)])&&(!filter||state(f)[1]===filter));rows=visibleFaenas.map(f=>[`${f.datos?.tipoFaena??'Faena'} · ${center(f.datos?.centroId)}`,date(f.creada),f.supervisor,tag(...state(f)),action('Ver detalle',()=>detail(f))]);}
if(tab==='buzos'){headers=['Nombre / empresa','Categoría','Edad / IMC','Examen','Test de esfuerzo','Puntaje','Ficha'];visibleBuzos=[...data.buzos].sort((a,b)=>a.nombre.localeCompare(b.nombre,'es')).filter(b=>match([b,categories[b.categoria]])&&(!$('diverFilter').value||b.categoria===$('diverFilter').value));rows=visibleBuzos.map(b=>{const persona=el('div',undefined,'diver-name');persona.append(el('strong',b.nombre),el('small',b.empresa));const actions=el('div',undefined,'row-actions');const remove=action('Eliminar',()=>openDeleteDiver(b));remove.className='danger-outline';remove.disabled=deletingDiver;actions.append(action('Editar ficha',()=>openDiver(b)),remove);return [persona,categories[b.categoria]??b.categoria,`${b.edad} años · ${b.imc??'—'}`,tag(b.examenVigente?'Vigente':'No vigente',b.examenVigente?'verde':'rojo'),tag(b.testEsfuerzo?'Vigente':'No vigente',b.testEsfuerzo?'verde':b.edad>45?'rojo':'pendiente'),b.notaEscuela==null?'—':`${b.notaEscuela}%`,actions];});}
if(tab==='centros'){headers=['ID','Nombre'];rows=data.centros.filter(match).map(c=>[c.id,c.nombre]);}
if(tab==='alertas'){headers=['Fecha','Motivo','Responsable','Estado','Faena'];rows=[...data.alertas].sort((a,b)=>String(b.fecha).localeCompare(String(a.fecha))).filter(match).map(a=>[date(a.fecha),a.motivo,a.responsable,tag(a.estado,a.estado==='PENDIENTE'?'rojo':'verde'),action('Consultar',()=>{const f=data.faenas.find(f=>f.id===a.faenaId);if(f)detail(f);else $('notice').textContent='Faena no disponible en la consulta actual.';})]);}
$('content').replaceChildren(table(headers,rows));$('listmeta').textContent=`${rows.length} registros visibles`;$('exportCsv').disabled=tab!=='faenas'||!rows.length;$('exportDivers').disabled=!catalogAvailable||tab!=='buzos'||!visibleBuzos.length;}
function metrics(failed=[]){const stats=[['Faenas',data.faenas.length,'faenas'],['Pre-chequeos aprobados',data.faenas.filter(f=>state(f)[1]==='verde').length,'faenas'],['Alertas pendientes',data.alertas.filter(a=>a.estado==='PENDIENTE').length,'alertas'],['Buzos registrados',data.buzos.length,'buzos']];$('metrics').replaceChildren(...stats.map(([k,v,source])=>{const n=el('div',undefined,'metric');n.append(el('span',k,'muted'),el('strong',failed.includes(source)?'—':v));return n;}));}
async function refresh(){const token=++generation;$('refresh').disabled=true;$('notice').className='';$('notice').textContent='Consultando servicios…';const endpoints={faenas:'/faenas',buzos:'/panel/buzos',centros:'/panel/centros',alertas:'/alertas'};const keys=Object.keys(endpoints);const results=await Promise.allSettled(keys.map(k=>get(endpoints[k])));if(token!==generation)return;const failed=[];results.forEach((r,i)=>{if(r.status==='fulfilled'&&Array.isArray(r.value))data[keys[i]]=r.value;else{data[keys[i]]=[];failed.push(keys[i]);}});catalogAvailable=!failed.includes('buzos');$('notice').className=failed.length?'error':'';$('notice').textContent=failed.length?`No se pudo consultar: ${failed.join(', ')}. Reintenta; Render puede estar iniciando.`:`Actualizado: ${date(new Date())}`;metrics(failed);render();$('refresh').disabled=false;}
function section(parent,title,node){const d=el('details');d.append(el('summary',title),node);parent.append(d);return d;}
function facts(entries){const grid=el('div',undefined,'facts');entries.forEach(([k,v])=>{const f=el('div',undefined,'fact');f.append(el('small',k),el('strong',v));grid.append(f);});return grid;}
function photoLink(path,label,parent,title){const img=el('img');img.alt=title;img.loading='eager';img.addEventListener('error',()=>{img.replaceWith(el('p',`${title}: imagen no disponible.`,'muted'));});img.src=path;const a=el('a',label);a.href=path;a.target='_blank';a.rel='noopener noreferrer';parent.append(img,a);}
const equipmentNames={MALETA:'Maleta de suministro de aire',FILTROS:'Filtros del compresor',ALETAS:'Aletas',CENSUS:'Dispositivo Census'};
function uniquePhotos(photos){return [...new Map(photos.map(p=>[p.id,p])).values()];}
function renderPhotos(gallery,photos,d,prefix){
    const items=d.items??[];
    const linked=new Map(items.filter(i=>i.evidenciaId).map(i=>[i.evidenciaId,i]));
    const ordered=uniquePhotos(photos).sort((a,b)=>String(a.fecha??'').localeCompare(String(b.fecha??'')));
    if(!ordered.length)gallery.append(el('p','Sin evidencias sincronizadas.','muted'));
    for(const p of ordered){
        const item=linked.get(p.id);
        const name=item?.nombre||p.nombreItem||equipmentNames[p.equipo]||p.equipo||'Evidencia';
        const participant=item?.participanteId??p.participanteId;
        const owner=participant==null?'General':diver(participant);
        const card=el('article',undefined,'photo');
        card.append(el('strong',name),el('p',owner,'muted'),el('p',`${date(p.fecha)} · ${p.responsable??'—'}`,'muted'));
        if(!item&&items.some(i=>i.nombre===name&&(i.participanteId??null)===(participant??null)&&i.evidenciaId))card.append(el('p','Evidencia anterior o adicional','muted'));
        const base=api+prefix+'/evidencias/'+encodeURIComponent(p.id);
        photoLink(base+'/archivo','Abrir fotografía',card,`${name} · ${owner}`);
        if(p.referenciaId){card.append(el('strong','Referencia de otra faena'));photoLink(base+'/referencia','Abrir referencia',card,`Referencia: ${name}`);}
        if(p.observaciones)card.append(el('p',p.observaciones));
        gallery.append(card);
    }
    const ids=new Set(ordered.map(p=>p.id));
    for(const i of items.filter(i=>i.evidenciaId&&!ids.has(i.evidenciaId))){const card=el('article',undefined,'photo');card.append(el('strong',i.nombre),el('p',i.participanteId==null?'General':diver(i.participanteId),'muted'),el('p','Evidencia vinculada no disponible en el servidor.','error'));gallery.append(card);}
}
async function detail(f){selected=f;detailExport=null;$('exportOne').disabled=true;$('printOne').disabled=true;const dialog=$('detail'),body=$('detailBody'),d=f.datos??{};const marker=Symbol();dialog.marker=marker;body.replaceChildren(facts([['ID',f.id],['Centro',center(d.centroId)],['Faena',d.tipoFaena],['Empresa',d.empresaBuceo],['Supervisor',f.supervisor],['Profundidad',d.profundidad==null?'—':`${d.profundidad} m`],['Fecha',date(f.creada)],['Estado',state(f)[0]]]));if(!dialog.open)dialog.showModal();const reasons=el('ul');(f.evaluacion?.motivos??[]).forEach(m=>reasons.append(el('li',m)));if(reasons.childElementCount)section(body,'Motivos de evaluación',reasons).open=true;
section(body,'Participantes y salud',table(['Buzo','Función','Salud registrada','Temperatura','Saturación'],(d.participantes??[]).map(p=>[diver(p.buzoId),p.funcion,p.saludRegistrada?'Sí':'No',p.temperatura,p.saturacion])));
section(body,'AST',facts([['Entiende AST',d.astEntiende?'Sí':'No'],['Permisos',d.astPermisos?'Sí':'No']]));section(body,'Pasos AST',table(['Descripción','Control'],(d.pasos??[]).map(p=>[p.descripcion,p.medidaControl])));
section(body,'Checklist TPR-24',table(['Ítem','Buzo','Estado','Observación'],(d.items??[]).map(i=>[i.nombre,i.participanteId?diver(i.participanteId):'General',i.estado,i.observacion])));
section(body,'Bitácora post-inmersión',table(['Buzo','Profundidad (m)','Tiempo (min)','Descenso (m/min)','Ascenso (m/min)','Condición','Observaciones'],(f.bitacoras??[]).map(b=>[diver(b.buzoId),b.postProfundidad,b.postTiempo,b.postVelDescenso,b.postVelAscenso,b.postCondicion,b.observaciones])));
const gallery=el('div','Cargando evidencias…','gallery');section(body,'Evidencias fotográficas',gallery).open=true;const attempts=el('div','Cargando intentos…');section(body,'Auditoría de aprobación',attempts);const revisiones=el('div','Cargando revisiones…');section(body,'Revisión del jefe de centro',revisiones).open=true;const prefix=`/faenas/${encodeURIComponent(f.id)}`;const results=await Promise.allSettled([get(prefix+'/evidencias'),get(prefix+'/intentos'),get(prefix+'/revision')]);if(dialog.marker!==marker)return;detailExport={faena:f,evidencias:results[0].status==='fulfilled'?uniquePhotos(results[0].value):null,intentos:results[1].status==='fulfilled'?results[1].value:null,revision:results[2].status==='fulfilled'?results[2].value:null};$('exportOne').disabled=false;$('printOne').disabled=false;gallery.replaceChildren();if(results[0].status==='fulfilled'){renderPhotos(gallery,results[0].value,d,prefix);}else gallery.append(el('p','No se pudieron recuperar las evidencias.','error'));revisiones.replaceChildren();if(results[2].status==='fulfilled'){const r=results[2].value;revisiones.append(el('p',r.estado==='CONFORME'?'Apto para la faena':r.estado.replaceAll('_',' '),'muted'));revisiones.append(table(['Fecha','Responsable','Acción','Comentario'],(r.eventos??[]).map(e=>[date(e.fecha),e.responsable,e.accion,e.comentario])));}else revisiones.append(el('p','No se pudo consultar la revisión.','error'));attempts.replaceChildren(results[1].status==='fulfilled'?table(['Fecha','Responsable','Resultado','Motivos'],results[1].value.map(i=>[date(i.fecha),i.responsable,i.evaluacion?.resultado,(i.evaluacion?.motivos??[]).join(' · ')])):el('p','No se pudo consultar la auditoría.','error'));}
document.querySelectorAll('nav button').forEach(b=>b.addEventListener('click',()=>{tab=b.dataset.tab;document.querySelectorAll('nav button').forEach(x=>x.classList.toggle('active',x===b));$('search').value='';$('diverFilter').value='';render();}));$('search').addEventListener('input',render);$('filter').addEventListener('change',render);$('refresh').addEventListener('click',refresh);$('close').addEventListener('click',()=>$('detail').close());$('exportCsv').addEventListener('click',()=>{const rows=[['ID','Centro','Tipo de faena','Fecha','Supervisor','Empresa','Estado'],...visibleFaenas.map(f=>[f.id,center(f.datos?.centroId),f.datos?.tipoFaena,date(f.creada),f.supervisor,f.datos?.empresaBuceo,state(f)[0]])];AquaExport.download('aquacheck-faenas.csv',AquaExport.csv(rows),'text/csv;charset=utf-8');});
$('exportOne').addEventListener('click',()=>{if(detailExport)AquaExport.download('faena-'+AquaExport.filename(selected.id)+'.json',JSON.stringify(detailExport,null,2),'application/json');});
$('printOne').addEventListener('click',async()=>{if(!selected||!detailExport)return;const dialog=$('detail'),marker=dialog.marker,button=$('printOne');button.disabled=true;const sections=[...$('detailBody').querySelectorAll('details')];const previous=sections.map(d=>d.open);sections.forEach(d=>d.open=true);try{await Promise.all([...$('detailBody').querySelectorAll('img')].map(i=>{i.loading='eager';return i.decode().catch(()=>{});}));if(dialog.marker!==marker||!dialog.open)return;window.print();}finally{sections.forEach((d,i)=>d.open=previous[i]);if(dialog.marker===marker)button.disabled=false;}});
async function openDiver(b=null){
    if(savingDiver||!catalogAvailable)return;
    diverEditing=b;
    const form=$('diverForm'),dialog=$('diverDialog');form.reset();
    $('diverTitle').textContent=b?'Editar ficha de buzo':'Registrar nuevo buzo';
    $('diverError').hidden=true;$('saveDiver').disabled=true;
    $('diverName').readOnly=!!b;$('diverCompany').disabled=true;
    $('diverIdentityHelp').textContent=b?'Nombre y empresa se conservan para mantener la identidad de las faenas ya registradas.':'Verifica el nombre y la empresa antes de guardar; no podrán cambiarse desde la ficha.';
    $('diverCompany').replaceChildren(el('option','Cargando empresas…'));$('diverCompany').firstChild.value='';
    if(b){$('diverName').value=b.nombre;$('diverCategory').value=b.categoria;$('diverAge').value=b.edad??'';$('diverImc').value=b.imc??'';$('diverScore').value=b.notaEscuela??'';$('diverExam').value=b.examenVigente==null?'':String(b.examenVigente);$('diverStress').value=b.testEsfuerzo==null?'':String(b.testEsfuerzo);$('diverRestriction').value=b.restriccion??'';}
    const marker=Symbol();dialog.marker=marker;dialog.showModal();
    try{
        const companies=b?[b.empresa]:await get('/panel/empresas');
        if(dialog.marker!==marker||!dialog.open)return;
        const placeholder=el('option','Seleccionar empresa');placeholder.value='';
        $('diverCompany').replaceChildren(placeholder,...companies.map(v=>{const o=el('option',v);o.value=v;return o;}));
        $('diverCompany').value=b?.empresa??'';$('diverCompany').disabled=!!b;$('saveDiver').disabled=false;
    }catch(e){if(dialog.marker===marker&&dialog.open)diverError('No se pudo cargar el catálogo de empresas. Cierra la ficha y vuelve a intentar.');}
}
function diverError(message){$('diverError').hidden=false;$('diverError').textContent=message;}
function closeDiver(){if(!savingDiver){$('diverDialog').marker=null;$('diverDialog').close();}}
function diverPayload(){
    const nombre=diverEditing?diverEditing.nombre:$('diverName').value.trim();
    if(nombre.trim().length<5)throw new Error('Ingresa el nombre completo.');
    const edad=Number($('diverAge').value),imc=Number($('diverImc').value),nota=Number($('diverScore').value);
    if(!Number.isInteger(edad)||edad<18||edad>70||!Number.isFinite(imc)||imc<=0||!Number.isInteger(nota)||nota<0||nota>100)throw new Error('Revisa edad, IMC y puntaje.');
    return {nombre,empresa:$('diverCompany').value,categoria:$('diverCategory').value,edad,imc,notaEscuela:nota,examenVigente:$('diverExam').value==='true',testEsfuerzo:$('diverStress').value==='true',restriccion:$('diverRestriction').value.trim()};
}
async function saveDiver(event){
    event.preventDefault();if(savingDiver||!$('diverForm').reportValidity())return;
    if($('saveDiver').disabled)return;
    let body;try{body=diverPayload();}catch(e){diverError(e.message);return;}
    const existing=diverEditing;const path='/panel/buzos'+(existing?'/'+encodeURIComponent(existing.id):'');
    savingDiver=true;$('saveDiver').disabled=true;$('saveDiver').textContent='Guardando…';$('cancelDiver').disabled=true;$('cancelDiverTop').disabled=true;$('diverError').hidden=true;
    try{
        const r=await fetch(api+path,{method:existing?'PUT':'POST',credentials:'same-origin',headers:{'Content-Type':'application/json','X-AquaCheck-Panel':'1'},body:JSON.stringify(body)});
        if(!r.ok){const errors={400:'Revisa los datos de la ficha.',401:'La sesión de administrador no es válida.',403:'No tienes permiso para guardar fichas.',404:'La ficha ya no está disponible.',409:'La identidad ya existe o no se puede modificar. Actualiza el catálogo antes de continuar.'};throw new Error(errors[r.status]??'No se pudo confirmar el guardado. Actualiza el listado antes de volver a intentar.');}
        const saved=await r.json();if(saved.id==null)throw new Error('No se pudo confirmar el guardado. Actualiza el listado.');
        data.buzos=data.buzos.filter(b=>b.id!==saved.id).concat(saved);render();metrics();
        $('notice').className='';$('notice').textContent=existing?'Ficha actualizada correctamente.':'Buzo registrado correctamente. Se descargará en Android en la próxima actualización.';
        $('diverDialog').marker=null;$('diverDialog').close();
    }catch(e){diverError(e instanceof TypeError?'Error de conexión. Actualiza el catálogo antes de reintentar; el servidor podría haber guardado la ficha.':e.message);}
    finally{savingDiver=false;$('saveDiver').disabled=false;$('saveDiver').textContent='Guardar ficha';$('cancelDiver').disabled=false;$('cancelDiverTop').disabled=false;}
}
$('newDiver').addEventListener('click',()=>openDiver());
$('cancelDiver').addEventListener('click',closeDiver);$('cancelDiverTop').addEventListener('click',closeDiver);
$('diverDialog').addEventListener('cancel',e=>{if(savingDiver)e.preventDefault();else $('diverDialog').marker=null;});
$('diverForm').addEventListener('submit',saveDiver);
function openDeleteDiver(b){
    if(deletingDiver||savingDiver||!catalogAvailable)return;
    diverToDelete=b;$('deleteDiverName').textContent=b.nombre;$('deleteDiverError').hidden=true;$('deleteDiverDialog').showModal();
}
function closeDeleteDiver(){if(!deletingDiver){diverToDelete=null;$('deleteDiverDialog').close();}}
function deleteError(status){return ({400:'No se puede eliminar esta ficha.',401:'La sesión ya no es válida.',403:'No tienes permiso para eliminar buzos.',404:'La ficha ya no existe. Actualiza el catálogo.',409:'El buzo está asociado a una faena. Su ficha debe conservarse para el historial.'})[status]??'No se pudo confirmar la eliminación. Actualiza el catálogo antes de reintentar.';}
async function deleteDiver(){
    if(deletingDiver||!diverToDelete)return;
    const b=diverToDelete;deletingDiver=true;$('confirmDeleteDiver').disabled=true;$('cancelDeleteDiver').disabled=true;$('confirmDeleteDiver').textContent='Eliminando…';$('deleteDiverError').hidden=true;
    try{
        const r=await fetch(api+'/panel/buzos/'+encodeURIComponent(b.id),{method:'DELETE',credentials:'same-origin',headers:{'X-AquaCheck-Panel':'1'}});
        if(r.status!==204)throw new Error(deleteError(r.status));
        ++generation;data.buzos=data.buzos.filter(x=>x.id!==b.id);$('deleteDiverDialog').close();diverToDelete=null;
        await refresh();$('notice').textContent='Ficha eliminada. '+$('notice').textContent;
    }catch(e){$('deleteDiverError').hidden=false;$('deleteDiverError').textContent=e instanceof TypeError?'Error de conexión. Actualiza el catálogo antes de reintentar.':e.message;}
    finally{deletingDiver=false;$('confirmDeleteDiver').disabled=false;$('cancelDeleteDiver').disabled=false;$('confirmDeleteDiver').textContent='Eliminar buzo';render();}
}
$('diverFilter').addEventListener('change',render);
$('exportDivers').addEventListener('click',()=>{if(!catalogAvailable||!visibleBuzos.length)return;const rows=[['ID','Nombre','Empresa','Categoría'],...visibleBuzos.map(b=>[b.id,b.nombre,b.empresa,categories[b.categoria]??b.categoria])];AquaExport.download('aquacheck-buzos.csv',AquaExport.csv(rows),'text/csv;charset=utf-8');});
$('cancelDeleteDiver').addEventListener('click',closeDeleteDiver);
$('deleteDiverDialog').addEventListener('cancel',e=>{if(deletingDiver)e.preventDefault();else diverToDelete=null;});
$('confirmDeleteDiver').addEventListener('click',deleteDiver);
refresh();
