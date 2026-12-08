/*
 * Экспорт данных старого кабинета заказчика (localStorage) в JSON.
 *
 * Как пользоваться:
 *   1. Откройте старый кабинет заказчика (например, http://localhost:3000).
 *   2. F12 → Console → вставьте весь этот файл → Enter.
 *   3. Браузер скачает poverka-export.json.
 *
 * Пароли НЕ экспортируются: в старом кабинете они хранились как PBKDF2-хэш,
 * а новый сервер использует BCrypt. Заказчики регистрируются заново с той же почтой.
 */
(() => {
  'use strict';

  const read = (key) => {
    try {
      return JSON.parse(localStorage.getItem(key) || 'null');
    } catch {
      return null;
    }
  };

  const users = read('poverka.users') || [];
  const emailById = Object.fromEntries(users.map((user) => [user.id, user.email]));
  const orderStatuses = read('vniim.work.statuses') || {};
  const supportStatuses = read('vniim.work.supportStatuses') || {};

  const orders = (read('poverka.orders') || []).map((order) => ({
    customerEmail: emailById[order.userId] || '',
    number: order.number,
    createdAt: order.createdAt,
    workType: order.workType,
    requestType: order.requestType,
    contactName: order.contactName,
    contactEmail: order.contactEmail,
    contactPhone: order.contactPhone,
    comment: order.comment,
    status: (orderStatuses[order.id] && orderStatuses[order.id].status) || order.status,
    items: (order.items || []).map((item) => ({
      name: item.name,
      type: item.type,
      modification: item.modification,
      qtySets: item.qtySets == null ? '' : String(item.qtySets),
      serials: item.serials || (item.serial ? [item.serial] : []),
      service: item.service,
      year: item.year == null ? '' : String(item.year),
      regNumber: item.regNumber,
      areaId: item.areaId,
      accuracyClass: item.accuracyClass,
      range: item.range,
      completeness: item.completeness,
      verificationType: item.verificationType,
      etalon: Boolean(item.etalon),
      attested: Boolean(item.attested),
      transferMethod: item.transferMethod,
      transport: item.transport || null,
      urgency: item.urgency == null ? 'normal' : String(item.urgency),
      manufacturer: item.manufacturer,
      mpi: item.mpi
    }))
  }));

  const support = (read('poverka.support') || []).map((ticket) => ({
    customerEmail: emailById[ticket.userId] || '',
    subject: ticket.subject,
    message: ticket.message,
    status: (supportStatuses[ticket.id] && supportStatuses[ticket.id].status) || ticket.status,
    createdAt: ticket.createdAt
  }));

  const payload = {
    exportedAt: new Date().toISOString(),
    source: location.origin,
    users: users.map((user) => ({ id: user.id, email: user.email, inn: user.inn, name: user.name })),
    orders,
    support
  };

  const blob = new Blob([JSON.stringify(payload, null, 2)], { type: 'application/json' });
  const link = document.createElement('a');
  link.href = URL.createObjectURL(blob);
  link.download = 'poverka-export.json';
  document.body.appendChild(link);
  link.click();
  link.remove();
  setTimeout(() => URL.revokeObjectURL(link.href), 10000);

  console.log('Экспортировано заявок: ' + orders.length + ', обращений: ' + support.length);
  console.log('Файл poverka-export.json сохранён в загрузки.');
  if (orders.some((order) => !order.customerEmail)) {
    console.warn('У части заявок не найден email заказчика — проверьте массив users.');
  }
})();
