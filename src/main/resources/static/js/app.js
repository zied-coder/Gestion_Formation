(function () {
  'use strict';
  var root = document.documentElement;

  // ---- Mode jour / nuit (memorise dans le navigateur) ----
  document.querySelectorAll('[data-theme-toggle]').forEach(function (btn) {
    btn.addEventListener('click', function () {
      var next = root.getAttribute('data-bs-theme') === 'dark' ? 'light' : 'dark';
      root.setAttribute('data-bs-theme', next);
      try { localStorage.setItem('theme', next); } catch (e) { /* ignore */ }
    });
  });

  // ---- Menu lateral (mobile) ----
  var sidebar = document.getElementById('sidebar');
  var backdrop = document.getElementById('backdrop');
  function toggleSidebar(open) {
    if (!sidebar) return;
    sidebar.classList.toggle('open', open);
    if (backdrop) backdrop.classList.toggle('show', open);
  }
  document.querySelectorAll('[data-sidebar-toggle]').forEach(function (b) {
    b.addEventListener('click', function () { toggleSidebar(!sidebar.classList.contains('open')); });
  });
  if (backdrop) backdrop.addEventListener('click', function () { toggleSidebar(false); });

  // ---- Confirmation avant suppression (message traduit) ----
  document.querySelectorAll('form[data-confirm]').forEach(function (f) {
    f.addEventListener('submit', function (e) {
      if (!window.confirm(f.getAttribute('data-confirm'))) e.preventDefault();
    });
  });

  // ---- Filtre instantane des tableaux ----
  document.querySelectorAll('input[data-table-filter]').forEach(function (input) {
    input.addEventListener('input', function () {
      var q = input.value.trim().toLowerCase();
      document.querySelectorAll(input.getAttribute('data-table-filter') + ' tbody tr[data-row]').forEach(function (r) {
        r.style.display = r.textContent.toLowerCase().indexOf(q) > -1 ? '' : 'none';
      });
    });
  });

  // ---- Copier un texte (ex. jeton JWT) dans le presse-papiers ----
  document.querySelectorAll('[data-copy]').forEach(function (btn) {
    btn.addEventListener('click', function () {
      var source = document.querySelector(btn.getAttribute('data-copy'));
      if (!source) return;
      var texte = source.value || source.textContent;
      var label = btn.querySelector('span');
      var initial = label ? label.textContent : '';
      function fait() {
        if (!label) return;
        label.textContent = btn.getAttribute('data-copied') || initial;
        setTimeout(function () { label.textContent = initial; }, 1600);
      }
      if (navigator.clipboard && window.isSecureContext) {
        navigator.clipboard.writeText(texte).then(fait);
      } else {
        source.classList.remove('visually-hidden');
        source.select();
        try { document.execCommand('copy'); fait(); } catch (e) { /* ignore */ }
        source.classList.add('visually-hidden');
      }
    });
  });

  // ---- Afficher / masquer le mot de passe ----
  document.querySelectorAll('[data-toggle-password]').forEach(function (btn) {
    btn.addEventListener('click', function () {
      var input = document.getElementById(btn.getAttribute('data-toggle-password'));
      if (!input) return;
      var show = input.type === 'password';
      input.type = show ? 'text' : 'password';
      var icon = btn.querySelector('i');
      if (icon) icon.className = show ? 'bi bi-eye-slash' : 'bi bi-eye';
    });
  });

  // ---- Force du mot de passe + regles + correspondance ----
  var pw = document.querySelector('input[data-pw-new]');
  if (pw) {
    var meter = document.getElementById('pwMeter');
    var label = document.getElementById('pwLabel');
    var confirm = document.querySelector('input[data-pw-confirm]');
    var matchMsg = document.getElementById('pwMatch');
    var rules = {
      length: function (v) { return v.length >= 8; },
      upper: function (v) { return /[A-Z]/.test(v); },
      lower: function (v) { return /[a-z]/.test(v); },
      digit: function (v) { return /\d/.test(v); }
    };
    function evaluate() {
      var v = pw.value, score = 0;
      Object.keys(rules).forEach(function (k) {
        var ok = rules[k](v);
        var li = document.querySelector('[data-rule="' + k + '"]');
        if (li) {
          li.classList.toggle('ok', ok);
          var i = li.querySelector('i');
          if (i) i.className = ok ? 'bi bi-check-circle-fill' : 'bi bi-circle';
        }
        if (ok) score++;
      });
      if (/[^A-Za-z0-9]/.test(v) && v.length >= 10) score++;
      var level = v.length === 0 ? '' : (score <= 2 ? 'weak' : (score <= 4 ? 'medium' : 'strong'));
      if (meter) meter.className = 'pw-meter ' + level;
      if (label) label.textContent = level ? label.getAttribute('data-' + level) : '';
      checkMatch();
    }
    function checkMatch() {
      if (!confirm || !matchMsg) return;
      if (!confirm.value) { matchMsg.textContent = ''; return; }
      var same = confirm.value === pw.value;
      matchMsg.textContent = same ? matchMsg.getAttribute('data-ok') : matchMsg.getAttribute('data-ko');
      matchMsg.style.color = same ? '#16a34a' : '#dc2626';
    }
    pw.addEventListener('input', evaluate);
    if (confirm) confirm.addEventListener('input', checkMatch);
    evaluate();
  }
})();
