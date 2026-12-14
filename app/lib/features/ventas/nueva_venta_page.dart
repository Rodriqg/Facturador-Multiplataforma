import 'package:decimal/decimal.dart';
import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:go_router/go_router.dart';
import 'package:uuid/uuid.dart';

import '../../core/calculos.dart';
import '../../core/modelos.dart';
import '../../core/repositorio.dart';

class NuevaVentaPage extends ConsumerStatefulWidget {
  const NuevaVentaPage({super.key, required this.tipo});
  final String tipo;
  @override
  ConsumerState<NuevaVentaPage> createState() => _NuevaVentaPageState();
}

class _NuevaVentaPageState extends ConsumerState<NuevaVentaPage> {
  final buscadorCliente = TextEditingController();
  final buscadorProducto = TextEditingController();
  Cliente? cliente;
  final items = <VentaItemNueva>[];
  final cantidades = <String, Decimal>{};
  FormaPago formaPago = FormaPago.CONTADO;

  TipoVenta get tipo => widget.tipo == 'factura'
      ? TipoVenta.FACTURA
      : widget.tipo == 'cotizacion'
      ? TipoVenta.COTIZACION
      : TipoVenta.BOLETA;

  String get titulo => tipo == TipoVenta.FACTURA
      ? 'Nueva factura'
      : tipo == TipoVenta.COTIZACION
      ? 'Nueva cotización'
      : 'Nueva boleta';

  @override
  void dispose() {
    buscadorCliente.dispose();
    buscadorProducto.dispose();
    super.dispose();
  }

  List<Decimal> get importes => items
      .map(
        (item) =>
            item.importeConIgv ??
            redondear2(
              (item.cantidad * (item.precioUnitarioConIgv ?? Decimal.zero)),
            ),
      )
      .toList();

  TotalesVenta get totales => calcularTotales(importesConIgv: importes);

  void _validarFactura() {
    if (tipo == TipoVenta.FACTURA &&
        (cliente == null || cliente!.tipoDocumento != TipoDocumento.RUC)) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(content: Text('Una factura exige un cliente con RUC.')),
      );
      return;
    }
  }

  Future<void> _confirmar() async {
    _validarFactura();
    if (tipo == TipoVenta.FACTURA &&
        (cliente == null || cliente!.tipoDocumento != TipoDocumento.RUC)) {
      return;
    }
    if (cliente == null) {
      ScaffoldMessenger.of(
        context,
      ).showSnackBar(const SnackBar(content: Text('Selecciona un cliente.')));
      return;
    }
    if (items.isEmpty) {
      ScaffoldMessenger.of(
        context,
      ).showSnackBar(const SnackBar(content: Text('Agrega al menos un ítem.')));
      return;
    }
    // El contrato exige cuotas cuando la forma de pago es CRÉDITO, y todavía
    // no hay pantalla para cargarlas. Hasta que exista, se avisa en vez de
    // mandar una venta que el servidor va a rechazar.
    if (formaPago == FormaPago.CREDITO) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text(
            'El crédito exige cuotas y todavía no se pueden cargar. '
            'Usá Contado por ahora.',
          ),
          duration: Duration(seconds: 5),
        ),
      );
      return;
    }
    if (tipo == TipoVenta.BOLETA &&
        cliente!.tipoDocumento == TipoDocumento.SIN_DOCUMENTO &&
        totales.total > Decimal.parse('700.00')) {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text('Desde S/ 700.01 una boleta exige DNI, RUC o CE.'),
        ),
      );
      return;
    }
    if (totales.total > Decimal.parse('2000.00')) {
      await showDialog<void>(
        context: context,
        builder: (ctx) => AlertDialog(
          title: const Text('Aviso de bancarización'),
          content: const Text(
            'El pago supera S/ 2,000.00. Recuerda usar un medio bancario. '
            'Este aviso no bloquea la venta.',
          ),
          actions: [
            FilledButton(
              onPressed: () => Navigator.pop(ctx),
              child: const Text('Entendido'),
            ),
          ],
        ),
      );
    }
    final venta = VentaNueva(
      id: const Uuid().v4(),
      tipo: tipo,
      clienteId: cliente!.id,
      formaPago: formaPago,
      items: items,
      usarDireccion: cliente!.direccion == null ? 'EMISOR' : 'CLIENTE',
      creadoOfflineEn: DateTime.now().toUtc(),
    );
    try {
      await ref.read(repositorioProvider).guardarVentaOffline(venta);
    } catch (error) {
      // Sin esto el error se perdía y el botón parecía muerto: la venta
      // quedaba en la cola local y nadie se enteraba de por qué.
      if (!mounted) return;
      ScaffoldMessenger.of(context).showSnackBar(
        SnackBar(
          content: Text('No se pudo registrar la venta: $error'),
          duration: const Duration(seconds: 6),
        ),
      );
      return;
    }
    if (!mounted) return;
    ScaffoldMessenger.of(context).showSnackBar(
      const SnackBar(
        content: Text('Venta guardada localmente y en cola de sincronización.'),
      ),
    );
    context.push(
      '/comprobante',
      extra: ComprobanteVenta(
        id: venta.id,
        tipo: venta.tipo,
        total: totales.total,
        estado: EstadoComprobante.EN_COLA,
      ),
    );
  }

  Future<void> _agregarItem(Producto producto) async {
    final ancho = TextEditingController();
    final alto = TextEditingController();
    final cantidad = TextEditingController(text: '1');
    final precio = TextEditingController(
      text: producto.precioConIgv.toStringAsFixed(2),
    );
    Decimal? precioInicial;
    if (producto.tipoPrecio == TipoPrecio.POR_PIE2) {
      ancho.text = '30';
      alto.text = '50';
      precioInicial = precioSugeridoPie2(
        anchoCm: Decimal.parse('30'),
        altoCm: Decimal.parse('50'),
        precioPie2: producto.precioConIgv,
        redondeoPaso: Decimal.parse('1.00'),
        clienteFrecuente: cliente?.frecuente ?? false,
      );
      precio.text = precioInicial.toStringAsFixed(2);
    }
    await showModalBottomSheet<void>(
      context: context,
      isScrollControlled: true,
      useSafeArea: true,
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setModal) => Padding(
          padding: EdgeInsets.fromLTRB(
            16,
            16,
            16,
            16 + MediaQuery.viewInsetsOf(ctx).bottom,
          ),
          child: SizedBox(
            height: MediaQuery.sizeOf(ctx).height * 0.92,
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.stretch,
              children: [
                Text(
                  producto.nombre,
                  style: Theme.of(ctx).textTheme.titleLarge,
                ),
                const SizedBox(height: 12),
                Expanded(
                  child: SingleChildScrollView(
                    child: Column(
                      children: [
                        if (producto.tipoPrecio == TipoPrecio.POR_PIE2) ...[
                          TextField(
                            controller: ancho,
                            keyboardType: const TextInputType.numberWithOptions(
                              decimal: true,
                            ),
                            decoration: const InputDecoration(
                              labelText: 'Ancho (cm)',
                            ),
                            onChanged: (_) => setModal(() {}),
                          ),
                          TextField(
                            controller: alto,
                            keyboardType: const TextInputType.numberWithOptions(
                              decimal: true,
                            ),
                            decoration: const InputDecoration(
                              labelText: 'Alto (cm)',
                            ),
                            onChanged: (_) => setModal(() {}),
                          ),
                        ],
                        TextField(
                          controller: cantidad,
                          keyboardType: const TextInputType.numberWithOptions(
                            decimal: true,
                          ),
                          decoration: const InputDecoration(
                            labelText: 'Cantidad',
                          ),
                        ),
                        TextField(
                          controller: precio,
                          keyboardType: const TextInputType.numberWithOptions(
                            decimal: true,
                          ),
                          decoration: const InputDecoration(
                            labelText: 'Precio unitario con IGV (S/)',
                          ),
                        ),
                      ],
                    ),
                  ),
                ),
                FilledButton(
                  onPressed: () {
                    try {
                      final cantidadValor = Decimal.parse(
                        cantidad.text.replaceAll(',', '.'),
                      );
                      final precioValor = Decimal.parse(
                        precio.text.replaceAll(',', '.'),
                      );
                      final item = VentaItemNueva(
                        productoId: producto.id,
                        descripcion: producto.nombre,
                        unidadSunat: producto.unidadSunat,
                        anchoCm: producto.tipoPrecio == TipoPrecio.POR_PIE2
                            ? Decimal.parse(ancho.text.replaceAll(',', '.'))
                            : null,
                        altoCm: producto.tipoPrecio == TipoPrecio.POR_PIE2
                            ? Decimal.parse(alto.text.replaceAll(',', '.'))
                            : null,
                        cantidad: cantidadValor,
                        modoPrecio: ModoPrecio.UNITARIO,
                        precioUnitarioConIgv: precioValor,
                        importeConIgv: redondear2(cantidadValor * precioValor),
                      );
                      setState(() => items.add(item));
                      Navigator.pop(ctx);
                    } catch (_) {
                      ScaffoldMessenger.of(context).showSnackBar(
                        const SnackBar(
                          content: Text('Revisa cantidad y precio.'),
                        ),
                      );
                    }
                  },
                  child: const Text('Agregar ítem'),
                ),
              ],
            ),
          ),
        ),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final repo = ref.watch(repositorioProvider);
    final clientes = repo.buscarClientes(buscadorCliente.text);
    final productos = repo.buscarProductos(buscadorProducto.text);
    final total = totales;
    return Scaffold(
      appBar: AppBar(title: Text(titulo)),
      body: ListView(
        padding: const EdgeInsets.all(16),
        children: [
          TextField(
            controller: buscadorCliente,
            onChanged: (_) => setState(() {}),
            decoration: const InputDecoration(
              labelText: 'Buscar cliente',
              border: OutlineInputBorder(),
            ),
          ),
          const SizedBox(height: 8),
          RadioGroup<Cliente>(
            groupValue: cliente,
            onChanged: (valor) => setState(() => cliente = valor),
            child: Column(
              children: [
                for (final candidato in clientes)
                  RadioListTile<Cliente>(
                    value: candidato,
                    title: Text(candidato.nombre),
                    subtitle: Text(
                      '${candidato.tipoDocumento.name} · '
                      '${candidato.numeroDocumento ?? 'Sin documento'}',
                    ),
                  ),
              ],
            ),
          ),
          const Divider(),
          TextField(
            controller: buscadorProducto,
            onChanged: (_) => setState(() {}),
            decoration: const InputDecoration(
              labelText: 'Buscar producto',
              border: OutlineInputBorder(),
            ),
          ),
          for (final producto in productos)
            ListTile(
              title: Text(producto.nombre),
              subtitle: Text('S/ ${producto.precioConIgv.toStringAsFixed(2)}'),
              trailing: const Icon(Icons.add_circle),
              onTap: () => _agregarItem(producto),
            ),
          const Divider(),
          Text(
            'Ítems: ${items.length}',
            style: Theme.of(context).textTheme.titleMedium,
          ),
          for (final item in items)
            ListTile(
              title: Text(item.descripcion),
              subtitle: Text(
                '${item.cantidad} × S/ '
                '${item.precioUnitarioConIgv?.toStringAsFixed(2) ?? '0.00'}',
              ),
              trailing: Text(
                'S/ ${item.importeConIgv?.toStringAsFixed(2) ?? '0.00'}',
              ),
            ),
          const Divider(),
          Text('Op. gravada: S/ ${total.opGravada.toStringAsFixed(2)}'),
          Text('IGV: S/ ${total.igv.toStringAsFixed(2)}'),
          Text(
            'TOTAL: S/ ${total.total.toStringAsFixed(2)}',
            style: Theme.of(context).textTheme.headlineSmall,
          ),
          const SizedBox(height: 12),
          DropdownButtonFormField<FormaPago>(
            initialValue: formaPago,
            decoration: const InputDecoration(labelText: 'Forma de pago'),
            items: const [
              DropdownMenuItem(
                value: FormaPago.CONTADO,
                child: Text('Contado'),
              ),
              DropdownMenuItem(
                value: FormaPago.CREDITO,
                child: Text('Crédito'),
              ),
            ],
            onChanged: (valor) => setState(() => formaPago = valor!),
          ),
          const SizedBox(height: 12),
          FilledButton(
            onPressed: _confirmar,
            child: const Text('Confirmar y guardar'),
          ),
        ],
      ),
    );
  }
}
