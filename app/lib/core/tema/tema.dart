import 'package:flutter/material.dart';

ThemeData temaFacturador() {
  const altoBoton = Size.fromHeight(56);
  const estiloBoton = ButtonStyle(
    minimumSize: WidgetStatePropertyAll(altoBoton),
  );
  return ThemeData(
    colorScheme: ColorScheme.fromSeed(seedColor: const Color(0xff125c68)),
    useMaterial3: true,
    textTheme: const TextTheme(
      bodyLarge: TextStyle(fontSize: 18),
      labelLarge: TextStyle(fontSize: 18, fontWeight: FontWeight.w600),
      titleLarge: TextStyle(fontSize: 24, fontWeight: FontWeight.bold),
    ),
    filledButtonTheme: const FilledButtonThemeData(style: estiloBoton),
    outlinedButtonTheme: const OutlinedButtonThemeData(style: estiloBoton),
    elevatedButtonTheme: const ElevatedButtonThemeData(style: estiloBoton),
    textButtonTheme: const TextButtonThemeData(style: estiloBoton),
  );
}
