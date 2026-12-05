package cl.checkpoint.pedidos.model;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Linea de un pedido (lado "muchos" de la relacion Pedido 1..N DetallePedido). */
@Entity
@Table(name = "detalle_pedido")
public class DetallePedido {
  @Id
  @GeneratedValue(strategy = GenerationType.IDENTITY)
  private Long id;

  /** Clave foranea pedido_id -> pedido.id. Se ignora en el JSON para evitar ciclos. */
  @JsonIgnore
  @ManyToOne(fetch = FetchType.LAZY, optional = false)
  @JoinColumn(name = "pedido_id", nullable = false, foreignKey = @ForeignKey(name = "fk_detalle_pedido"))
  private Pedido pedido;

  @NotBlank(message = "El producto del detalle es obligatorio")
  @Size(max = 100, message = "El producto admite hasta 100 caracteres")
  @Column(nullable = false, length = 100)
  private String producto;

  @NotNull(message = "La cantidad del detalle es obligatoria")
  @Min(value = 1, message = "La cantidad del detalle debe ser al menos 1")
  @Column(nullable = false)
  private Integer cantidad;

  @PositiveOrZero(message = "El precio unitario no puede ser negativo")
  @Column(precision = 10, scale = 2)
  private BigDecimal precioUnitario;

  public DetallePedido() {
  }

  public DetallePedido(String producto, Integer cantidad) {
    this.producto = producto;
    this.cantidad = cantidad;
  }

  public Long getId() {
    return id;
  }

  public Pedido getPedido() {
    return pedido;
  }

  void setPedido(Pedido pedido) {
    this.pedido = pedido;
  }

  public String getProducto() {
    return producto;
  }

  public void setProducto(String producto) {
    this.producto = producto;
  }

  public Integer getCantidad() {
    return cantidad;
  }

  public void setCantidad(Integer cantidad) {
    this.cantidad = cantidad;
  }

  public BigDecimal getPrecioUnitario() {
    return precioUnitario;
  }

  public void setPrecioUnitario(BigDecimal precioUnitario) {
    this.precioUnitario = precioUnitario;
  }
}
