package cl.checkpoint.pedidos.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.hibernate.annotations.CreationTimestamp;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

/**
 * Pedido de la cafeteria. Lado "uno" de la relacion 1..N con {@link DetallePedido}.
 * Acepta un producto simple (producto + cantidad) o una lista de detalles; en ambos casos
 * el pedido queda con al menos una linea y producto/cantidad resumen el contenido.
 */
@Entity
@Table(name = "pedido", indexes = @Index(name = "idx_pedido_cliente", columnList = "clienteId"))
public class Pedido {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  @NotNull(message = "El clienteId es obligatorio")
  @Positive(message = "El clienteId debe ser positivo")
  private Long clienteId;

  @Size(max = 100, message = "El producto admite hasta 100 caracteres")
  private String producto;

  @Min(value = 1, message = "La cantidad debe ser al menos 1")
  private Integer cantidad;

  /** Lo gestiona el sistema: RECIBIDO -> EN_COLA -> EN_PREPARACION / RECHAZADO -> ENTREGADO. */
  @JsonProperty(access = JsonProperty.Access.READ_ONLY)
  @Column(length = 20)
  private String estado;

  @JsonProperty(access = JsonProperty.Access.READ_ONLY)
  @CreationTimestamp
  @Column(updatable = false)
  private Instant fechaCreacion;

  @Valid
  @OneToMany(mappedBy = "pedido", cascade = CascadeType.ALL, orphanRemoval = true)
  @OrderBy("id ASC")
  private List<DetallePedido> detalles = new ArrayList<>();

  /** Regla: se debe indicar producto + cantidad, o al menos un detalle. */
  @JsonIgnore
  @AssertTrue(message = "Indique producto y cantidad, o una lista de detalles")
  public boolean isContenidoValido() {
    boolean simple = producto != null && !producto.isBlank() && cantidad != null;
    return simple || (detalles != null && !detalles.isEmpty());
  }

  /** Reemplaza las lineas manteniendo sincronizados ambos lados de la relacion. */
  public void reemplazarDetalles(List<DetallePedido> nuevos) {
    detalles.forEach(d -> d.setPedido(null));
    detalles.clear();
    if (nuevos != null) {
      nuevos.forEach(this::agregarDetalle);
    }
  }

  public void agregarDetalle(DetallePedido detalle) {
    detalle.setPedido(this);
    detalles.add(detalle);
  }

  public Long getId() {
    return id;
  }

  public Long getClienteId() {
    return clienteId;
  }

  public void setClienteId(Long value) {
    this.clienteId = value;
  }

  public String getProducto() {
    return producto;
  }

  public void setProducto(String value) {
    this.producto = value;
  }

  public Integer getCantidad() {
    return cantidad;
  }

  public void setCantidad(Integer value) {
    this.cantidad = value;
  }

  public String getEstado() {
    return estado;
  }

  public void setEstado(String value) {
    this.estado = value;
  }

  public Instant getFechaCreacion() {
    return fechaCreacion;
  }

  public List<DetallePedido> getDetalles() {
    return detalles;
  }

  public void setDetalles(List<DetallePedido> detalles) {
    this.detalles = detalles == null ? new ArrayList<>() : detalles;
  }
}
