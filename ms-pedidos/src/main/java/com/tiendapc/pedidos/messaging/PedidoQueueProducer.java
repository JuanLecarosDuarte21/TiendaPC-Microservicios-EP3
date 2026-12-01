
package com.tiendapc.pedidos.messaging;

import com.azure.storage.queue.QueueClient;
import com.azure.storage.queue.models.SendMessageResult;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;

@Service
public class PedidoQueueProducer {

    private static final Logger log =
            LoggerFactory.getLogger(PedidoQueueProducer.class);

    private final ObjectProvider<QueueClient> queueClientProvider;

    public PedidoQueueProducer(
            ObjectProvider<QueueClient> queueClientProvider) {

        this.queueClientProvider = queueClientProvider;
    }

    public void publicar(String mensaje) {

        QueueClient queueClient =
                queueClientProvider.getIfAvailable();

        if (queueClient == null) {
            log.debug("Azure Queue Storage deshabilitado");
            return;
        }

        SendMessageResult resultado =
                queueClient.sendMessage(mensaje);

        log.info(
                "Evento de pedido publicado en Azure Queue. Message ID: {}",
                resultado.getMessageId()
        );
    }
}
