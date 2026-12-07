// Prueba de errores: la API debe rechazar bien lo que está mal hecho.
// Uso: k6 run -e EMAIL=usuario@tickethub.local -e PASSWORD=... k6/error-test.js
import http from 'k6/http';
import { check } from 'k6';

const BASE = __ENV.BASE_URL || 'http://localhost:8080';
const json = { 'Content-Type': 'application/json' };

export const options = {
  vus: 1,
  iterations: 5,
  thresholds: { checks: ['rate==1'] },
};

export function setup() {
  const res = http.post(`${BASE}/auth/login`, JSON.stringify({ email: __ENV.EMAIL, password: __ENV.PASSWORD }), { headers: json });
  return { token: res.json('token') };
}

export default function (data) {
  const auth = { headers: { ...json, Authorization: `Bearer ${data.token}` } };

  check(http.get(`${BASE}/tickets`), { 'sin token: 401': (r) => r.status === 401 });
  check(http.post(`${BASE}/auth/login`, JSON.stringify({ email: __ENV.EMAIL, password: 'incorrecta' }), { headers: json }), { 'contraseña mala: 401': (r) => r.status === 401 });
  check(http.post(`${BASE}/tickets`, JSON.stringify({ titulo: '' }), auth), { 'datos inválidos: 400': (r) => r.status === 400 });
  check(http.get(`${BASE}/tickets/99999999`, auth), { 'folio inexistente: 404': (r) => r.status === 404 });
  check(http.get(`${BASE}/reports/tickets`, auth), { 'reporte sin ser admin: 403': (r) => r.status === 403 });
}
