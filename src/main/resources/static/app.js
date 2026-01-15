// src/main/resources/static/app.js

const pretty = (obj) => JSON.stringify(obj, null, 2);

function setText(id, text) {
  document.getElementById(id).textContent = text || '';
}

function clearAreas(prefix) {
  setText(`${prefix}-raw`, '');
  setText(`${prefix}-access`, '');
  setText(`${prefix}-id`, '');
  setText(`${prefix}-refresh`, '');
}

function base64UrlDecode(input) {
  try {
    let s = input.replace(/-/g, '+').replace(/_/g, '/');
    const pad = s.length % 4;
    if (pad) s += '='.repeat(4 - pad);
    const str = atob(s);
    // decodeURIComponent trick for UTF-8
    return decodeURIComponent(Array.prototype.map.call(str, c =>
      '%' + ('00' + c.charCodeAt(0).toString(16)).slice(-2)
    ).join(''));
  } catch (e) {
    return null;
  }
}

function decodeJwt(token) {
  if (!token) return null;
  const parts = token.split('.');
  if (parts.length !== 3) return { error: 'Not a JWT or malformed token' };
  const [h, p, sig] = parts;
  const headerJson = base64UrlDecode(h);
  const payloadJson = base64UrlDecode(p);
  if (!headerJson || !payloadJson) {
    return { error: 'Unable to base64url-decode token' };
  }
  try {
    return {
      header: JSON.parse(headerJson),
      payload: JSON.parse(payloadJson),
      signature: sig
    };
  } catch (e) {
    return { error: 'Failed to parse token JSON', detail: String(e) };
  }
}

async function doPost(url, body) {
  const res = await fetch(url, {
    method: 'POST',
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify(body || {})
  });
  const text = await res.text();
  let json;
  try { json = JSON.parse(text); } catch { json = { raw: text }; }
  return { status: res.status, json, rawText: text };
}

// --- ROPC ---
async function submitRopc(ev) {
  ev.preventDefault();
  clearAreas('ropc');

  const username = document.getElementById('ropc-username').value.trim();
  const password = document.getElementById('ropc-password').value;
  const scope = document.getElementById('ropc-scope').value.trim();

  const { status, json, rawText } = await doPost('/auth/password', { username, password, scope });

  setText('ropc-raw', `${status}\n\n${pretty(json)}`);

  const at = decodeJwt(json.access_token);
  const it = decodeJwt(json.id_token);
  const rt = decodeJwt(json.refresh_token);

  setText('ropc-access', at ? pretty(at) : 'No access_token');
  setText('ropc-id', it ? pretty(it) : 'No id_token');
  setText('ropc-refresh', rt ? pretty(rt) : 'No refresh_token');
}

function clearRopc() {
  document.getElementById('form-ropc').reset();
  clearAreas('ropc');
}

// --- Client Credentials ---
async function submitClient(ev) {
  ev.preventDefault();
  clearAreas('cc');

  const scope = document.getElementById('cc-scope').value.trim();
  const { status, json, rawText } = await doPost('/auth/client', scope ? { scope } : {});

  setText('cc-raw', `${status}\n\n${pretty(json)}`);

  const at = decodeJwt(json.access_token);
  const it = decodeJwt(json.id_token);
  const rt = decodeJwt(json.refresh_token);

  setText('cc-access', at ? pretty(at) : 'No access_token');
  setText('cc-id', it ? pretty(it) : 'No id_token');
  setText('cc-refresh', rt ? pretty(rt) : 'No refresh_token');
}

function clearCc() {
  document.getElementById('form-client').reset();
  clearAreas('cc');
}
