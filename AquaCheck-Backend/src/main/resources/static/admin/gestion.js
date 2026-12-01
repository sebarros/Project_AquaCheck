"use strict";
const $ = id => document.getElementById(id), base = '/api/v1/panel/gestion';
let centros = [], usuarios = [], kind = '', current = null;
function node(tag, text) {
    const n = document.createElement(tag);
    if (text != null)n.textContent = text;
    return n;
}
async function request(path, method = 'GET', body) {
    const r = await fetch(base + path, {
        method, cache:'no-store', credentials:'same-origin', headers: {
            'X-AquaCheck-Panel':'1', 'Content-Type':'application/json'
        }, body:body?JSON.stringify(body):undefined
        });
    if (!r.ok)throw Error('HTTP ' + r.status);
    return r.json();
}
function tabla(headers, rows) {
    const t = node('table'), h = node('thead'), hr = node('tr');
    headers.forEach(x => hr.append(node('th', x)));
    h.append(hr);
    t.append(h);
    const b = node('tbody');
    rows.forEach(row => {
        const tr = node('tr');
        row.forEach(x => {
            const td = node('td');
            td.append(x instanceof Node?x:document.createTextNode(String(x ?? '—')));
            tr.append(td)
            });
        b.append(tr)
        });
    t.append(b);
    return t;
}
function boton(label, fn) {
    const b = node('button', label);
    b.onclick = fn;
    return b;
}
async function refresh() {
    $('statusG').textContent = 'Consultando catálogo…';
    try {
        [centros, usuarios] = await Promise.all([request('/centros'), request('/usuarios')]);
        $('users').replaceChildren(tabla(['Usuario', 'Nombre', 'Rol', 'Centro', 'Estado', 'Acciones'],
                usuarios.map(u => [u.usuario, u.nombre, u.rol, centros.find(c => c.id === u.centroId)?.nombre,
                u.activo?'Activa':'Desactivada', boton('Editar', () => open('usuario', u))])));
        $('centers').replaceChildren(tabla(['ID', 'Centro', 'Región', 'Acciones'], centros.map(c => [c.id,
                c.nombre, c.region, accionesCentro(c)])));
        $('statusG').textContent = 'Información actualizada';
    } catch (e) {
        $('statusG').textContent = 'No se pudo consultar el catálogo: ' + e.message;
    }
}
function field(id, title, value = '', type = 'text', options) {
    const l = node('label', title), i = node(options?'select':'input');
    i.id = id;
    if (options) {
        options.forEach(([v, t]) => i.add(new Option(t, v)));
    } else { i.type = type;
    }i.value = value ?? '';
    l.append(i);
    $('fields').append(l);
    return i;
}
function open(k, obj) {
    kind = k;
    current = obj;
    $('fields').replaceChildren();
    $('formError').textContent = '';
    $('formTitle').textContent = (obj?'Editar ':'Registrar ') + (k === 'usuario'?'cuenta':'centro');
    if (k === 'usuario') {
        const u = field('usuario', 'Usuario', obj?.usuario);
        u.required = true;
        u.disabled = !!obj;
        field('nombre', 'Nombre', obj?.nombre).required = true;
        field('rol', 'Rol', obj?.rol ?? 'SUPERVISOR', 'text', [['SUPERVISOR', 'Supervisor'], ['JEFE_CENTRO',
                'Jefe de centro'], ['ADMIN', 'Administrador web']]);
        field('centro', 'Centro asignado', obj?.centroId ?? '', 'text', [['', 'Sin asignar'], ...centros.map(c => [c.id,
                c.nombre])]);
        field('activo', 'Estado', String(obj?.activo ?? true), 'text', [['true', 'Activa'], ['false',
                'Desactivada']]);
        const p = field('clave', obj?'Nueva contraseña (opcional)':'Contraseña', '', 'password');
        p.required = !obj;
        p.minLength = 8;
        p.autocomplete = 'new-password';
    } else {
        field('nombre', 'Nombre de centro', obj?.nombre).required = true;
        field('region', 'Región', obj?.region ?? 'Los Lagos').required = true;
    }
    $('formDialog').showModal();
}
$('formG').onsubmit = async e => {
    e.preventDefault();
    const b = e.submitter;
    b.disabled = true;
    try {
        const body = kind === 'usuario'? {
            usuario:$('usuario').value, nombre:$('nombre').value, rol:$('rol').value, centroId:$('centro').value?Number($('centro').value):null, activo:$('activo').value === 'true', clave:$('clave').value
        }: { nombre:$('nombre').value, region:$('region').value };
        const path = kind === 'usuario'?'/usuarios':'/centros';
        await request(path + (current?'/' + encodeURIComponent(current.usuario ?? current.id):''), current?'PUT':'POST',
            body);
        $('formDialog').close();
        await refresh();
    } catch (e) {
        $('formError').textContent = 'No se pudo guardar: ' + e.message;
    } finally { b.disabled = false;
    }
};
$('cancelG').onclick = () => $('formDialog').close();
$('newUser').onclick = () => open('usuario', null);
$('newCenter').onclick = () => open('centro', null);
$('refreshG').onclick = refresh;
const modulo = new URLSearchParams(location.search).get('modulo') === 'centros' ? 'centros' : 'usuarios';
$('usersModule').hidden = modulo !== 'usuarios';
$('centersModule').hidden = modulo !== 'centros';
$('gestionTitle').textContent = modulo === 'centros' ? 'Gestión de centros' : 'Gestión de usuarios';
document.querySelector(`[data-module="${modulo}"]`)?.classList.add('active');
refresh();

function accionesCentro(c) {
    const fila = node('div'); fila.className = 'row-actions';
    fila.append(boton('Editar', () => open('centro', c)), boton('Comprobación portuaria', () => abrirPuerto(c)));
    return fila;
}
async function abrirPuerto(c) {
    $('puertoCentro').textContent = c.nombre;
    $('puertoEstado').value = ''; $('puertoMotivo').value = ''; $('puertoError').textContent = ''; $('puertoActual').textContent = 'Consultando estado…';
    $('puertoForm').dataset.centro = String(c.id);
    $('puertoDialog').showModal();
    try {
        const resp = await fetch('/api/v1/puertos/' + encodeURIComponent(c.id), {cache:'no-store',credentials:'same-origin'});
        if (!resp.ok) throw Error('HTTP ' + resp.status);
        const dato = await resp.json();
        if ($('puertoForm').dataset.centro === String(c.id)) $('puertoActual').textContent = (dato.estado || 'DESCONOCIDO') + ' · ' + (dato.fecha ? new Date(dato.fecha).toLocaleString('es-CL') : 'Sin fecha');
    } catch (e) { $('puertoActual').textContent = 'No se pudo consultar la última comprobación.'; }
}
$('cancelPuerto').onclick = () => $('puertoDialog').close();
$('puertoForm').onsubmit = async e => {
    e.preventDefault(); const b = e.submitter; b.disabled = true;
    try {
        const resp = await fetch('/api/v1/puertos/' + encodeURIComponent($('puertoForm').dataset.centro), {method:'POST',credentials:'same-origin',headers:{'X-AquaCheck-Panel':'1','Content-Type':'application/json'},body:JSON.stringify({estado:$('puertoEstado').value,motivo:$('puertoMotivo').value.trim()})});
        if (!resp.ok) throw Error('HTTP ' + resp.status);
        $('puertoDialog').close(); $('statusG').textContent = 'Comprobación portuaria registrada.';
    } catch(e) { $('puertoError').textContent = 'No se pudo guardar: ' + e.message; } finally { b.disabled = false; }
};
