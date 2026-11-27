package cl.checkpoint.pedidos.service;

import cl.checkpoint.pedidos.messaging.PedidoEventPublisher;
import cl.checkpoint.pedidos.model.Pedido;
import cl.checkpoint.pedidos.repository.PedidoRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import java.util.List;

@Service
public class PedidoService {
    private final PedidoRepository repo;
    private final PedidoEventPublisher publisher;

    public PedidoService(PedidoRepository repo, PedidoEventPublisher publisher) {
        this.repo = repo;
        this.publisher = publisher;
    }

    public List<Pedido> listar() {
        return repo.findAll();
    }

    public Pedido obtener(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Registro no encontrado"));
    }

    public Pedido crear(Pedido item) {
        item.setEstado("RECIBIDO");
        Pedido guardado = repo.save(item);
        if (!publisher.habilitado()) {
            return guardado;
        }
        // Productor asincrono: el pedido queda EN_COLA ANTES de publicar, para que la Lambda
        // (que puede responder en milisegundos) no sea sobrescrita por este metodo.
        guardado.setEstado("EN_COLA");
        guardado = repo.save(guardado);
        if (!publisher.publicarPedidoCreado(guardado)) {
            guardado.setEstado("RECIBIDO");
            guardado = repo.save(guardado);
        }
        return guardado;
    }

    /** Usado por la funcion Lambda (rol SERVICE) al terminar de procesar el pedido. */
    public Pedido cambiarEstado(Long id, String estado) {
        Pedido actual = obtener(id);
        actual.setEstado(estado);
        return repo.save(actual);
    }

    public Pedido actualizar(Long id, Pedido item) {
        Pedido actual = obtener(id);
        if (item.getClienteId() != null)
            actual.setClienteId(item.getClienteId());
        if (item.getProducto() != null)
            actual.setProducto(item.getProducto());
        if (item.getCantidad() != null)
            actual.setCantidad(item.getCantidad());
        if (item.getEstado() != null)
            actual.setEstado(item.getEstado());
        return repo.save(actual);
    }

    public void eliminar(Long id) {
        obtener(id);
        repo.deleteById(id);
    }

}
