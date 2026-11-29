

// Configuración del backend en producción
export const API_URL = 'https://backend-el-molino.onrender.com/api';

const TIEMPO_MAXIMO_MS = 180000;

console.log('API_URL:', API_URL);

// Gestión del token JWT
let tokenActual = null;
let alSesionExpirada = null;

export function establecerToken(token) {
  tokenActual = token;
}

export function obtenerTokenActual() {
  return tokenActual;
}

export function establecerAlSesionExpirada(funcion) {
  alSesionExpirada = funcion;
}

// Peticiones al backend
export async function apiFetch(ruta, opciones = {}) {
  const { headers = {}, ...resto } = opciones;

  const controlador = new AbortController();

  const temporizador = setTimeout(
    () => controlador.abort(),
    TIEMPO_MAXIMO_MS
  );

  const esFormData =
    typeof FormData !== 'undefined' &&
    resto.body instanceof FormData;

  const encabezados = {
    ...(tokenActual
      ? { Authorization: `Bearer ${tokenActual}` }
      : {}),
    ...headers,
  };

  if (!esFormData && resto.body !== undefined) {
    encabezados['Content-Type'] = 'application/json';
  }

  let respuesta;

  try {
    respuesta = await fetch(`${API_URL}${ruta}`, {
      ...resto,
      signal: controlador.signal,
      headers: encabezados,
    });
  } catch (error) {
    if (error.name === 'AbortError') {
      throw new Error('La petición tardó demasiado tiempo.');
    }

    throw error;
  } finally {
    clearTimeout(temporizador);
  }

  if (
    respuesta.status === 401 &&
    tokenActual &&
    alSesionExpirada
  ) {
    alSesionExpirada();
  }

  return respuesta;
}
