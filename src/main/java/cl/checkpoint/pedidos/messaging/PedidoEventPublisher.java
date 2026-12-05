package cl.checkpoint.pedidos.messaging;

import cl.checkpoint.pedidos.model.Pedido;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.sqs.SqsClient;
import software.amazon.awssdk.services.sqs.model.MessageAttributeValue;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Productor: publica el evento PEDIDO_CREADO en AWS SQS.
 * La funcion Lambda fn-pedidos consume la cola y actualiza el estado del pedido.
 * Las credenciales se obtienen de la cadena por defecto del SDK (rol LabRole de la instancia EC2).
 */
@Component
public class PedidoEventPublisher {
    private static final Logger log = LoggerFactory.getLogger(PedidoEventPublisher.class);

    private final String queueUrl;
    private final ObjectMapper mapper;
    private final SqsClient sqs;

    public PedidoEventPublisher(@Value("${aws.sqs.queue-url}") String queueUrl,
            @Value("${aws.region}") String region,
            ObjectMapper mapper) {
        this.queueUrl = queueUrl == null ? "" : queueUrl.trim();
        this.mapper = mapper;
        this.sqs = this.queueUrl.isEmpty() ? null : SqsClient.builder().region(Region.of(region)).build();
        if (sqs == null) {
            log.warn("aws.sqs.queue-url no configurada: los pedidos no se publicaran en SQS");
        }
    }

    public boolean habilitado() {
        return sqs != null;
    }

    /** @return true si el mensaje quedo encolado */
    public boolean publicarPedidoCreado(Pedido pedido) {
        if (sqs == null) {
            return false;
        }
        Map<String, Object> evento = new LinkedHashMap<>();
        evento.put("tipo", "PEDIDO_CREADO");
        evento.put("pedidoId", pedido.getId());
        evento.put("clienteId", pedido.getClienteId());
        evento.put("producto", pedido.getProducto());
        evento.put("cantidad", pedido.getCantidad());
        evento.put("detalles", pedido.getDetalles().stream()
                .map(d -> Map.of("producto", d.getProducto(), "cantidad", d.getCantidad()))
                .toList());
        evento.put("fecha", Instant.now().toString());
        try {
            String body = mapper.writeValueAsString(evento);
            String messageId = sqs.sendMessage(SendMessageRequest.builder()
                    .queueUrl(queueUrl)
                    .messageBody(body)
                    .messageAttributes(Map.of("tipo", MessageAttributeValue.builder()
                            .dataType("String").stringValue("PEDIDO_CREADO").build()))
                    .build()).messageId();
            log.info("Pedido {} publicado en SQS (messageId={})", pedido.getId(), messageId);
            return true;
        } catch (JsonProcessingException e) {
            log.error("No se pudo serializar el pedido {}", pedido.getId(), e);
        } catch (RuntimeException e) {
            // El pedido ya quedo guardado; se registra el error para reintentar manualmente
            log.error("No se pudo publicar el pedido {} en SQS: {}", pedido.getId(), e.getMessage());
        }
        return false;
    }

    @PreDestroy
    void cerrar() {
        if (sqs != null) {
            sqs.close();
        }
    }
}
