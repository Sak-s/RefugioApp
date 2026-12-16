// Cliente de la API Refugio: guarda la sesión y centraliza el manejo de errores.
const TOKEN_KEY = "refugio_token";
const USER_KEY = "refugio_user";

export class ApiError extends Error {
  constructor(message, status, retryAfter = null) {
    super(message);
    this.status = status;
    this.retryAfter = retryAfter; // Cabecera Retry-After de un 429, si la API la envía.
  }
}

function storageWithToken() {
  if (localStorage.getItem(TOKEN_KEY)) return localStorage;
  return sessionStorage;
}

export const session = {
  token: () => localStorage.getItem(TOKEN_KEY) || sessionStorage.getItem(TOKEN_KEY),
  user: () => JSON.parse(storageWithToken().getItem(USER_KEY) || "null"),
  isLoggedIn: () => Boolean(session.token()),
  // La sesión "recordada" (30 días) vive en localStorage; la normal, en sessionStorage.
  remembered: () => Boolean(localStorage.getItem(TOKEN_KEY)),
  // Token nuevo tras cambiar la contraseña o el correo: se guarda donde estaba el anterior.
  replace(tokenOut) {
    session.save(tokenOut, session.remembered());
  },
  updateUser(user) {
    storageWithToken().setItem(USER_KEY, JSON.stringify(user));
  },
  save({ access_token, user }, remember = false) {
    session.clear();
    const store = remember ? localStorage : sessionStorage;
    store.setItem(TOKEN_KEY, access_token);
    store.setItem(USER_KEY, JSON.stringify(user));
  },
  clear() {
    [localStorage, sessionStorage].forEach((store) => {
      store.removeItem(TOKEN_KEY);
      store.removeItem(USER_KEY);
    });
  },
};

// El token dejó de servir (venció, o se cambió la contraseña o el correo en otro dispositivo):
// se borra la sesión y se lleva al inicio de sesión, que explica por qué.
function endExpiredSession() {
  session.clear();
  const page = window.location.pathname.split("/").pop() || "index.html";
  if (page === "login.html") return;
  window.location.replace(`login.html?sesion=cerrada&next=${encodeURIComponent(page)}`);
}

function buildUrl(path, query = {}) {
  const url = new URL(`/api${path}`, window.location.origin);
  Object.entries(query).forEach(([key, value]) => {
    if (value !== undefined && value !== null && value !== "") url.searchParams.set(key, value);
  });
  return url;
}

function buildHeaders(hasBody) {
  const headers = { Accept: "application/json" };
  if (hasBody) headers["Content-Type"] = "application/json";
  if (session.token()) headers.Authorization = `Bearer ${session.token()}`;
  return headers;
}

async function send(url, options) {
  try {
    return await fetch(url, options);
  } catch {
    throw new ApiError("No hay conexión con el servidor. Revisa tu internet e inténtalo de nuevo.", 0);
  }
}

async function request(path, { method = "GET", body, query } = {}) {
  const hasBody = body !== undefined;
  const response = await send(buildUrl(path, query), {
    method,
    headers: buildHeaders(hasBody),
    body: hasBody ? JSON.stringify(body) : undefined,
  });
  const data = await response.json().catch(() => ({}));
  if (response.status === 401 && session.isLoggedIn()) endExpiredSession();
  if (!response.ok) {
    const message = data.detail || "Algo salió mal. Inténtalo de nuevo.";
    throw new ApiError(message, response.status, response.headers.get("Retry-After"));
  }
  return { data, response };
}

export async function api(path, options) {
  return (await request(path, options)).data;
}

// Lista paginada: pide un elemento de más para saber si hay otra página.
// El total sale de la cabecera X-Total-Count si la API la envía (si no, es null).
export async function apiPage(path, { query = {}, limit, offset = 0 }) {
  const { data, response } = await request(path, { query: { ...query, limit: limit + 1, offset } });
  const header = response.headers.get("X-Total-Count");
  const total = header === null ? null : Number(header);
  if (data.length > limit + 1) { // La API ignoró limit/offset: se pagina en el cliente.
    return { items: data.slice(offset, offset + limit), hasMore: data.length > offset + limit, total: data.length };
  }
  return { items: data.slice(0, limit), hasMore: data.length > limit, total };
}

export const MOODS = [
  { level: 1, emoji: "😫", label: "Agobio" },
  { level: 2, emoji: "😟", label: "Inquietud" },
  { level: 3, emoji: "😐", label: "Neutral" },
  { level: 4, emoji: "🙂", label: "Bien" },
  { level: 5, emoji: "😌", label: "Calma" },
];

// "icon" es el nombre del SVG en web/img/icons (exportado de Figma).
export const CATEGORY = {
  respiracion: { label: "Respiración", icon: "cat-wind" },
  calma: { label: "Calma", icon: "cat-headphones" },
  movimiento: { label: "Movimiento suave", icon: "cat-stretch" },
};

// Iconos propios de algunos ejercicios del catálogo; el resto usa el de su categoría.
export const EXERCISE_ICON = {
  "Respiración abdominal": "cat-waves",
  "Vuelve al presente": "cat-flower",
  "Pausa en tu silla": "cat-armchair",
  "Recorrido por el cuerpo": "cat-scan",
  "Caminar con atención": "cat-footprints",
};

export const FORMAT = {
  guia_visual: "Guía visual",
  audio: "Audio",
  video: "Video",
  paso_a_paso: "Guía paso a paso",
};
