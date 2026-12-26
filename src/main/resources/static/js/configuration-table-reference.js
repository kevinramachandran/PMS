(function (document) {
    'use strict';

    var tables = [
        ['gembaWalkConfigSearch', 'gembaWalkConfigRecordsBody'],
        ['abnormalityReportingConfigSearch', 'abnormalityReportingRecordsBody'],
        ['gembaKaizenConfigSearch', 'gembaKaizenConfigRecordsBody'],
        ['carlexConfigSearch', 'carlexRecordsBody'],
        ['gembaScheduleConfigSearch', 'gembaConfigTableBody'],
        ['trainingScheduleConfigSearch', 'trainingScheduleConfigTableBody']
    ];

    function filterRows(input, body) {
        var query = input.value.trim().toLocaleLowerCase();
        Array.prototype.forEach.call(body.rows, function (row) {
            var placeholder = row.classList.contains('placeholder-row') || row.querySelector('td[colspan]');
            var values = Array.prototype.map.call(row.querySelectorAll('input, select, textarea'), function (control) {
                return control.tagName === 'SELECT' ? (control.options[control.selectedIndex] || {}).text || '' : control.value;
            }).join(' ');
            row.hidden = !placeholder && query !== '' && !(row.textContent + ' ' + values).toLocaleLowerCase().includes(query);
        });
    }

    tables.forEach(function (entry) {
        var input = document.getElementById(entry[0]);
        var body = document.getElementById(entry[1]);
        if (!input || !body) return;

        input.addEventListener('input', function () { filterRows(input, body); });
        new MutationObserver(function () { filterRows(input, body); }).observe(body, { childList: true, subtree: true });
    });

    function tableData(tableId) {
        var table = document.getElementById(tableId);
        if (!table) return null;
        var columns = Array.prototype.map.call(table.tHead.rows[0].cells, function (cell) { return cell.textContent.trim(); });
        var rows = Array.prototype.filter.call(table.tBodies[0].rows, function (row) {
            return !row.hidden && !row.classList.contains('placeholder-row') && !row.querySelector('td[colspan]');
        }).map(function (row) {
            return Array.prototype.map.call(row.cells, function (cell) {
                var values = Array.prototype.map.call(cell.querySelectorAll('input, select, textarea'), function (control) {
                    return control.tagName === 'SELECT' ? (control.options[control.selectedIndex] || {}).text || '' : control.value;
                }).filter(Boolean);
                return [cell.textContent.trim()].concat(values).filter(Boolean).join(' ');
            });
        });
        return { columns: columns, rows: rows };
    }

    function exportTable(tableId, title, filename, format) {
        var data = tableData(tableId);
        if (!data || !data.rows.length) {
            if (window.PmsFeedback) window.PmsFeedback.show('There are no rows to export.', 'info');
            return;
        }
        if (format === 'pdf') {
            if (!window.PmsReport || typeof window.PmsReport.generate !== 'function') {
                if (window.PmsFeedback) window.PmsFeedback.show('PDF export is unavailable. Refresh the page and try again.', 'error');
                return;
            }
            window.PmsReport.generate({ title: title, orientation: 'landscape', columns: data.columns, rows: data.rows, filename: filename + '.pdf' });
        } else {
            downloadCsv(data, filename + '.csv');
        }
    }

    function downloadCsv(data, filename) {
        function quote(value) {
            var text = String(value == null ? '' : value);
            return /[",\r\n]/.test(text) ? '"' + text.replace(/"/g, '""') + '"' : text;
        }
        var contents = [data.columns].concat(data.rows).map(function (row) { return row.map(quote).join(','); }).join('\r\n');
        var url = URL.createObjectURL(new Blob(['\uFEFF' + contents], { type: 'text/csv;charset=utf-8;' }));
        var link = document.createElement('a');
        link.href = url;
        link.download = filename;
        document.body.appendChild(link);
        link.click();
        link.remove();
        setTimeout(function () { URL.revokeObjectURL(url); }, 1000);
    }

    [
        ['issueBoardConfigCsvBtn', 'issueBoardConfigTable', 'Issue Board', 'issue-board', 'csv'],
        ['issueBoardConfigPdfBtn', 'issueBoardConfigTable', 'Issue Board', 'issue-board', 'pdf'],
        ['gembaScheduleConfigCsvBtn', 'gembaConfigTable', 'Gemba Walk Schedule', 'gemba-walk-schedule', 'csv'],
        ['gembaScheduleConfigPdfBtn', 'gembaConfigTable', 'Gemba Walk Schedule', 'gemba-walk-schedule', 'pdf'],
        ['trainingScheduleConfigCsvBtn', 'trainingScheduleConfigTable', 'Training Schedule', 'training-schedule', 'csv'],
        ['trainingScheduleConfigPdfBtn', 'trainingScheduleConfigTable', 'Training Schedule', 'training-schedule', 'pdf']
    ].forEach(function (entry) {
        var button = document.getElementById(entry[0]);
        if (button) button.addEventListener('click', function () { exportTable(entry[1], entry[2], entry[3], entry[4]); });
    });
})(document);
