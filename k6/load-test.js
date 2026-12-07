// Prueba de carga: usuarios consultando y creando folios al mismo tiempo.
// Uso: k6 run -e EMAIL=usuario@tickethub.local -e PASSWORD=... k6/load-test.js
// Para probar contra Railway: -e BASE_URL=https://tickethub-production-b2841789.up.railway.app
import http from 'k6/http';
import { check, sleep } from 'k6';

const BASE = __ENV.BASE_URL || 'http://localhost:8080';
const json = { 'Content-Type': 'application/json' };

export const options = {
  stages: [
    { duration: '30s', target: 20 },
    { duration: '1m', target: 20 },
    { duration: '15s', target: 0 },
  ],
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<500'],
  },
};

export function setup() {
  const login = http.post(`${BASE}/auth/login`, JSON.stringify({ email: __ENV.EMAIL, password: __ENV.PASSWORD }), { headers: json });
  const token = login.json('token');
  const cats = http.get(`${BASE}/categories`, { headers: { Authorization: `Bearer ${token}` } });
  return { token, categoria: cats.json('0.id') };
}

export default function (data) {
  const auth = { headers: { ...json, Authorization: `Bearer ${data.token}` } };

  check(http.get(`${BASE}/tickets?scope=MINE&page=0&size=10`, auth), { 'lista 200': (r) => r.status === 200 });
  check(http.get(`${BASE}/dashboard`, auth), { 'dashboard 200': (r) => r.status === 200 });

  // Una de cada diez iteraciones crea un folio.
  if (Math.random() < 0.1) {
    const body = JSON.stringify({ titulo: 'Prueba de carga K6', descripcion: 'Folio generado por k6.', idCategoria: data.categoria });
    check(http.post(`${BASE}/tickets`, body, auth), { 'crear folio 201': (r) => r.status === 201 });
  }
  sleep(1);
}
