#!/usr/bin/env node
/*
 * Однократный импорт экспорта старого кабинета в новый бэкенд.
 *
 * Использование:
 *   node tools/import-legacy.mjs poverka-export.json http://localhost:8080
 *
 * Учётные данные сотрудника задаются переменными окружения:
 *   VNIIM_LOGIN=operator VNIIM_PASSWORD=********
 *
 * Скрипт логинится, получает cookie сессии и отправляет данные в
 * POST /api/admin/legacy-import. Пароли пользователей не переносятся.
 */
import { readFile } from 'node:fs/promises';

const file = process.argv[2];
const baseUrl = (process.argv[3] || process.env.VNIIM_URL || 'http://localhost:8080').replace(/\/+$/, '');
const login = process.env.VNIIM_LOGIN || 'operator';
const password = process.env.VNIIM_PASSWORD;

if (!password) {
  console.error('Задайте пароль сотрудника переменной окружения VNIIM_PASSWORD.');
  console.error('  VNIIM_PASSWORD=******** node tools/import-legacy.mjs poverka-export.json');
  process.exit(2);
}

if (!file) {
  console.error('Укажите путь к poverka-export.json:');
  console.error('  node tools/import-legacy.mjs poverka-export.json http://localhost:8080');
  process.exit(2);
}

const payload = JSON.parse(await readFile(file, 'utf8'));

function normalizeOrder(order) {
  return {
    customerEmail: order.customerEmail || '',
    number: order.number,
    createdAt: order.createdAt,
    workType: order.workType || 'poverka',
    requestType: order.requestType || 'once',
    contactName: order.contactName || 'Не указано',
    contactEmail: order.contactEmail || order.customerEmail || '',
    contactPhone: order.contactPhone || '',
    comment: order.comment || '',
    status: order.status || 'received',
    items: (order.items || []).map((item) => ({
      name: item.name,
      type: item.type || '',
      modification: item.modification || '',
      qtySets: item.qtySets == null ? '' : String(item.qtySets),
      serials: (item.serials || []).filter(Boolean),
      service: item.service || 'poverka',
      year: item.year == null ? '' : String(item.year),
      regNumber: item.regNumber || '',
      areaId: item.areaId || '',
      accuracyClass: item.accuracyClass || '',
      range: item.range || '',
      completeness: item.completeness || '',
      verificationType: item.verificationType || 'periodic',
      etalon: Boolean(item.etalon),
      attested: Boolean(item.attested),
      transferMethod: item.transferMethod || 'pickup',
      transport: item.transport || null,
      urgency: item.urgency == null ? 'normal' : String(item.urgency),
      manufacturer: item.manufacturer || '',
      mpi: item.mpi || ''
    }))
  };
}

const body = {
  orders: (payload.orders || []).map(normalizeOrder),
  support: (payload.support || []).map((ticket) => ({
    customerEmail: ticket.customerEmail || '',
    subject: ticket.subject || '',
    message: ticket.message || '',
    status: ticket.status || 'new',
    createdAt: ticket.createdAt
  }))
};

async function main() {
  const loginResponse = await fetch(baseUrl + '/api/auth/login', {
    method: 'POST',
    headers: { 'Content-Type': 'application/json', Accept: 'application/json' },
    body: JSON.stringify({ login, password })
  });

  if (!loginResponse.ok) {
    throw new Error('Не удалось войти сотрудником: HTTP ' + loginResponse.status);
  }

  const setCookies = typeof loginResponse.headers.getSetCookie === 'function'
    ? loginResponse.headers.getSetCookie()
    : [loginResponse.headers.get('set-cookie')].filter(Boolean);
  const cookie = setCookies.map((value) => value.split(';')[0]).join('; ');

  const response = await fetch(baseUrl + '/api/admin/legacy-import', {
    method: 'POST',
    headers: {
      'Content-Type': 'application/json',
      Accept: 'application/json',
      Cookie: cookie
    },
    body: JSON.stringify(body)
  });

  const text = await response.text();
  let data = null;
  try {
    data = text ? JSON.parse(text) : null;
  } catch {
    data = text;
  }

  if (!response.ok) {
    console.error('Импорт не выполнен: HTTP ' + response.status);
    console.error(typeof data === 'string' ? data : JSON.stringify(data, null, 2));
    process.exit(1);
  }

  console.log('Импорт завершён:');
  console.log('  заявок: ' + data.importedOrders + ' импортировано, ' + data.skippedOrders + ' пропущено');
  console.log('  обращений: ' + data.importedTickets + ' импортировано, ' + data.skippedTickets + ' пропущено');
  if (data.messages && data.messages.length) {
    console.log('Сообщения:');
    data.messages.forEach((message) => console.log('  - ' + message));
  }
}

main().catch((error) => {
  console.error(error.message);
  process.exit(1);
});
