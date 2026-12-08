// Слой данных кабинета сотрудника.
// Заявки, обращения и статусы живут в БД, а не в localStorage.
window.StaffStore = (function () {
  'use strict';

  const PROFILE_KEY = 'vniim.staff.profile';
  const API_BASE = window.VNIIM_API_BASE !== undefined
    ? window.VNIIM_API_BASE
    : ((location.port === '3000' || location.port === '3001') ? 'http://localhost:8080' : '');
  const STATUSES = ['received', 'in_progress', 'done'];
  const SUPPORT_STATUSES = ['new', 'closed'];

  class ApiError extends Error {
    constructor(status, code, message) {
      super(message);
      this.name = 'ApiError';
      this.status = status;
      this.code = code;
    }
  }

  function readProfile() {
    try {
      const raw = localStorage.getItem(PROFILE_KEY);
      return raw ? JSON.parse(raw) : null;
    } catch {
      return null;
    }
  }

  function saveProfile(user) {
    try {
      localStorage.setItem(PROFILE_KEY, JSON.stringify(user));
    } catch {
      // ignore
    }
  }

  function clearProfile() {
    try {
      localStorage.removeItem(PROFILE_KEY);
    } catch {
      // ignore
    }
  }

  async function request(path, options) {
    const opts = options || {};
    const init = {
      method: opts.method || 'GET',
      credentials: 'include',
      headers: { Accept: 'application/json' }
    };
    if (opts.body !== undefined) {
      init.headers['Content-Type'] = 'application/json';
      init.body = JSON.stringify(opts.body);
    }

    let response;
    try {
      response = await fetch(API_BASE + path, init);
    } catch {
      throw new ApiError(0, 'NETWORK_ERROR', 'Сервер недоступен. Проверьте соединение и попробуйте ещё раз.');
    }

    const text = await response.text();
    let data = null;
    if (text) {
      try {
        data = JSON.parse(text);
      } catch {
        data = null;
      }
    }

    if (response.status === 401) {
      if (opts.redirectOn401 !== false) {
        clearProfile();
        if (!/\/index\.html$/.test(location.pathname) && location.pathname !== '/') {
          window.location.replace('index.html');
        }
      }
      throw new ApiError(401, 'UNAUTHORIZED', (data && data.message) || 'Сессия истекла. Войдите снова.');
    }

    if (!response.ok) {
      const fallback = response.status === 403
        ? 'Недостаточно прав для этой операции.'
        : response.status === 500
          ? 'Ошибка сервера. Попробуйте позже.'
          : 'Не удалось выполнить запрос.';
      throw new ApiError(
        response.status,
        (data && data.code) || 'ERROR',
        (data && data.message) || fallback
      );
    }

    return data;
  }

  async function refresh() {
    try {
      const user = await request('/api/auth/me', { redirectOn401: false });
      if (user && user.role === 'STAFF') {
        saveProfile(user);
        return user;
      }
      clearProfile();
      return null;
    } catch (error) {
      if (error.status === 401) {
        clearProfile();
        return null;
      }
      return me();
    }
  }

  function me() {
    const user = readProfile();
    return user && user.role === 'STAFF' ? user : null;
  }

  async function login(loginValue, password) {
    try {
      const user = await request('/api/auth/login', {
        method: 'POST',
        body: { login: String(loginValue || '').trim(), password: String(password || '') },
        redirectOn401: false
      });
      if (!user || user.role !== 'STAFF') {
        await logout();
        return { ok: false, error: 'Доступ только для сотрудников приёмной.' };
      }
      saveProfile(user);
      return { ok: true };
    } catch (error) {
      return { ok: false, error: error.message };
    }
  }

  async function logout() {
    try {
      await request('/api/auth/logout', { method: 'POST', redirectOn401: false });
    } catch {
      // ignore
    }
    clearProfile();
  }

  async function orders() {
    const list = await request('/api/orders');
    return Array.isArray(list) ? list : [];
  }

  async function setStatus(orderId, status) {
    if (!STATUSES.includes(status)) {
      return { ok: false, error: 'Неизвестный статус заявки.' };
    }
    try {
      await request('/api/orders/' + encodeURIComponent(orderId) + '/status', {
        method: 'PATCH',
        body: { status }
      });
      return { ok: true };
    } catch (error) {
      return { ok: false, error: error.message };
    }
  }

  async function supportRequests() {
    const list = await request('/api/support');
    return Array.isArray(list) ? list : [];
  }

  async function setSupportStatus(ticketId, status) {
    if (!SUPPORT_STATUSES.includes(status)) {
      return { ok: false, error: 'Неизвестный статус обращения.' };
    }
    try {
      await request('/api/support/' + encodeURIComponent(ticketId) + '/status', {
        method: 'PATCH',
        body: { status }
      });
      return { ok: true };
    } catch (error) {
      return { ok: false, error: error.message };
    }
  }

  function stats(list) {
    const counts = { total: list.length, received: 0, in_progress: 0, done: 0 };
    list.forEach((order) => {
      if (counts[order.status] != null) counts[order.status] += 1;
    });
    return counts;
  }

  return {
    statuses: STATUSES,
    supportStatuses: SUPPORT_STATUSES,
    login,
    logout,
    refresh,
    me,
    orders,
    setStatus,
    supportRequests,
    setSupportStatus,
    stats
  };
})();
