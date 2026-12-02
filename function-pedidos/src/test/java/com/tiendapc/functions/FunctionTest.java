package com.tiendapc.functions;

import com.microsoft.azure.functions.ExecutionContext;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import com.sun.net.httpserver.HttpServer;
import com.sun.net.httpserver.HttpExchange;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.AfterEach;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

public class FunctionTest {

    private HttpServer servidor;

    private final ObjectMapper mapper =
            new ObjectMapper();

    private final AtomicReference<String> notificacionRecibida =
            new AtomicReference<>();

    private final AtomicReference<String> metodoUsuario =
            new AtomicReference<>();

    private final AtomicReference<String> metodoNotificacion =
            new AtomicReference<>();

    private final String mensajeValido = """
            {
                "evento": "PEDIDO_CREADO",
                "pedidoId": 1,
                "usuarioId": 1,
                "total": 150000,
                "estado": "PENDIENTE",
                "fechaEvento": "2026-12-01T08:51:35Z"
            }
            """;

    private ExecutionContext crearContexto() {

        ExecutionContext context =
                mock(ExecutionContext.class);

        when(context.getLogger()).thenReturn(
                Logger.getLogger("FunctionTest")
        );

        return context;
    }

    // Crear un API Gateway simulado
    private String crearServidor(
            int estadoUsuario,
            int estadoNotificacion) throws IOException {

        servidor = HttpServer.create(
                new InetSocketAddress("127.0.0.1", 0), 0
        );

        // Simular ms-usuarios
        servidor.createContext("/api/usuarios/1", exchange -> {

            metodoUsuario.set(
                    exchange.getRequestMethod()
            );

            String respuesta = """
                    {
                        "id": 1,
                        "nombre": "Usuario",
                        "apellido": "Prueba",
                        "correo": "prueba@example.com"
                    }
                    """;

            responder(
                    exchange,
                    estadoUsuario,
                    respuesta
            );
        });

        // Simular ms-notificaciones
        servidor.createContext("/api/notificaciones", exchange -> {

            metodoNotificacion.set(
                    exchange.getRequestMethod()
            );

            String cuerpo = new String(
                    exchange.getRequestBody().readAllBytes(),
                    StandardCharsets.UTF_8
            );

            notificacionRecibida.set(cuerpo);

            responder(
                    exchange,
                    estadoNotificacion,
                    """
                    {
                        "id": 1,
                        "pedidoId": 1,
                        "estado": "PENDIENTE"
                    }
                    """
            );
        });

        servidor.start();

        return "http://127.0.0.1:"
                + servidor.getAddress().getPort();
    }

    private void responder(
            HttpExchange exchange,
            int estado,
            String contenido) throws IOException {

        byte[] respuesta = contenido.getBytes(
                StandardCharsets.UTF_8
        );

        try {

            exchange.getResponseHeaders().set(
                    "Content-Type",
                    "application/json"
            );

            exchange.sendResponseHeaders(
                    estado,
                    respuesta.length
            );

            exchange.getResponseBody().write(respuesta);

        } finally {
            exchange.close();
        }
    }

    @AfterEach
    public void detenerServidor() {

        if (servidor != null) {
            servidor.stop(0);
        }
    }

    // Prueba 1: procesar correctamente un pedido
    @Test
    public void procesarPedidoValido() throws Exception {

        String gatewayUrl = crearServidor(200, 201);

        Function function = new Function(gatewayUrl);

        ExecutionContext context = crearContexto();

        assertDoesNotThrow(
                () -> function.run(mensajeValido, context)
        );

        assertEquals("GET", metodoUsuario.get());
        assertEquals("POST", metodoNotificacion.get());

        assertNotNull(notificacionRecibida.get());

        JsonNode notificacion = mapper.readTree(
                notificacionRecibida.get()
        );

        assertEquals(
                1L,
                notificacion.path("pedidoId").asLong()
        );

        assertEquals(
                "prueba@example.com",
                notificacion.path("destinatario").asText()
        );

        assertEquals(
                "PEDIDO_CREADO",
                notificacion.path("tipo").asText()
        );

        assertFalse(
                notificacion.path("mensaje").asText().isBlank()
        );
    }

    // Prueba 2: rechazar un evento invalido
    @Test
    public void rechazarEventoInvalido() {

        Function function = new Function(null);

        ExecutionContext context = crearContexto();

        String mensaje = """
                {
                    "evento": "EVENTO_INVALIDO",
                    "pedidoId": 1
                }
                """;

        assertThrows(
                IllegalArgumentException.class,
                () -> function.run(mensaje, context)
        );
    }

    // Prueba 3: rechazar pedidos sin datos
    @Test
    public void rechazarPedidoSinDatos() {

        Function function = new Function(null);

        ExecutionContext context = crearContexto();

        String mensaje = """
                {
                    "evento": "PEDIDO_CREADO"
                }
                """;

        assertThrows(
                IllegalArgumentException.class,
                () -> function.run(mensaje, context)
        );
    }

    // Prueba 4: controlar un usuario inexistente
    @Test
    public void rechazarUsuarioInexistente() throws Exception {

        String gatewayUrl = crearServidor(404, 201);

        Function function = new Function(gatewayUrl);

        ExecutionContext context = crearContexto();

        IllegalStateException error = assertThrows(
                IllegalStateException.class,
                () -> function.run(mensajeValido, context)
        );

        assertTrue(
                error.getMessage().contains("404")
        );

        assertNull(notificacionRecibida.get());
    }

    // Prueba 5: controlar errores de ms-notificaciones
    @Test
    public void controlarErrorNotificacion() throws Exception {

        String gatewayUrl = crearServidor(200, 500);

        Function function = new Function(gatewayUrl);

        ExecutionContext context = crearContexto();

        IllegalStateException error = assertThrows(
                IllegalStateException.class,
                () -> function.run(mensajeValido, context)
        );

        assertTrue(
                error.getMessage().contains("500")
        );

        assertNotNull(notificacionRecibida.get());
    }
}