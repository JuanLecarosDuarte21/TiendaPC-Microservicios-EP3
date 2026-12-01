
package com.tiendapc.pedidos.config;

import com.azure.identity.ManagedIdentityCredentialBuilder;
import com.azure.storage.queue.QueueClient;
import com.azure.storage.queue.QueueClientBuilder;
import com.azure.storage.queue.QueueMessageEncoding;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConditionalOnProperty(
        name = "tiendapc.queue.enabled",
        havingValue = "true"
)
public class AzureQueueConfig {

    @Bean
    public QueueClient queueClient(
            @Value("${tiendapc.queue.endpoint}") String endpoint,
            @Value("${tiendapc.queue.name}") String queueName,
            @Value("${tiendapc.queue.client-id}") String clientId) {

        return new QueueClientBuilder()
                .endpoint(endpoint)
                .queueName(queueName)
                .credential(
                        new ManagedIdentityCredentialBuilder()
                                .clientId(clientId)
                                .build()
                )
                .messageEncoding(QueueMessageEncoding.BASE64)
                .buildClient();
    }
}
