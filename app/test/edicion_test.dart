import 'package:decimal/decimal.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:facturador/core/modelos.dart';
import 'package:facturador/features/clientes/clientes_page.dart';
import 'package:facturador/features/productos/productos_page.dart';

void main() {
  final ahora = DateTime.utc(2026, 12, 12);

  test('editar cliente conserva correo y estado inactivo', () {
    final original = Cliente(
      id: 'cliente-1',
      tipoDocumento: TipoDocumento.DNI,
      numeroDocumento: '12345678',
      nombre: 'Nombre anterior',
      correo: 'cliente@ejemplo.pe',
      activo: false,
      creadoEn: ahora,
      actualizadoEn: ahora,
    );

    final actualizado = clienteConCambiosDelFormulario(
      original: original,
      id: original.id,
      tipoDocumento: original.tipoDocumento,
      numeroDocumento: original.numeroDocumento,
      nombre: 'Nombre corregido',
      direccion: original.direccion,
      telefono: original.telefono,
      frecuente: original.frecuente,
      ahora: ahora.add(const Duration(minutes: 1)),
    );

    expect(actualizado.nombre, 'Nombre corregido');
    expect(actualizado.correo, 'cliente@ejemplo.pe');
    expect(actualizado.activo, isFalse);
  });

  test('editar producto conserva unidad SUNAT y estado inactivo', () {
    final original = Producto(
      id: 'producto-1',
      nombre: 'Vidrio por metro',
      tipoPrecio: TipoPrecio.POR_UNIDAD,
      precioConIgv: Decimal.parse('25.00'),
      unidadSunat: UnidadSunat.METRO,
      activo: false,
      creadoEn: ahora,
      actualizadoEn: ahora,
    );

    final actualizado = productoConCambiosDelFormulario(
      original: original,
      id: original.id,
      codigo: original.codigo,
      nombre: 'Vidrio por metro corregido',
      tipoPrecio: original.tipoPrecio,
      precioConIgv: original.precioConIgv,
      ahora: ahora.add(const Duration(minutes: 1)),
    );

    expect(actualizado.nombre, 'Vidrio por metro corregido');
    expect(actualizado.unidadSunat, UnidadSunat.METRO);
    expect(actualizado.activo, isFalse);
  });
}
