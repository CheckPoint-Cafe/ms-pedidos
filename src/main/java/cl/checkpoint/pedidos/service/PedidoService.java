package cl.checkpoint.pedidos.service;

import cl.checkpoint.pedidos.messaging.PedidoEventPublisher;
import cl.checkpoint.pedidos.model.DetallePedido;
import cl.checkpoint.pedidos.model.Pedido;
import cl.checkpoint.pedidos.repository.PedidoRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.ArrayList;
import java.util.List;

@Service
public class PedidoService {
    private final PedidoRepository repo;
    private final PedidoEventPublisher publisher;

    public PedidoService(PedidoRepository repo, PedidoEventPublisher publisher) {
        this.repo = repo;
        this.publisher = publisher;
    }

    @Transactional(readOnly = true)
    public List<Pedido> listar(Long clienteId) {
        return clienteId == null ? repo.findAll() : repo.findByClienteIdOrderByIdDesc(clienteId);
    }

    @Transactional(readOnly = true)
    public Pedido obtener(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Pedido " + id + " no encontrado"));
    }

    /**
     * Guarda el pedido y lo publica en SQS (productor). No es transaccional a proposito:
     * cada save confirma de inmediato, asi la Lambda nunca lee un pedido sin confirmar.
     */
    public Pedido crear(Pedido item) {
        normalizarContenido(item, item.getDetalles());
        item.setEstado("RECIBIDO");
        Pedido guardado = repo.save(item);
        if (!publisher.habilitado()) {
            return guardado;
        }
        // El pedido queda EN_COLA ANTES de publicar, para que la Lambda
        // (que puede responder en milisegundos) no sea sobrescrita por este metodo.
        repo.actualizarEstado(guardado.getId(), "EN_COLA");
        guardado.setEstado("EN_COLA");
        if (!publisher.publicarPedidoCreado(guardado)) {
            repo.actualizarEstado(guardado.getId(), "RECIBIDO");
            guardado.setEstado("RECIBIDO");
        }
        return guardado;
    }

    /** Usado por la funcion Lambda (rol SERVICE) al terminar de procesar el pedido. */
    @Transactional
    public Pedido cambiarEstado(Long id, String estado) {
        Pedido actual = obtener(id);
        actual.setEstado(estado);
        return repo.save(actual);
    }

    /** PUT: reemplaza cliente y contenido; el estado solo cambia por PATCH /estado. */
    @Transactional
    public Pedido actualizar(Long id, Pedido item) {
        Pedido actual = obtener(id);
        actual.setClienteId(item.getClienteId());
        actual.setProducto(item.getProducto());
        actual.setCantidad(item.getCantidad());
        normalizarContenido(actual, item.getDetalles());
        return repo.save(actual);
    }

    @Transactional
    public void eliminar(Long id) {
        repo.delete(obtener(id)); // cascade = ALL borra tambien sus detalles
    }

    /**
     * Deja el pedido con al menos un detalle enlazado a el:
     * - sin detalles: crea uno a partir de producto + cantidad;
     * - con detalles: producto y cantidad pasan a ser el resumen (primer producto y total de unidades).
     */
    private void normalizarContenido(Pedido pedido, List<DetallePedido> detallesRecibidos) {
        List<DetallePedido> nuevos = detallesRecibidos == null ? new ArrayList<>() : new ArrayList<>(detallesRecibidos);
        if (nuevos.isEmpty()) {
            nuevos.add(new DetallePedido(pedido.getProducto(), pedido.getCantidad()));
        } else {
            pedido.setProducto(nuevos.size() == 1 ? nuevos.get(0).getProducto()
                    : nuevos.get(0).getProducto() + " y " + (nuevos.size() - 1) + " mas");
            pedido.setCantidad(nuevos.stream().mapToInt(DetallePedido::getCantidad).sum());
        }
        pedido.reemplazarDetalles(nuevos);
    }
}
