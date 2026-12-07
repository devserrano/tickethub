// Prueba de humo: un usuario revisa que los endpoints principales respondan.
// Uso: k6 run -e EMAIL=usuario@tickethub.local -e PASSWORD=... k6/smoke-test.js
import http from 'k6/http';
import { check, sleep } from 'k6';

const BASE = __ENV.BASE_URL || 'http://localhost:8080';
const json = { 'Content-Type': 'application/json' };

export const options = {
  vus: 1,
  iterations: 5,
  thresholds: {
    http_req_failed: ['rate<0.01'],
    http_req_duration: ['p(95)<500'],
  },
};

export function setup() {
  const res = http.post(`${BASE}/auth/login`, JSON.stringify({ email: __ENV.EMAIL, password: __ENV.PASSWORD }), { headers: json });
  check(res, { 'login 200': (r) => r.status === 200 });
  return { token: res.json('token') };
}

export default function (data) {
  const auth = { headers: { ...json, Authorization: `Bearer ${data.token}` } };
  check(http.get(`${BASE}/actuator/health`), { 'health 200': (r) => r.status === 200 });
  check(http.get(`${BASE}/users/me`, auth), { 'perfil 200': (r) => r.status === 200 });
  check(http.get(`${BASE}/categories`, auth), { 'categorías 200': (r) => r.status === 200 });
  check(http.get(`${BASE}/tickets?scope=MINE`, auth), { 'lista de folios 200': (r) => r.status === 200 });
  check(http.get(`${BASE}/dashboard`, auth), { 'dashboard 200': (r) => r.status === 200 });
  sleep(1);
}
