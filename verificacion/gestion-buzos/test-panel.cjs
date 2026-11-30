const fs = require('node:fs'), vm = require('node:vm'), assert = require('node:assert/strict');
const source = fs.readFileSync(process.argv[2], 'utf8');
const fields = {};
const get = id => fields[id] ?? (fields[id] = { value:'', addEventListener() {} });
const ctx = vm.createContext({
    document: { getElementById:get, querySelectorAll:() => [] }, console, Number, Error
    });
// Prevent initial network request; evaluate the full script and test actual form serialization.
vm.runInContext(source.replace(/refresh\(\);\s*$/, ''), ctx);
const set = (id, value) => get(id).value = String(value);
Object.entries({
    diverName:'  Buzo ficticio de prueba  ', diverCompany:'Buceo Austral Ltda.', diverCategory:'INTERMEDIO', diverAge:48, diverImc:24.5, diverScore:86, diverExam:'true', diverStress:'false', diverRestriction:'  Observación  '
    }).forEach(([id, value]) => set(id, value));
function payload() {
    return JSON.parse(JSON.stringify(vm.runInContext('diverPayload()', ctx)));
}
let n = 0;
function test(label, fn) {
    fn();
    n++;
    console.log('OK ' + label)
}
test('Nombre y restricciones normalizados', () => {
    assert.equal(payload().nombre, 'Buzo ficticio de prueba');
    assert.equal(payload().restriccion, 'Observación');
    });
test('Números y booleanos enviados con tipo correcto', () => {
    let v = payload();
    assert.equal(v.edad, 48);
    assert.equal(v.imc, 24.5);
    assert.equal(v.notaEscuela, 86);
    assert.equal(v.examenVigente, true);
    assert.equal(v.testEsfuerzo, false);
    });
test('Identidad fija en edición', () => {
    vm.runInContext('diverEditing={nombre:"Buzo original"}', ctx);
    set('diverName', 'Otro nombre');
    assert.equal(payload().nombre, 'Buzo original');
    vm.runInContext('diverEditing=null', ctx);
    set('diverName', 'Buzo ficticio de prueba');
    });
test('Nombre corto', () => {
    set('diverName', 'AB');
    assert.throws(payload);
    set('diverName', 'Buzo ficticio de prueba');
    });
test('Edad fuera de rango', () => {
    for (const v of [17, 71, 30.5]) {
        set('diverAge', v);
        assert.throws(payload);
    }
    set('diverAge', 48);
    });
test('IMC inválido', () => {
    for (const v of [0, -1, 'NaN', 'Infinity']) {
        set('diverImc', v);
        assert.throws(payload);
    }
    set('diverImc', 24.5);
    });
test('Puntaje fuera de rango', () => {
    for (const v of [-1, 101, 50.5]) {
        set('diverScore', v);
        assert.throws(payload);
    }
    set('diverScore', 0);
    assert.equal(payload().notaEscuela, 0);
    });
console.log(`${n}/${n} comprobaciones superadas`);
