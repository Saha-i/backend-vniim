// Слой данных личного кабинета заказчика.
// Бизнес-данные и сессия теперь на сервере: браузер хранит только публичный профиль
// для мгновенной отрисовки и отправляет cookie сессии (credentials: 'include').
window.Store = (function () {
  'use strict';

  const PROFILE_KEY = 'vniim.customer.profile';
  const API_BASE = window.VNIIM_API_BASE !== undefined
    ? window.VNIIM_API_BASE
    : ((location.port === '3000' || location.port === '3001') ? 'http://localhost:8080' : '');
  const EMAIL_RE = /^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/;
  const MAX_SERIALS = 30;
  const MIN_SUPPORT_SUBJECT = 3;
  const MAX_SUPPORT_SUBJECT = 120;
  const MIN_SUPPORT_MESSAGE = 10;
  const MAX_SUPPORT_MESSAGE = 2000;
  const MAX_SUPPORT_FILES = 5;
  const MAX_SUPPORT_FILE_SIZE = 10 * 1024 * 1024;
  const MAX_SUPPORT_TOTAL = 25 * 1024 * 1024;
  const MAX_PDF_SIZE = 10 * 1024 * 1024;
  const SUPPORT_MEDIA_RE = /^(image\/|video\/mp4|video\/quicktime|application\/pdf)/;

  class ApiError extends Error {
    constructor(status, code, message, field) {
      super(message);
      this.name = 'ApiError';
      this.status = status;
      this.code = code;
      this.field = field;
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
      // Приватный режим браузера — профиль просто не закэшируется.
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
    if (opts.form !== undefined) {
      init.body = opts.form;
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
        (data && data.message) || fallback,
        data && data.field
      );
    }

    return data;
  }

  async function refresh() {
    try {
      const user = await request('/api/auth/me', { redirectOn401: false });
      if (user && user.role === 'CUSTOMER') {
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
      // Сервер временно недоступен — показываем кэш, данные всё равно не подменяются.
      return me();
    }
  }

  function me() {
    const user = readProfile();
    return user && user.role === 'CUSTOMER' ? user : null;
  }

  /* ---------- справочники (локальные, из data.js) ---------- */

  const digits = (value) => String(value ?? '').replace(/\D/g, '');

  function isValidInn(raw) {
    const inn = digits(raw);
    if (inn.length === 10) {
      const w = [2, 4, 10, 3, 5, 9, 4, 6, 8];
      let sum = 0;
      for (let i = 0; i < 9; i++) sum += Number(inn[i]) * w[i];
      return String(sum % 11 % 10) === inn[9];
    }
    if (inn.length === 12) {
      const w1 = [7, 2, 4, 10, 3, 5, 9, 4, 6, 8];
      const w2 = [3, 7, 2, 4, 10, 3, 5, 9, 4, 6, 8];
      let s1 = 0;
      let s2 = 0;
      for (let i = 0; i < 10; i++) {
        s1 += Number(inn[i]) * w1[i];
        s2 += Number(inn[i]) * w2[i];
      }
      const d11 = s1 % 11 % 10;
      const d12 = (s2 + d11 * w2[10]) % 11 % 10;
      return String(d11) === inn[10] && String(d12) === inn[11];
    }
    return false;
  }

  const demoInns = (limit = 5) =>
    Object.entries(DEMO_COMPANIES)
      .slice(0, limit)
      .map(([inn, c]) => ({ inn, name: c.name }));

  function companyByInn(raw) {
    const inn = digits(raw);
    if (!isValidInn(inn)) {
      return { ok: false, error: 'ИНН не проходит проверку контрольного числа. Проверьте номер.' };
    }
    const company = DEMO_COMPANIES[inn];
    if (!company) {
      return {
        ok: false,
        error: 'В демонстрационной базе нет организации с таким ИНН.',
        demoInns: demoInns(4)
      };
    }
    return {
      ok: true,
      company: {
        inn,
        kind: company.kind,
        name: company.name,
        fullName: company.fullName,
        kpp: company.kpp,
        ogrn: company.ogrn,
        address: company.address,
        director: company.director,
        activity: company.activity
      }
    };
  }

  function approvedType(regNumber) {
    return APPROVED_TYPES[String(regNumber || '').trim()] || null;
  }

  function priceFor(areaId, service) {
    const key = service === 'kalibrovka' ? 'kalibrovka' : 'poverka';
    const byArea = (PRICE_LIST.byArea || {})[areaId];
    if (byArea && Number(byArea[key]) > 0) return Number(byArea[key]);
    return Number((PRICE_LIST.default || {})[key]) || 0;
  }

  /* ---------- регистрация и вход ---------- */

  async function register(data) {
    try {
      const user = await request('/api/auth/register', {
        method: 'POST',
        body: {
          email: String(data.email || '').trim().toLowerCase(),
          password: String(data.password || ''),
          inn: digits(data.inn),
          phone: String(data.phone || ''),
          personName: String(data.personName || '').trim(),
          position: String(data.position || '').trim(),
          mchdNumber: String(data.mchdNumber || '').trim(),
          mchdDate: String(data.mchdDate || '').trim(),
          mchdCenter: String(data.mchdCenter || '').trim(),
          consent: data.consent === true
        },
        redirectOn401: false
      });
      saveProfile(user);
      return { ok: true, user };
    } catch (error) {
      return {
        ok: false,
        error: error.message,
        field: error.field,
        demoInns: error.code === 'CONFLICT' || error.status === 400 ? demoInns(4) : null
      };
    }
  }

  async function login(email, password) {
    try {
      const user = await request('/api/auth/login', {
        method: 'POST',
        body: { login: String(email || '').trim(), password: String(password || '') },
        redirectOn401: false
      });
      saveProfile(user);
      return { ok: true, user };
    } catch (error) {
      return { ok: false, error: error.message, field: error.field };
    }
  }

  async function logout() {
    try {
      await request('/api/auth/logout', { method: 'POST', redirectOn401: false });
    } catch {
      // Сессия могла уже истечь — локальный кэш всё равно очищаем.
    }
    clearProfile();
  }

  /* ---------- файлы ---------- */

  async function checkPdf(file) {
    if (!file) return { ok: false, error: 'Файл не выбран.' };
    const looksPdf = file.type === 'application/pdf' || /\.pdf$/i.test(file.name || '');
    if (!looksPdf) return { ok: false, error: 'Нужен файл в формате PDF.' };
    if (!file.size) return { ok: false, error: 'Файл пустой.' };
    if (file.size > MAX_PDF_SIZE) return { ok: false, error: 'Файл больше 10 МБ — приложите версию меньшего размера.' };
    try {
      const head = new Uint8Array(await file.slice(0, 5).arrayBuffer());
      if (String.fromCharCode(...head) !== '%PDF-') {
        return { ok: false, error: 'Файл не похож на PDF — проверьте, что это сам документ, а не ссылка или картинка.' };
      }
      const tail = new Uint8Array(await file.slice(Math.max(0, file.size - 2048)).arrayBuffer());
      const tailText = new TextDecoder('latin1').decode(tail);
      if (!tailText.includes('%%EOF')) {
        return { ok: false, error: 'Файл не похож на PDF — не найден признак завершения документа.' };
      }
    } catch {
      return { ok: false, error: 'Не удалось прочитать файл.' };
    }
    return { ok: true };
  }

  async function savePowerFile(file) {
    const user = me();
    if (!user) return { ok: false, error: 'Сессия истекла. Войдите заново.' };
    const check = await checkPdf(file);
    if (!check.ok) return check;

    const form = new FormData();
    form.append('file', file, file.name || 'doverennost.pdf');
    try {
      await request('/api/profile/power-of-attorney', { method: 'POST', form });
      const updated = Object.assign({}, user, {
        powerFile: { name: file.name, size: file.size, savedAt: new Date().toISOString() }
      });
      saveProfile(updated);
      return { ok: true, file: { name: file.name, size: file.size } };
    } catch (error) {
      return { ok: false, error: error.message };
    }
  }

  async function powerFile() {
    const user = me();
    if (!user || !user.powerFile) return null;
    try {
      const response = await fetch(API_BASE + '/api/profile/power-of-attorney', {
        credentials: 'include',
        headers: { Accept: 'application/pdf' }
      });
      if (!response.ok) return null;
      const blob = await response.blob();
      return { blob, name: user.powerFile.name, size: blob.size, savedAt: user.powerFile.savedAt };
    } catch {
      return null;
    }
  }

  /* ---------- заявки ---------- */

  async function orders() {
    const list = await request('/api/orders');
    return Array.isArray(list) ? list : [];
  }

  async function createOrder(data) {
    try {
      const order = await request('/api/orders', { method: 'POST', body: data });
      return { ok: true, order };
    } catch (error) {
      return { ok: false, error: error.message, field: error.field };
    }
  }

  /* ---------- поддержка ---------- */

  function checkSupportFile(file) {
    const name = String((file && file.name) || 'файл');
    if (!file || !file.size) return { error: 'Файл «' + name + '» пустой.' };
    if (!SUPPORT_MEDIA_RE.test(String(file.type || ''))) {
      return { error: 'Файл «' + name + '»: приложите фото, видео MP4/MOV или PDF.' };
    }
    if (file.size > MAX_SUPPORT_FILE_SIZE) return { error: 'Файл «' + name + '» больше 10 МБ.' };
    return { ok: true };
  }

  async function addSupportRequest(data) {
    const user = me();
    if (!user) return { ok: false, error: 'Сессия истекла. Войдите заново.' };

    const subject = String(data.subject || '').trim();
    if (subject.length < MIN_SUPPORT_SUBJECT) {
      return { ok: false, error: 'Укажите тему обращения — минимум ' + MIN_SUPPORT_SUBJECT + ' символов.', field: 'subject' };
    }
    if (subject.length > MAX_SUPPORT_SUBJECT) {
      return { ok: false, error: 'Тема — до ' + MAX_SUPPORT_SUBJECT + ' символов.', field: 'subject' };
    }

    const message = String(data.message || '').trim();
    if (message.length < MIN_SUPPORT_MESSAGE) {
      return { ok: false, error: 'Опишите проблему подробнее — минимум ' + MIN_SUPPORT_MESSAGE + ' символов.', field: 'message' };
    }
    if (message.length > MAX_SUPPORT_MESSAGE) {
      return { ok: false, error: 'Опишите проблему короче — до ' + MAX_SUPPORT_MESSAGE + ' символов.', field: 'message' };
    }

    const files = Array.isArray(data.files) ? data.files : [];
    if (files.length > MAX_SUPPORT_FILES) {
      return { ok: false, error: 'Не больше ' + MAX_SUPPORT_FILES + ' вложений в одном обращении.', field: 'files' };
    }
    let total = 0;
    for (const file of files) {
      const check = checkSupportFile(file);
      if (check.error) return { ok: false, error: check.error, field: 'files' };
      total += file.size;
    }
    if (total > MAX_SUPPORT_TOTAL) {
      return { ok: false, error: 'Вложения весят больше 25 МБ — приложите файлы поменьше.', field: 'files' };
    }

    const form = new FormData();
    form.append('subject', subject);
    form.append('message', message);
    files.forEach((file) => form.append('files', file, file.name || 'file'));

    try {
      const created = await request('/api/support', { method: 'POST', form });
      return { ok: true, request: created };
    } catch (error) {
      return { ok: false, error: error.message, field: error.field };
    }
  }

  async function supportRequests() {
    const list = await request('/api/support');
    return Array.isArray(list) ? list : [];
  }

  async function supportFile(requestId, index) {
    const user = me();
    if (!user) return null;
    try {
      const response = await fetch(API_BASE + '/api/support/' + encodeURIComponent(requestId) +
        '/attachments/' + encodeURIComponent(index), { credentials: 'include' });
      if (!response.ok) return null;
      const blob = await response.blob();
      return { blob, name: 'attachment-' + index, size: blob.size };
    } catch {
      return null;
    }
  }

  /* ---------- экспорт для страниц ---------- */

  return {
    isValidInn,
    demoCompanies: demoInns,
    companyByInn,
    approvedType,
    services: () => ({ areas: VERIFICATION_AREAS, methods: VERIFICATION_METHODS }),
    priceFor,
    maxSerials: MAX_SERIALS,
    checkPdf,
    savePowerFile,
    powerFile,
    checkSupportFile,
    addSupportRequest,
    supportRequests,
    supportFile,
    maxSupportFiles: MAX_SUPPORT_FILES,
    maxSupportMessage: MAX_SUPPORT_MESSAGE,
    register,
    login,
    logout,
    refresh,
    me,
    orders,
    createOrder
  };
})();
