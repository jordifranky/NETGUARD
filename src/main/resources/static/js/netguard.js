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
  var confirmTitleEl = document.getElementById('ngConfirmTitle');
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
      var customTitle = form.getAttribute('data-confirm-title') || 'Confirmar acción';
      var customBtn = form.getAttribute('data-confirm-btn') || 'Confirmar';
      var isDanger = form.getAttribute('data-confirm-danger') === 'true';
      if (confirmModal && confirmMessageEl) {
        e.preventDefault();
        pendingForm = form;
        if (confirmTitleEl) { confirmTitleEl.textContent = customTitle; }
        if (confirmAcceptBtn) {
          confirmAcceptBtn.textContent = customBtn;
          confirmAcceptBtn.classList.toggle('btn-danger', isDanger);
          confirmAcceptBtn.classList.toggle('btn-primary', !isDanger);
        }
        confirmMessageEl.textContent = msg;
        confirmModal.show();
      } else if (!window.confirm(msg)) {
        e.preventDefault();
      }
    });
  });

  // Notificacion de bienvenida tras iniciar sesion (no intrusiva)
  try {
    if (sessionStorage.getItem('ng_just_logged_in') === '1') {
      sessionStorage.removeItem('ng_just_logged_in');
      var userBox = document.querySelector('.ng-user[data-user-name]');
      var userName = userBox ? userBox.getAttribute('data-user-name') : '';
      if (userName) {
        var userRole = userBox.getAttribute('data-user-role') || '';
        var toast = document.createElement('div');
        toast.className = 'ng-toast';
        toast.setAttribute('role', 'status');
        toast.setAttribute('aria-live', 'polite');

        var iconWrap = document.createElement('span');
        iconWrap.className = 'ng-toast-icon';
        iconWrap.setAttribute('aria-hidden', 'true');
        iconWrap.innerHTML = '<svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2"><path d="M20 6 9 17l-5-5"/></svg>';

        var copy = document.createElement('div');
        copy.className = 'ng-toast-copy';
        var title = document.createElement('strong');
        title.textContent = 'Bienvenido, ' + userName;
        var sub = document.createElement('span');
        sub.textContent = userRole ? 'Sesión iniciada · ' + userRole : 'Sesión iniciada correctamente';
        copy.append(title, sub);

        var closeBtn = document.createElement('button');
        closeBtn.type = 'button';
        closeBtn.className = 'ng-toast-close';
        closeBtn.setAttribute('aria-label', 'Cerrar aviso');
        closeBtn.textContent = '×';
        closeBtn.addEventListener('click', function () { toast.remove(); });

        toast.append(iconWrap, copy, closeBtn);
        document.body.appendChild(toast);

        setTimeout(function () {
          toast.classList.add('is-leaving');
          setTimeout(function () { toast.remove(); }, 250);
        }, 4500);
      }
    }
  } catch (err) { /* sessionStorage no disponible */ }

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

  var teal = '#0f6b72';
  var obsidian = '#14181f';
  var stone = '#a8a296';
  var crimson = '#b91c1c';
  var tickColor = '#6b665d';
  var gridColor = 'rgba(20, 24, 31, 0.08)';
  var days = 7;

  Chart.defaults.font.family = '"DM Sans", "Segoe UI", system-ui, sans-serif';
  Chart.defaults.font.size = 11.5;
  Chart.defaults.color = tickColor;

  var tooltipStyle = {
    backgroundColor: '#101318',
    titleColor: '#f8f6f1',
    bodyColor: '#d5cfc4',
    borderColor: 'rgba(255, 255, 255, 0.12)',
    borderWidth: 1,
    padding: 10,
    cornerRadius: 8,
    displayColors: true,
    boxPadding: 4
  };

  function makeLineGrad(ctx, r, g, b) {
    var grad = ctx.createLinearGradient(0, 0, 0, 240);
    grad.addColorStop(0, 'rgba(' + r + ',' + g + ',' + b + ', 0.22)');
    grad.addColorStop(1, 'rgba(' + r + ',' + g + ',' + b + ', 0.0)');
    return grad;
  }

  var eventsChart = new Chart(chartCanvas, {
    type: 'bar',
    data: {
      labels: [],
      datasets: [
        { label: 'Suricata', data: [], backgroundColor: teal, borderRadius: 5, maxBarThickness: 28 },
        { label: 'Simulados', data: [], backgroundColor: stone, borderRadius: 5, maxBarThickness: 28 }
      ]
    },
    options: {
      responsive: true,
      maintainAspectRatio: false,
      scales: {
        x: { stacked: true, grid: { display: false }, border: { display: false } },
        y: {
          stacked: true,
          beginAtZero: true,
          ticks: { precision: 0 },
          grid: { color: gridColor, tickLength: 0 },
          border: { display: false, dash: [4, 4] }
        }
      },
      plugins: {
        legend: { position: 'bottom', labels: { usePointStyle: true, pointStyle: 'circle', boxWidth: 8, padding: 16 } },
        tooltip: tooltipStyle
      }
    }
  });

  var sevColors = { LOW: '#0369a1', MEDIUM: '#ca8a04', HIGH: '#c2410c', CRITICAL: '#b91c1c' };
  var sevLabels = { LOW: 'Baja', MEDIUM: 'Media', HIGH: 'Alta', CRITICAL: 'Crítica' };
  var sevChart = new Chart(document.getElementById('severityChart'), {
    type: 'doughnut',
    data: { labels: [], datasets: [{ data: [], backgroundColor: [], borderColor: '#fcfbf9', borderWidth: 2.5 }] },
    options: {
      responsive: true,
      maintainAspectRatio: false,
      cutout: '68%',
      plugins: {
        legend: { position: 'bottom', labels: { usePointStyle: true, pointStyle: 'circle', boxWidth: 8, padding: 14 } },
        tooltip: tooltipStyle
      }
    }
  });

  var incidentsCanvas = document.getElementById('incidentsChart');
  var incidentsCtx = incidentsCanvas ? incidentsCanvas.getContext('2d') : null;
  var incidentsChart = incidentsCanvas ? new Chart(incidentsCanvas, {
    type: 'line',
    data: {
      labels: [],
      datasets: [
        {
          label: 'Total alertas',
          data: [],
          borderColor: teal,
          backgroundColor: incidentsCtx ? makeLineGrad(incidentsCtx, 15, 107, 114) : 'rgba(15, 107, 114, 0.14)',
          borderWidth: 2.2,
          fill: true,
          tension: 0.32,
          pointRadius: 3,
          pointHoverRadius: 5,
          pointBackgroundColor: '#fcfbf9',
          pointBorderColor: teal,
          pointBorderWidth: 2
        },
        {
          label: 'Críticas / Altas',
          data: [],
          borderColor: crimson,
          backgroundColor: incidentsCtx ? makeLineGrad(incidentsCtx, 185, 28, 28) : 'rgba(185, 28, 28, 0.1)',
          borderWidth: 2.2,
          fill: true,
          tension: 0.32,
          pointRadius: 3,
          pointHoverRadius: 5,
          pointBackgroundColor: '#fcfbf9',
          pointBorderColor: crimson,
          pointBorderWidth: 2
        }
      ]
    },
    options: {
      responsive: true,
      maintainAspectRatio: false,
      scales: {
        x: { grid: { display: false }, border: { display: false } },
        y: {
          beginAtZero: true,
          ticks: { precision: 0 },
          grid: { color: gridColor, tickLength: 0 },
          border: { display: false }
        }
      },
      plugins: {
        legend: { position: 'bottom', labels: { usePointStyle: true, pointStyle: 'circle', boxWidth: 8, padding: 16 } },
        tooltip: tooltipStyle
      }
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
        backgroundColor: [obsidian, teal, '#0369a1', '#a16207', '#78716c'],
        borderRadius: 5,
        maxBarThickness: 22
      }]
    },
    options: {
      indexAxis: 'y',
      responsive: true,
      maintainAspectRatio: false,
      scales: {
        x: { beginAtZero: true, ticks: { precision: 0 }, grid: { color: gridColor, tickLength: 0 }, border: { display: false } },
        y: { grid: { display: false }, border: { display: false } }
      },
      plugins: { legend: { display: false }, tooltip: tooltipStyle }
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
