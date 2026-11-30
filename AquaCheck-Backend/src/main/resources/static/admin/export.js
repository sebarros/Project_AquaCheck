'use strict';
const AquaExport = (() => {
    function cell(value) {
        let s = String(value ?? '');
        if (/^[\s]*[=+@-]/.test(s) || /^[\t\r\n]/.test(s)) s = "'" + s;
        return '"' + s.replace(/"/g, '""') + '"';
    }
    function csv(rows) {
        return '\uFEFF' + rows.map(row => row.map(cell).join(';')).join('\r\n');
    }
    function filename(id) {
        return String(id ?? 'registro').replace(/[^a-zA-Z0-9_-]/g, '_').slice(0, 80) || 'registro';
    }
    function download(name, content, type) {
        const url = URL.createObjectURL(new Blob([content], { type }));
        const a = document.createElement('a');
        a.href = url;
        a.download = name;
        document.body.append(a);
        a.click();
        a.remove();
        setTimeout(() => URL.revokeObjectURL(url), 1000);
    }
    return { csv, filename, download };
    })();
if (typeof module !== 'undefined') module.exports = AquaExport;
