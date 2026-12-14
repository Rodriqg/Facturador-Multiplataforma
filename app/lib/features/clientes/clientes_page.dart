import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:uuid/uuid.dart';
import '../../core/modelos.dart';
import '../../core/repositorio.dart';
import '../../core/validacion_documento.dart';

Cliente clienteConCambiosDelFormulario({
  required Cliente? original,
  required String id,
  required TipoDocumento tipoDocumento,
  required String? numeroDocumento,
  required String nombre,
  required String? direccion,
  required String? telefono,
  required bool frecuente,
  required DateTime ahora,
}) => Cliente(
  id: id,
  tipoDocumento: tipoDocumento,
  numeroDocumento: numeroDocumento,
  nombre: nombre,
  direccion: direccion,
  telefono: telefono,
  correo: original?.correo,
  frecuente: frecuente,
  activo: original?.activo ?? true,
  creadoEn: original?.creadoEn ?? ahora,
  actualizadoEn: ahora,
);

class ClientesPage extends ConsumerStatefulWidget {
  const ClientesPage({super.key});
  @override
  ConsumerState<ClientesPage> createState() => _ClientesPageState();
}

class _ClientesPageState extends ConsumerState<ClientesPage> {
  final search = TextEditingController();

  @override
  Widget build(BuildContext context) {
    final repo = ref.watch(repositorioProvider);
    return Scaffold(
      appBar: AppBar(title: const Text('Clientes')),
      floatingActionButton: FloatingActionButton.extended(
        onPressed: () => _editar(),
        icon: const Icon(Icons.person_add),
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
                labelText: 'Buscar por nombre o documento',
                border: OutlineInputBorder(),
              ),
            ),
          ),
          Expanded(
            child: ListView(
              children: [
                for (final c in repo.buscarClientes(search.text))
                  ListTile(
                    title: Text(c.nombre),
                    subtitle: Text(
                      '${c.tipoDocumento.name} · ${c.numeroDocumento ?? 'Sin documento'}',
                    ),
                    trailing: const Icon(Icons.edit),
                    onTap: () => _editar(c),
                  ),
              ],
            ),
          ),
        ],
      ),
    );
  }

  Future<void> _editar([Cliente? original]) async {
    final nombre = TextEditingController(text: original?.nombre);
    final documento = TextEditingController(
      text: original?.numeroDocumento ?? '',
    );
    final direccion = TextEditingController(text: original?.direccion ?? '');
    final telefono = TextEditingController(text: original?.telefono ?? '');
    var tipo = original?.tipoDocumento ?? TipoDocumento.DNI;
    var frecuente = original?.frecuente ?? false;
    String? errorNombre;
    String? errorDocumento;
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
                  original == null ? 'Nuevo cliente' : 'Editar cliente',
                  style: Theme.of(ctx).textTheme.titleLarge,
                ),
              ),
              Expanded(
                child: SingleChildScrollView(
                  padding: const EdgeInsets.symmetric(horizontal: 16),
                  child: Column(
                    children: [
                      DropdownButtonFormField<TipoDocumento>(
                        initialValue: tipo,
                        decoration: const InputDecoration(
                          labelText: 'Tipo de documento',
                        ),
                        items: TipoDocumento.values
                            .map(
                              (t) => DropdownMenuItem(
                                value: t,
                                child: Text(t.name),
                              ),
                            )
                            .toList(),
                        onChanged: (v) => setModal(() => tipo = v!),
                      ),
                      if (tipo != TipoDocumento.SIN_DOCUMENTO)
                        TextField(
                          controller: documento,
                          keyboardType: TextInputType.number,
                          decoration: InputDecoration(
                            labelText: 'Número de documento',
                            errorText: errorDocumento,
                          ),
                        ),
                      TextField(
                        controller: nombre,
                        decoration: InputDecoration(
                          labelText: 'Nombre o razón social',
                          errorText: errorNombre,
                        ),
                      ),
                      TextField(
                        controller: direccion,
                        decoration: const InputDecoration(
                          labelText: 'Dirección (opcional)',
                        ),
                      ),
                      TextField(
                        controller: telefono,
                        keyboardType: TextInputType.phone,
                        decoration: const InputDecoration(
                          labelText: 'Teléfono (opcional)',
                        ),
                      ),
                      CheckboxListTile(
                        value: frecuente,
                        onChanged: (v) =>
                            setModal(() => frecuente = v ?? false),
                        title: const Text('Cliente frecuente'),
                        contentPadding: EdgeInsets.zero,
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
                          final errDoc = validarDocumento(tipo, documento.text);
                          final errNom = nombre.text.trim().isEmpty
                              ? 'Escribe el nombre del cliente.'
                              : null;
                          if (errDoc != null || errNom != null) {
                            setModal(() {
                              errorDocumento = errDoc;
                              errorNombre = errNom;
                            });
                            return;
                          }
                          setModal(() {
                            errorDocumento = null;
                            errorNombre = null;
                          });
                          _guardar(
                            ctx,
                            repo,
                            original,
                            tipo,
                            frecuente,
                            nombre,
                            documento,
                            direccion,
                            telefono,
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
    Cliente? original,
    TipoDocumento tipo,
    bool frecuente,
    TextEditingController nombre,
    TextEditingController documento,
    TextEditingController direccion,
    TextEditingController telefono,
  ) async {
    final ahora = DateTime.now().toUtc();
    await repo.guardarCliente(
      clienteConCambiosDelFormulario(
        original: original,
        id: original?.id ?? const Uuid().v4(),
        tipoDocumento: tipo,
        numeroDocumento: tipo == TipoDocumento.SIN_DOCUMENTO
            ? null
            : documento.text.trim(),
        nombre: nombre.text.trim(),
        direccion: direccion.text.trim().isEmpty ? null : direccion.text.trim(),
        telefono: telefono.text.trim().isEmpty ? null : telefono.text.trim(),
        frecuente: frecuente,
        ahora: ahora,
      ),
    );
    if (ctx.mounted) Navigator.pop(ctx);
    if (mounted) setState(() {});
  }
}
