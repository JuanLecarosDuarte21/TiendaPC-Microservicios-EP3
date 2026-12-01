
package com.tiendapc.pedidos.service;

import com.tiendapc.pedidos.model.Pedido;
import com.tiendapc.pedidos.repository.PedidoRepository;
import com.tiendapc.pedidos.messaging.PedidoQueueProducer;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
public class PedidoService {

    private static final Logger log =
            LoggerFactory.getLogger(PedidoService.class);

    private final PedidoRepository pedidoRepository;
    private final PedidoQueueProducer pedidoQueueProducer;

    public PedidoService(
            PedidoRepository pedidoRepository,
            PedidoQueueProducer pedidoQueueProducer) {

        this.pedidoRepository = pedidoRepository;
        this.pedidoQueueProducer = pedidoQueueProducer;
    }

    // Crear un nuevo pedido con sus detalles
    public Pedido crearPedido(Pedido pedido) {

        pedido.setId(null);
        pedido.setEstado("PENDIENTE");
        pedido.setFechaPedido(null);

        // Relacionar los detalles con el pedido
        if (pedido.getDetalles() != null) {
            pedido.getDetalles().forEach(detalle -> {
                detalle.setId(null);
                detalle.setPedido(pedido);
            });
        }

        // Guardar el pedido en MySQL
        Pedido guardado = pedidoRepository.save(pedido);

        // Publicar evento en Azure Queue Storage
        publicarEventoPedido(guardado);

        return guardado;
    }

    // Generar y publicar el evento de pedido creado
    private void publicarEventoPedido(Pedido pedido) {

        String mensaje = """
                {
                    "evento": "PEDIDO_CREADO",
                    "pedidoId": %d,
                    "usuarioId": %d,
                    "total": %s,
                    "estado": "PENDIENTE",
                    "fechaEvento": "%s"
                }
                """.formatted(
                pedido.getId(),
                pedido.getUsuarioId(),
                pedido.getTotal().toPlainString(),
                Instant.now().toString()
        );

        try {
            pedidoQueueProducer.publicar(mensaje);
        } catch (RuntimeException e) {
            log.error(
                    "Pedido {} guardado, pero no se pudo confirmar el envio a Azure Queue",
                    pedido.getId(),
                    e
            );
        }
    }

    // Listar todos los pedidos
    public List<Pedido> listarPedidos() {
        return pedidoRepository.findAll();
    }

    // Buscar pedido por ID
    public Optional<Pedido> buscarPorId(Long id) {
        return pedidoRepository.findById(id);
    }

    // Buscar pedidos de un usuario
    public List<Pedido> buscarPorUsuario(Long usuarioId) {
        return pedidoRepository.findByUsuarioId(usuarioId);
    }

    // Buscar pedidos por estado
    public List<Pedido> buscarPorEstado(String estado) {
        return pedidoRepository.findByEstado(
                estado.trim().toUpperCase()
        );
    }

    // Buscar pedidos de un usuario por estado
    public List<Pedido> buscarPorUsuarioYEstado(
            Long usuarioId,
            String estado
    ) {
        return pedidoRepository.findByUsuarioIdAndEstado(
                usuarioId,
                estado.trim().toUpperCase()
        );
    }

    // Actualizar el estado de un pedido
    public Optional<Pedido> actualizarEstado(
            Long id,
            String estado
    ) {

        if (estado == null || estado.isBlank()) {
            throw new IllegalArgumentException(
                    "El estado no puede estar vacío"
            );
        }

        return pedidoRepository.findById(id).map(pedido -> {

            pedido.setEstado(
                    estado.trim().toUpperCase()
            );

            return pedidoRepository.save(pedido);
        });
    }

    // Eliminar un pedido
    public boolean eliminarPedido(Long id) {

        if (!pedidoRepository.existsById(id)) {
            return false;
        }

        pedidoRepository.deleteById(id);
        return true;
    }
}
