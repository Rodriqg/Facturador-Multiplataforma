export function formatDateTime(fecha: Date): string {
  return (
    `${fecha.getFullYear()}-` +
    `${String(fecha.getMonth() + 1).padStart(2, '0')}-` +
    `${String(fecha.getDate()).padStart(2, '0')}T` +
    `${String(fecha.getHours()).padStart(2, '0')}:` +
    `${String(fecha.getMinutes()).padStart(2, '0')}:` +
    `${String(fecha.getSeconds()).padStart(2, '0')}`
  );
}