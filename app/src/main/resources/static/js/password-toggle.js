// Agrega un botón "Mostrar / Ocultar" junto a cada campo de contraseña de la página.
(function () {
  var style = document.createElement('style');
  style.textContent =
    '.pw-wrap{display:flex;gap:6px;align-items:center}' +
    '.pw-wrap input{flex:1;min-width:0}' +
    '.pw-toggle{padding:8px 10px;font-size:14px;cursor:pointer;white-space:nowrap}';
  document.head.appendChild(style);

  document.querySelectorAll('input[type="password"]').forEach(function (input) {
    var wrap = document.createElement('div');
    wrap.className = 'pw-wrap';
    input.parentNode.insertBefore(wrap, input);
    wrap.appendChild(input);

    var btn = document.createElement('button');
    btn.type = 'button';
    btn.className = 'pw-toggle';
    btn.textContent = 'Mostrar';
    btn.setAttribute('aria-label', 'Mostrar u ocultar la contraseña');
    btn.addEventListener('click', function () {
      var hidden = input.type === 'password';
      input.type = hidden ? 'text' : 'password';
      btn.textContent = hidden ? 'Ocultar' : 'Mostrar';
    });
    wrap.appendChild(btn);
  });
})();
