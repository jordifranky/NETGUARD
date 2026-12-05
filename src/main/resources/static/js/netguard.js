(function () {
  'use strict';

  // Menu movil
  var btn = document.getElementById('menuToggle');
  var sidebar = document.getElementById('sidebar');
  var backdrop = document.getElementById('sidebarBackdrop');
  function toggleSidebar(forceClose) {
    if (!sidebar) { return; }
    var open = forceClose ? false : !sidebar.classList.contains('open');
    sidebar.classList.toggle('open', open);
    if (backdrop) { backdrop.classList.toggle('show', open); }
  }
  if (btn && sidebar) {
    btn.addEventListener('click', function () { toggleSidebar(false); });
  }
  if (backdrop) {
    backdrop.addEventListener('click', function () { toggleSidebar(true); });
  }

  // Confirmacion de acciones
  var confirmModalEl = document.getElementById('ngConfirmModal');
  var confirmMessageEl = document.getElementById('ngConfirmMessage');
  var confirmAcceptBtn = document.getElementById('ngConfirmAccept');
  var pendingForm = null;
  var confirmModal = confirmModalEl && typeof bootstrap !== 'undefined'
    ? new bootstrap.Modal(confirmModalEl) : null;

  if (confirmAcceptBtn) {
    confirmAcceptBtn.addEventListener('click', function () {
      if (pendingForm) {
        var formToSubmit = pendingForm;
        pendingForm = null;
        if (confirmModal) { confirmModal.hide(); }
        formToSubmit.dataset.confirmed = 'true';
        formToSubmit.submit();
      }
    });
  }

  document.querySelectorAll('form[data-confirm]').forEach(function (form) {
    form.addEventListener('submit', function (e) {
      if (form.dataset.confirmed === 'true') { return; }
      var msg = form.getAttribute('data-confirm');
      if (confirmModal && confirmMessageEl) {
        e.preventDefault();
        pendingForm = form;
        confirmMessageEl.textContent = msg;
        confirmModal.show();
      } else if (!window.confirm(msg)) {
        e.preventDefault();
      }
    });
  });

  // Modal JSON
  var jsonModalEl = document.getElementById('ngJsonModal');
  var jsonModalBody = document.getElementById('ngJsonModalBody');
  var jsonModalMeta = document.getElementById('ngJsonModalMeta');
  var jsonModal = jsonModalEl && typeof bootstrap !== 'undefined'
    ? new bootstrap.Modal(jsonModalEl) : null;

  document.querySelectorAll('[data-json-view]').forEach(function (trigger) {
    trigger.addEventListener('click', function () {
      if (!jsonModal || !jsonModalBody) { return; }
      var raw = trigger.getAttribute('data-raw-json') || '{}';
      var meta = trigger.getAttribute('data-event-meta') || '';
      try {
        jsonModalBody.textContent = JSON.stringify(JSON.parse(raw), null, 2);
      } catch (err) {
        jsonModalBody.textContent = raw;
      }
      if (jsonModalMeta) { jsonModalMeta.textContent = meta; }
      jsonModal.show();
    });
  });

  // Copiar JSON
  document.querySelectorAll('[data-copy-target]').forEach(function (copyBtn) {
    copyBtn.addEventListener('click', function () {
      var target = document.getElementById(copyBtn.getAttribute('data-copy-target'));
      if (!target || !navigator.clipboard) { return; }
      navigator.clipboard.writeText(target.textContent).then(function () {
        var original = copyBtn.textContent;
        copyBtn.textContent = 'Copiado';
        setTimeout(function () { copyBtn.textContent = original; }, 1500);
      });
    });
  });

  // Dropzone EVE JSON
  var dropzone = document.getElementById('eveDropzone');
  var fileInput = document.getElementById('eveFileInput');
  var fileNameLabel = document.getElementById('eveFileName');
  if (dropzone && fileInput) {
    fileInput.addEventListener('change', function () {
      if (fileNameLabel && fileInput.files && fileInput.files.length > 0) {
        fileNameLabel.textContent = 'Archivo seleccionado: ' + fileInput.files[0].name;
      }
    });
    ['dragenter', 'dragover'].forEach(function (evt) {
      dropzone.addEventListener(evt, function (e) {
        e.preventDefault();
        dropzone.classList.add('dragover');
      });
    });
    ['dragleave', 'drop'].forEach(function (evt) {
      dropzone.addEventListener(evt, function (e) {
        e.preventDefault();
        dropzone.classList.remove('dragover');
      });
    });
    dropzone.addEventListener('drop', function (e) {
      if (e.dataTransfer && e.dataTransfer.files && e.dataTransfer.files.length > 0) {
        fileInput.files = e.dataTransfer.files;
        if (fileNameLabel) {
          fileNameLabel.textContent = 'Archivo seleccionado: ' + e.dataTransfer.files[0].name;
        }
      }
    });
  }

  // Plantillas simulador
  document.querySelectorAll('[data-preset]').forEach(function (button) {
    button.addEventListener('click', function () {
      var p = JSON.parse(button.getAttribute('data-preset'));
      Object.keys(p).forEach(function (name) {
        var field = document.getElementById(name);
        if (!field) { return; }
        if (field.type === 'checkbox') { field.checked = !!p[name]; } else { field.value = p[name]; }
      });
    });
  });

  // Graficos del dashboard
  var chartCanvas = document.getElementById('eventsChart');
  if (!chartCanvas || typeof Chart === 'undefined') { return; }

  var electric = '#2563eb';
  var navy = '#0f233f';
  var days = 7;

  var eventsChart = new Chart(chartCanvas, {
    type: 'bar',
    data: {
      labels: [],
      datasets: [
        { label: 'Suricata', data: [], backgroundColor: electric, borderRadius: 4 },
        { label: 'Simulados', data: [], backgroundColor: '#94a3b8', borderRadius: 4 }
      ]
    },
    options: {
      responsive: true,
      maintainAspectRatio: false,
      scales: {
        x: { stacked: true, grid: { display: false } },
        y: { stacked: true, beginAtZero: true, ticks: { precision: 0 } }
      },
      plugins: { legend: { position: 'bottom' } }
    }
  });

  var sevColors = { LOW: '#0284c7', MEDIUM: '#d97706', HIGH: '#ea580c', CRITICAL: '#dc2626' };
  var sevLabels = { LOW: 'Baja', MEDIUM: 'Media', HIGH: 'Alta', CRITICAL: 'Crítica' };
  var sevChart = new Chart(document.getElementById('severityChart'), {
    type: 'doughnut',
    data: { labels: [], datasets: [{ data: [], backgroundColor: [], borderWidth: 0 }] },
    options: { responsive: true, maintainAspectRatio: false, cutout: '62%', plugins: { legend: { position: 'bottom' } } }
  });

  var incidentsCanvas = document.getElementById('incidentsChart');
  var incidentsChart = incidentsCanvas ? new Chart(incidentsCanvas, {
    type: 'line',
    data: {
      labels: [],
      datasets: [
        {
          label: 'Total alertas',
          data: [],
          borderColor: electric,
          backgroundColor: 'rgba(37, 99, 235, 0.12)',
          fill: true,
          tension: 0.3,
          pointRadius: 3
        },
        {
          label: 'Críticas / Altas',
          data: [],
          borderColor: '#dc2626',
          backgroundColor: 'rgba(220, 38, 38, 0.08)',
          fill: true,
          tension: 0.3,
          pointRadius: 3
        }
      ]
    },
    options: {
      responsive: true,
      maintainAspectRatio: false,
      scales: {
        x: { grid: { display: false } },
        y: { beginAtZero: true, ticks: { precision: 0 } }
      },
      plugins: { legend: { position: 'bottom' } }
    }
  }) : null;

  var eventTypesCanvas = document.getElementById('eventTypesChart');
  var eventTypesChart = eventTypesCanvas ? new Chart(eventTypesCanvas, {
    type: 'bar',
    data: {
      labels: [],
      datasets: [{
        label: 'Cantidad',
        data: [],
        backgroundColor: [navy, electric, '#0284c7', '#64748b', '#475569'],
        borderRadius: 4
      }]
    },
    options: {
      indexAxis: 'y',
      responsive: true,
      maintainAspectRatio: false,
      scales: {
        x: { beginAtZero: true, ticks: { precision: 0 } },
        y: { grid: { display: false } }
      },
      plugins: { legend: { display: false } }
    }
  }) : null;

  function loadEvents() {
    fetch('/api/dashboard/events-chart?days=' + days, { credentials: 'same-origin' })
      .then(function (r) { return r.json(); })
      .then(function (d) {
        eventsChart.data.labels = d.labels;
        eventsChart.data.datasets[0].data = d.suricata;
        eventsChart.data.datasets[1].data = d.simulated;
        eventsChart.update();
      });
  }

  function loadIncidents() {
    if (!incidentsChart) { return; }
    fetch('/api/dashboard/incidents-chart?days=' + days, { credentials: 'same-origin' })
      .then(function (r) { return r.json(); })
      .then(function (d) {
        incidentsChart.data.labels = d.labels;
        incidentsChart.data.datasets[0].data = d.total;
        incidentsChart.data.datasets[1].data = d.criticalHigh;
        incidentsChart.update();
      });
  }

  function loadSummary() {
    fetch('/api/dashboard/summary', { credentials: 'same-origin' })
      .then(function (r) { return r.json(); })
      .then(function (s) {
        document.querySelectorAll('[data-kpi]').forEach(function (el) {
          var key = el.getAttribute('data-kpi');
          if (s[key] !== undefined) { el.textContent = s[key]; }
        });

        var keys = Object.keys(s.alertsBySeverity || {});
        sevChart.data.labels = keys.map(function (k) { return sevLabels[k]; });
        sevChart.data.datasets[0].data = keys.map(function (k) { return s.alertsBySeverity[k]; });
        sevChart.data.datasets[0].backgroundColor = keys.map(function (k) { return sevColors[k]; });
        sevChart.update();

        var emptySev = keys.every(function (k) { return s.alertsBySeverity[k] === 0; });
        var sevEmptyEl = document.getElementById('severityEmpty');
        if (sevEmptyEl) { sevEmptyEl.classList.toggle('d-none', !emptySev); }

        if (eventTypesChart && s.eventsByType) {
          var types = Object.keys(s.eventsByType);
          eventTypesChart.data.labels = types;
          eventTypesChart.data.datasets[0].data = types.map(function (t) { return s.eventsByType[t]; });
          eventTypesChart.update();
          var typesEmptyEl = document.getElementById('eventTypesEmpty');
          if (typesEmptyEl) { typesEmptyEl.classList.toggle('d-none', types.length > 0); }
        }
      });
  }

  document.querySelectorAll('[data-days]').forEach(function (b) {
    b.addEventListener('click', function () {
      days = parseInt(b.getAttribute('data-days'), 10);
      document.querySelectorAll('[data-days]').forEach(function (x) { x.classList.remove('active'); });
      b.classList.add('active');
      loadEvents();
      loadIncidents();
    });
  });

  loadEvents();
  loadIncidents();
  loadSummary();
  setInterval(function () { loadEvents(); loadIncidents(); loadSummary(); }, 15000);
})();
