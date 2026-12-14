import 'package:decimal/decimal.dart';
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:uuid/uuid.dart';
import '../../core/modelos.dart';
import '../../core/repositorio.dart';

Producto productoConCambiosDelFormulario({
  required Producto? original,
  required String id,
  required String? codigo,
  required String nombre,
  required TipoPrecio tipoPrecio,
  required Decimal precioConIgv,
  required DateTime ahora,
}) => Producto(
  id: id,
  codigo: codigo,
  nombre: nombre,
  tipoPrecio: tipoPrecio,
  precioConIgv: precioConIgv,
  unidadSunat: original?.unidadSunat ?? UnidadSunat.UNIDAD,
  activo: original?.activo ?? true,
  creadoEn: original?.creadoEn ?? ahora,
  actualizadoEn: ahora,
);

class ProductosPage extends ConsumerStatefulWidget {
  const ProductosPage({super.key});
  @override
  ConsumerState<ProductosPage> createState() => _ProductosPageState();
}

class _ProductosPageState extends ConsumerState<ProductosPage> {
  final search = TextEditingController();
  @override
  Widget build(BuildContext context) {
    final repo = ref.watch(repositorioProvider);
    return Scaffold(
      appBar: AppBar(title: const Text('Productos')),
      floatingActionButton: FloatingActionButton.extended(
        onPressed: () => _editar(),
        icon: const Icon(Icons.add),
        label: const Text('Agregar'),
      ),
      body: Column(
        children: [
          Padding(
            padding: const EdgeInsets.all(16),
            child: TextField(
              controller: search,
              onChanged: (_) => setState(() {}),
              decoration: const InputDecoration(
                prefixIcon: Icon(Icons.search),
                labelText: 'Buscar producto',
                border: OutlineInputBorder(),
              ),
            ),
          ),
          Expanded(
            child: ListView(
              children: [
                for (final p in repo.buscarProductos(search.text))
                  ListTile(
                    title: Text(p.nombre),
                    subtitle: Text(
                      '${p.tipoPrecio == TipoPrecio.POR_PIE2 ? 'Precio del pie²' : 'Precio por unidad'} · S/ ${p.precioConIgv.toStringAsFixed(2)}',
                    ),
                    trailing: const Icon(Icons.edit),
                    onTap: () => _editar(p),
                  ),
              ],
            ),
          ),
        ],
      ),
    );
  }

  Future<void> _editar([Producto? original]) async {
    final nombre = TextEditingController(text: original?.nombre);
    final codigo = TextEditingController(text: original?.codigo);
    final precio = TextEditingController(
      text: original?.precioConIgv.toStringAsFixed(2) ?? '',
    );
    var tipo = original?.tipoPrecio ?? TipoPrecio.POR_UNIDAD;
    String? errorNombre;
    String? errorPrecio;
    final repo = ref.read(repositorioProvider);
    await showModalBottomSheet<void>(
      context: context,
      isScrollControlled: true,
      useSafeArea: true,
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setModal) => SizedBox(
          height: MediaQuery.sizeOf(ctx).height * 0.92,
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              Padding(
                padding: const EdgeInsets.fromLTRB(16, 16, 16, 8),
                child: Text(
                  original == null ? 'Nuevo producto' : 'Editar producto',
                  style: Theme.of(ctx).textTheme.titleLarge,
                ),
              ),
              Expanded(
                child: SingleChildScrollView(
                  padding: const EdgeInsets.symmetric(horizontal: 16),
                  child: Column(
                    children: [
                      TextField(
                        controller: nombre,
                        decoration: InputDecoration(
                          labelText: 'Nombre',
                          errorText: errorNombre,
                        ),
                      ),
                      TextField(
                        controller: codigo,
                        decoration: const InputDecoration(
                          labelText: 'Código (opcional)',
                        ),
                      ),
                      DropdownButtonFormField<TipoPrecio>(
                        initialValue: tipo,
                        decoration: const InputDecoration(
                          labelText: 'Tipo de precio',
                        ),
                        items: const [
                          DropdownMenuItem(
                            value: TipoPrecio.POR_UNIDAD,
                            child: Text('Por unidad'),
                          ),
                          DropdownMenuItem(
                            value: TipoPrecio.POR_PIE2,
                            child: Text('Por pie²'),
                          ),
                        ],
                        onChanged: (v) => setModal(() => tipo = v!),
                      ),
                      TextField(
                        controller: precio,
                        keyboardType: const TextInputType.numberWithOptions(
                          decimal: true,
                        ),
                        decoration: InputDecoration(
                          labelText: tipo == TipoPrecio.POR_PIE2
                              ? 'Precio del pie² (S/)'
                              : 'Precio por unidad (S/)',
                          errorText: errorPrecio,
                        ),
                      ),
                    ],
                  ),
                ),
              ),
              Padding(
                padding: const EdgeInsets.fromLTRB(16, 8, 16, 16),
                child: Row(
                  children: [
                    Expanded(
                      child: OutlinedButton(
                        onPressed: () => Navigator.pop(ctx),
                        child: const Text('Cancelar'),
                      ),
                    ),
                    const SizedBox(width: 12),
                    Expanded(
                      child: FilledButton(
                        onPressed: () {
                          Decimal? valor;
                          try {
                            valor = Decimal.parse(
                              precio.text.replaceAll(',', '.'),
                            );
                          } catch (_) {
                            valor = null;
                          }
                          final errNombre = nombre.text.trim().isEmpty
                              ? 'Escribe el nombre del producto.'
                              : null;
                          final errPrecio =
                              valor == null || valor < Decimal.zero
                              ? 'Escribe un precio válido.'
                              : null;
                          if (errNombre != null || errPrecio != null) {
                            setModal(() {
                              errorNombre = errNombre;
                              errorPrecio = errPrecio;
                            });
                            return;
                          }
                          setModal(() {
                            errorNombre = null;
                            errorPrecio = null;
                          });
                          _guardar(
                            ctx,
                            repo,
                            original,
                            nombre,
                            codigo,
                            precio,
                            tipo,
                          );
                        },
                        child: const Text('Guardar'),
                      ),
                    ),
                  ],
                ),
              ),
            ],
          ),
        ),
      ),
    );
  }

  Future<void> _guardar(
    BuildContext ctx,
    Repositorio repo,
    Producto? original,
    TextEditingController nombre,
    TextEditingController codigo,
    TextEditingController precio,
    TipoPrecio tipo,
  ) async {
    final valor = Decimal.parse(precio.text.replaceAll(',', '.'));
    final ahora = DateTime.now().toUtc();
    await repo.guardarProducto(
      productoConCambiosDelFormulario(
        original: original,
        id: original?.id ?? const Uuid().v4(),
        codigo: codigo.text.trim().isEmpty ? null : codigo.text.trim(),
        nombre: nombre.text.trim(),
        tipoPrecio: tipo,
        precioConIgv: valor,
        ahora: ahora,
      ),
    );
    if (ctx.mounted) Navigator.pop(ctx);
    if (mounted) setState(() {});
  }
}
