import 'modelos.dart';

String? validarDocumento(TipoDocumento tipo, String? numero) {
  if (tipo == TipoDocumento.SIN_DOCUMENTO) {
    return null;
  }
  final valor = numero?.trim() ?? '';
  if (tipo == TipoDocumento.DNI) {
    return RegExp(r'^\d{8}$').hasMatch(valor)
        ? null
        : 'El DNI debe tener 8 dígitos.';
  }
  if (tipo == TipoDocumento.CE) {
    return valor.isNotEmpty && valor.length <= 12
        ? null
        : 'El CE debe tener hasta 12 caracteres.';
  }
  if (!RegExp(r'^\d{11}$').hasMatch(valor)) {
    return 'El RUC debe tener 11 dígitos.';
  }
  const pesos = [5, 4, 3, 2, 7, 6, 5, 4, 3, 2];
  final suma = pesos.asMap().entries.fold<int>(
    0,
    (s, e) => s + int.parse(valor[e.key]) * e.value,
  );
  final residuo = 11 - (suma % 11);
  final verificador = residuo == 10 ? 0 : (residuo == 11 ? 1 : residuo);
  return int.parse(valor[10]) == verificador
      ? null
      : 'El dígito verificador del RUC no es válido.';
}
