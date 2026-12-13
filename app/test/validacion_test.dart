import 'package:flutter_test/flutter_test.dart';
import 'package:facturador/core/modelos.dart';
import 'package:facturador/core/validacion_documento.dart';

void main() {
  test('valida formato DNI', () {
    expect(validarDocumento(TipoDocumento.DNI, '12345678'), isNull);
    expect(validarDocumento(TipoDocumento.DNI, '123'), isNotNull);
  });
  test('valida RUC y dígito verificador', () {
    expect(validarDocumento(TipoDocumento.RUC, '20100070970'), isNull);
    expect(validarDocumento(TipoDocumento.RUC, '20612345679'), isNull);
    expect(validarDocumento(TipoDocumento.RUC, '20100070971'), isNotNull);
  });
  test('sin documento admite nombre libre sin número', () {
    expect(validarDocumento(TipoDocumento.SIN_DOCUMENTO, null), isNull);
  });
}
