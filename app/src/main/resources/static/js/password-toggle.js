// Agrega un botón con ícono de ojo a cada campo de contraseña (mostrar / ocultar).
(function () {
  var NS = 'http://www.w3.org/2000/svg';

  function icon(id) {
    var svg = document.createElementNS(NS, 'svg');
    svg.setAttribute('class', 'ic');
    var use = document.createElementNS(NS, 'use');
    use.setAttribute('href', '#' + id);
    svg.appendChild(use);
    return svg;
  }

  document.querySelectorAll('input[type="password"]').forEach(function (input) {
    var wrap = document.createElement('span');
    wrap.className = 'pw-wrap';
    input.parentNode.insertBefore(wrap, input);
    wrap.appendChild(input);

    var btn = document.createElement('button');
    btn.type = 'button';
    btn.className = 'pw-btn';
    btn.setAttribute('aria-label', 'Mostrar contraseña');
    btn.setAttribute('aria-pressed', 'false');
    btn.appendChild(icon('i-eye'));
    wrap.appendChild(btn);

    btn.addEventListener('click', function () {
      var show = input.type === 'password';
      input.type = show ? 'text' : 'password';
      btn.setAttribute('aria-label', show ? 'Ocultar contraseña' : 'Mostrar contraseña');
      btn.setAttribute('aria-pressed', show ? 'true' : 'false');
      btn.replaceChildren(icon(show ? 'i-eye-off' : 'i-eye'));
      input.focus();
    });
  });
})();
