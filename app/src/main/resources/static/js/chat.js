(function () {
  const conversationId = document.body.dataset.conversationId;
  const log = document.getElementById('log');
  const form = document.getElementById('form');
  const input = document.getElementById('text');
  const errorBox = document.getElementById('error');
  const seen = new Set();

  const labels = { customer: 'Cliente', bot: 'Asistente', seller: 'Vendedor' };

  function show(m) {
    if (seen.has(m.id)) return;
    seen.add(m.id);
    const div = document.createElement('div');
    div.className = 'msg ' + m.role;
    const who = document.createElement('span');
    who.className = 'who';
    who.textContent = (labels[m.role] || m.role) + ' · ' + new Date(m.createdAt).toLocaleTimeString();
    const body = document.createElement('span');
    body.textContent = m.content;          // textContent: nunca se interpreta como HTML
    div.append(who, body);
    log.appendChild(div);
    log.scrollTop = log.scrollHeight;
  }

  const client = new StompJs.Client({
    brokerURL: (location.protocol === 'https:' ? 'wss://' : 'ws://') + location.host + '/ws',
    reconnectDelay: 5000,
    onConnect: () => {
      client.subscribe('/topic/conversations/' + conversationId, f => show(JSON.parse(f.body)));
      client.subscribe('/user/queue/errors', f => { errorBox.textContent = f.body; });
      // Historial después de suscribirse, para no perder mensajes entre ambos pasos
      fetch('/api/chat/conversations/' + conversationId + '/messages')
        .then(r => r.ok ? r.json() : Promise.reject(r.statusText))
        .then(list => list.forEach(show))
        .catch(e => { errorBox.textContent = 'No se pudo cargar el historial: ' + e; });
    },
    onStompError: f => { errorBox.textContent = f.headers['message'] || 'Error de conexión'; },
    onWebSocketClose: () => { errorBox.textContent = 'Reconectando…'; }
  });
  client.activate();

  form.addEventListener('submit', e => {
    e.preventDefault();
    const content = input.value.trim();
    if (!content || !client.connected) return;
    errorBox.textContent = '';
    client.publish({
      destination: '/app/conversations/' + conversationId + '/send',
      body: JSON.stringify({ content })
    });
    input.value = '';
  });
})();
