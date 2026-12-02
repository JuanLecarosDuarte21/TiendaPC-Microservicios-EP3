package com.tiendapc.notificaciones.service;

import com.tiendapc.notificaciones.model.Notificacion;
import com.tiendapc.notificaciones.repository.NotificacionRepository;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class NotificacionService {

    private final NotificacionRepository notificacionRepository;

    public NotificacionService(
            NotificacionRepository notificacionRepository) {
        this.notificacionRepository = notificacionRepository;
    }

    // Crear una notificacion evitando duplicados
    public Notificacion crearNotificacion(
            Notificacion notificacion) {

        Long pedidoId = notificacion.getPedidoId();

        if (pedidoId != null) {

            if (pedidoId <= 0) {
                throw new IllegalArgumentException(
                        "El ID del pedido debe ser mayor que cero");
            }

            Optional<Notificacion> existente =
                    notificacionRepository.findByPedidoId(pedidoId);

            if (existente.isPresent()) {
                return existente.get();
            }
        }

        notificacion.setId(null);
        notificacion.setEstado("PENDIENTE");
        notificacion.setFechaCreacion(null);

        try {

            return notificacionRepository
                    .saveAndFlush(notificacion);

        } catch (DataIntegrityViolationException e) {

            // Controlar solicitudes simultaneas
            // para un mismo pedido
            if (pedidoId != null) {

                return notificacionRepository
                        .findByPedidoId(pedidoId)
                        .orElseThrow(() -> e);
            }

            throw e;
        }
    }

    // Listar todas las notificaciones
    public List<Notificacion> listarNotificaciones() {
        return notificacionRepository.findAll();
    }

    // Buscar una notificacion por ID
    public Optional<Notificacion> buscarPorId(Long id) {
        return notificacionRepository.findById(id);
    }

    // Buscar una notificacion por ID del pedido
    public Optional<Notificacion> buscarPorPedidoId(
            Long pedidoId) {

        return notificacionRepository
                .findByPedidoId(pedidoId);
    }

    // Buscar notificaciones por destinatario
    public List<Notificacion> buscarPorDestinatario(
            String destinatario) {

        return notificacionRepository
                .findByDestinatario(destinatario);
    }

    // Buscar notificaciones por tipo
    public List<Notificacion> buscarPorTipo(String tipo) {

        return notificacionRepository.findByTipo(
                tipo.trim().toUpperCase());
    }

    // Buscar notificaciones por estado
    public List<Notificacion> buscarPorEstado(String estado) {

        return notificacionRepository.findByEstado(
                estado.trim().toUpperCase());
    }

    // Buscar notificaciones por destinatario y estado
    public List<Notificacion> buscarPorDestinatarioYEstado(
            String destinatario, String estado) {

        return notificacionRepository
                .findByDestinatarioAndEstado(
                        destinatario,
                        estado.trim().toUpperCase());
    }

    // Actualizar el estado de una notificacion
    public Optional<Notificacion> actualizarEstado(
            Long id, String estado) {

        if (estado == null || estado.isBlank()) {

            throw new IllegalArgumentException(
                    "El estado no puede estar vacio");
        }

        return notificacionRepository.findById(id)
                .map(notificacion -> {

                    notificacion.setEstado(
                            estado.trim().toUpperCase());

                    return notificacionRepository.save(
                            notificacion);
                });
    }

    // Eliminar una notificacion
    public boolean eliminarNotificacion(Long id) {

        if (!notificacionRepository.existsById(id)) {
            return false;
        }

        notificacionRepository.deleteById(id);
        return true;
    }
}
