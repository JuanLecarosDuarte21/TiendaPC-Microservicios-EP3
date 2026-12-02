package com.tiendapc.notificaciones.repository;

import com.tiendapc.notificaciones.model.Notificacion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface NotificacionRepository
        extends JpaRepository<Notificacion, Long> {

    List<Notificacion> findByDestinatario(
            String destinatario);

    List<Notificacion> findByTipo(
            String tipo);

    List<Notificacion> findByEstado(
            String estado);

    List<Notificacion> findByDestinatarioAndEstado(
            String destinatario, String estado);

    // Buscar una notificacion por el ID del pedido
    Optional<Notificacion> findByPedidoId(
            Long pedidoId);
}
