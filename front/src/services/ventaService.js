
import { apiFetch, API_URL, obtenerTokenActual } from './api';
import * as FileSystem from 'expo-file-system/legacy';
import * as Sharing from 'expo-sharing';

// Consultar DNI mediante el backend y Decolecta
export async function consultarClientePorDni(dni) {
  const numero = String(dni || '').trim();

  if (!/^\d{8}$/.test(numero)) {
    throw new Error('Ingresa un DNI válido de 8 dígitos.');
  }

  const respuesta = await apiFetch(
    `/clientes/consulta-dni?numero=${encodeURIComponent(numero)}`
  );

  const datos = await respuesta.json().catch(() => ({}));

  if (!respuesta.ok) {
    throw new Error(
      datos.mensaje ||
      datos.message ||
      'No se pudo consultar el DNI.'
    );
  }

  if (!datos.nombreCompleto) {
    throw new Error('No se encontraron los nombres y apellidos del cliente.');
  }

  return datos;
}

// Registrar una venta
export async function registrarVenta(detalles, clienteNombre = null) {
  const respuesta = await apiFetch('/ventas', {
    method: 'POST',
    body: JSON.stringify({
      clienteNombre: clienteNombre || null,
      detalles: detalles.map((item) => ({
        productoId: Number(item.productoId),
        cantidad: Number(item.cantidad),
      })),
    }),
  });

  const datos = await respuesta.json().catch(() => ({}));

  if (!respuesta.ok) {
    throw new Error(
      datos.mensaje ||
      datos.message ||
      'No se pudo registrar la venta.'
    );
  }

  return datos;
}

// Consultar todas las ventas
export async function obtenerVentas() {
  const respuesta = await apiFetch('/ventas');

  const datos = await respuesta.json().catch(() => []);

  if (!respuesta.ok) {
    throw new Error(
      datos.mensaje ||
      'No se pudo obtener el historial de ventas.'
    );
  }

  return datos;
}

// Consultar una venta por ID
export async function obtenerVentaPorId(id) {
  const respuesta = await apiFetch(`/ventas/${id}`);

  const datos = await respuesta.json().catch(() => ({}));

  if (!respuesta.ok) {
    throw new Error(
      datos.mensaje ||
      datos.message ||
      'No se pudo obtener el detalle de la venta.'
    );
  }

  return datos;
}

// Descargar y abrir la boleta PDF
export async function verBoletaPDF(id) {
  if (!id) {
    throw new Error('No se encontró el número de venta.');
  }

  const token = obtenerTokenActual();

  if (!token) {
    throw new Error('Tu sesión ha expirado. Inicia sesión nuevamente.');
  }

  const directorio = FileSystem.documentDirectory;

  if (!directorio) {
    throw new Error('No se encontró el directorio de documentos.');
  }

  const rutaArchivo = `${directorio}boleta_venta_${id}.pdf`;

  const url = `${API_URL}/ventas/${id}/boleta`;

  const descarga = await FileSystem.downloadAsync(
    url,
    rutaArchivo,
    {
      headers: {
        Authorization: `Bearer ${token}`,
      },
    }
  );

  if (descarga.status !== 200) {
    throw new Error(
      `No se pudo descargar la boleta. Código HTTP: ${descarga.status}`
    );
  }

  const disponible = await Sharing.isAvailableAsync();

  if (!disponible) {
    throw new Error('No se puede abrir o compartir archivos en este dispositivo.');
  }

  await Sharing.shareAsync(descarga.uri, {
    mimeType: 'application/pdf',
    UTI: 'com.adobe.pdf',
    dialogTitle: `Boleta de venta #${id}`,
  });

  return descarga.uri;
}
