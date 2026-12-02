package com.tiendapc.functions;

import com.microsoft.azure.functions.ExecutionContext;
import com.microsoft.azure.functions.annotation.FunctionName;
import com.microsoft.azure.functions.annotation.QueueTrigger;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;

public class Function {

    private final String gatewayBaseUrl;

    private static final ObjectMapper mapper =
            new ObjectMapper();

    private static final HttpClient httpClient =
            HttpClient.newBuilder()
                    .connectTimeout(Duration.ofSeconds(10))
                    .build();

    // Constructor utilizado por Azure Functions
    public Function() {
        this(System.getenv("GATEWAY_BASE_URL"));
    }

    // Constructor utilizado por las pruebas unitarias
    Function(String gatewayBaseUrl) {
        this.gatewayBaseUrl = gatewayBaseUrl;
    }

    @FunctionName("ProcesarPedidoCreado")
    public void run(
            @QueueTrigger(
                    name = "mensaje",
                    queueName = "pedidos-creados",
                    connection = "PedidosStorage"
            ) String mensaje,
            final ExecutionContext context) throws Exception {

        context.getLogger().info(
                "Mensaje recibido desde Azure Queue Storage"
        );

        // Interpretar el mensaje JSON
        JsonNode pedido = mapper.readTree(mensaje);

        if (pedido == null || !pedido.isObject()) {
            throw new IllegalArgumentException(
                    "El mensaje no contiene un objeto JSON valido"
            );
        }

        String evento = pedido.path("evento").asText();

        if (!"PEDIDO_CREADO".equals(evento)) {
            throw new IllegalArgumentException(
                    "Tipo de evento no reconocido: " + evento
            );
        }

        long pedidoId = pedido.path("pedidoId").asLong();
        long usuarioId = pedido.path("usuarioId").asLong();

        if (pedidoId <= 0 || usuarioId <= 0
                || !pedido.path("total").isNumber()
                || pedido.path("total").decimalValue().signum() <= 0) {

            throw new IllegalArgumentException(
                    "El mensaje contiene datos de pedido invalidos"
            );
        }

        String total = pedido.path("total").asText();
        String estado = pedido.path("estado").asText();
        String fechaEvento = pedido.path("fechaEvento").asText();

        // Registrar los datos del evento
        context.getLogger().info("Evento: " + evento);
        context.getLogger().info("Pedido ID: " + pedidoId);
        context.getLogger().info("Usuario ID: " + usuarioId);
        context.getLogger().info("Total: " + total);
        context.getLogger().info("Estado: " + estado);
        context.getLogger().info("Fecha del evento: " + fechaEvento);

        context.getLogger().info(
                "Evento de pedido interpretado correctamente"
        );

        // Obtener la URL privada del API Gateway
        String gatewayUrl = gatewayBaseUrl;

        if (gatewayUrl == null || gatewayUrl.isBlank()) {
            throw new IllegalStateException(
                    "GATEWAY_BASE_URL no esta configurada"
            );
        }

        gatewayUrl = gatewayUrl.trim().replaceAll("/+$", "");

        // Consultar el usuario mediante el API Gateway
        HttpRequest solicitudUsuario = HttpRequest.newBuilder()
                .uri(URI.create(
                        gatewayUrl + "/api/usuarios/" + usuarioId))
                .timeout(Duration.ofSeconds(15))
                .header("Accept", "application/json")
                .GET()
                .build();

        HttpResponse<String> respuestaUsuario =
                httpClient.send(
                        solicitudUsuario,
                        HttpResponse.BodyHandlers.ofString()
                );

        context.getLogger().info(
                "Respuesta ms-usuarios: HTTP "
                        + respuestaUsuario.statusCode()
        );

        if (respuestaUsuario.statusCode() != 200) {
            throw new IllegalStateException(
                    "No se pudo consultar el usuario. HTTP "
                            + respuestaUsuario.statusCode()
            );
        }

        JsonNode usuario = mapper.readTree(
                respuestaUsuario.body()
        );

        if (usuario == null || !usuario.isObject()) {
            throw new IllegalStateException(
                    "Respuesta de usuario invalida"
            );
        }

        String correo = usuario.path("correo").asText("");

        if (correo.isBlank()) {
            throw new IllegalStateException(
                    "El usuario no tiene un correo valido"
            );
        }

        // Preparar la notificacion del pedido
        ObjectNode notificacion = mapper.createObjectNode();

        notificacion.put("pedidoId", pedidoId);
        notificacion.put("destinatario", correo);
        notificacion.put("tipo", "PEDIDO_CREADO");

        notificacion.put(
                "mensaje",
                "Su pedido Nro. " + pedidoId
                        + " ha sido creado correctamente."
                        + " Total: " + total
                        + ". Estado: " + estado
        );

        // Enviar la notificacion mediante el API Gateway
        HttpRequest solicitudNotificacion =
                HttpRequest.newBuilder()
                        .uri(URI.create(
                                gatewayUrl + "/api/notificaciones"))
                        .timeout(Duration.ofSeconds(15))
                        .header(
                                "Content-Type",
                                "application/json"
                        )
                        .header("Accept", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(
                                mapper.writeValueAsString(notificacion)
                        ))
                        .build();

        HttpResponse<String> respuestaNotificacion =
                httpClient.send(
                        solicitudNotificacion,
                        HttpResponse.BodyHandlers.ofString()
                );

        context.getLogger().info(
                "Respuesta ms-notificaciones: HTTP "
                        + respuestaNotificacion.statusCode()
        );

        if (respuestaNotificacion.statusCode() != 201
                && respuestaNotificacion.statusCode() != 200) {

            throw new IllegalStateException(
                    "No se pudo registrar la notificacion. HTTP "
                            + respuestaNotificacion.statusCode()
            );
        }

        context.getLogger().info(
                "Notificacion registrada correctamente para el pedido "
                        + pedidoId
        );

        context.getLogger().info(
                "Evento PEDIDO_CREADO procesado correctamente"
        );
    }
}