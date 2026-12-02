package com.tiendapc.notificaciones;

import com.tiendapc.notificaciones.model.Notificacion;
import com.tiendapc.notificaciones.repository.NotificacionRepository;
import com.tiendapc.notificaciones.service.NotificacionService;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class NotificacionServiceTest {

    private NotificacionRepository repository;
    private NotificacionService service;

    @BeforeEach
    void configurar() {

        repository = mock(NotificacionRepository.class);
        service = new NotificacionService(repository);
    }

    private Notificacion crearEjemplo(Long pedidoId) {

        Notificacion notificacion = new Notificacion();

        notificacion.setPedidoId(pedidoId);
        notificacion.setDestinatario("usuario-1");
        notificacion.setMensaje("Pedido creado correctamente");
        notificacion.setTipo("PEDIDO");

        return notificacion;
    }

    // Prueba 1: Crear una nueva notificacion
    @Test
    void crearNotificacionNueva() {

        Notificacion notificacion = crearEjemplo(1L);

        when(repository.findByPedidoId(1L))
                .thenReturn(Optional.empty());

        when(repository.saveAndFlush(notificacion))
                .thenReturn(notificacion);

        Notificacion resultado =
                service.crearNotificacion(notificacion);

        assertNotNull(resultado);
        assertEquals(1L, resultado.getPedidoId());
        assertEquals("PENDIENTE", resultado.getEstado());

        verify(repository, times(1))
                .saveAndFlush(notificacion);
    }

    // Prueba 2: Evitar una notificacion duplicada
    @Test
    void evitarNotificacionDuplicada() {

        Notificacion existente = crearEjemplo(1L);
        existente.setId(10L);

        Notificacion nueva = crearEjemplo(1L);

        when(repository.findByPedidoId(1L))
                .thenReturn(Optional.of(existente));

        Notificacion resultado =
                service.crearNotificacion(nueva);

        assertSame(existente, resultado);
        assertEquals(10L, resultado.getId());

        verify(repository, never())
                .saveAndFlush(any(Notificacion.class));
    }

    // Prueba 3: Simular solicitudes simultaneas
    @Test
    void controlarConflictoDeDuplicados() {

        Notificacion existente = crearEjemplo(1L);
        existente.setId(10L);

        Notificacion nueva = crearEjemplo(1L);

        when(repository.findByPedidoId(1L))
                .thenReturn(Optional.empty())
                .thenReturn(Optional.of(existente));

        when(repository.saveAndFlush(nueva))
                .thenThrow(new DataIntegrityViolationException(
                        "Pedido duplicado"));

        Notificacion resultado =
                service.crearNotificacion(nueva);

        assertSame(existente, resultado);
        assertEquals(10L, resultado.getId());

        verify(repository, times(2))
                .findByPedidoId(1L);
    }

    // Prueba 4: Rechazar un pedido invalido
    @Test
    void rechazarPedidoInvalido() {

        Notificacion notificacion = crearEjemplo(-1L);

        assertThrows(
                IllegalArgumentException.class,
                () -> service.crearNotificacion(notificacion)
        );

        verifyNoInteractions(repository);
    }

    // Prueba 5: Mantener las notificaciones manuales
    @Test
    void crearNotificacionSinPedido() {

        Notificacion notificacion = crearEjemplo(null);

        when(repository.saveAndFlush(notificacion))
                .thenReturn(notificacion);

        Notificacion resultado =
                service.crearNotificacion(notificacion);

        assertNotNull(resultado);
        assertNull(resultado.getPedidoId());

        verify(repository, times(1))
                .saveAndFlush(notificacion);
    }
}
