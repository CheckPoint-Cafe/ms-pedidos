package cl.checkpoint.pedidos;

import cl.checkpoint.pedidos.model.Pedido;
import cl.checkpoint.pedidos.repository.PedidoRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Relacion JPA Pedido 1..N DetallePedido: alta en cascada, resumen y borrado huerfano. */
@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:pedidosrel;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class RelacionDetallesTests {

    @Autowired
    MockMvc mvc;

    @Autowired
    PedidoRepository repo;

    private static RequestPostProcessor admin() {
        return jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMIN"));
    }

    @Test
    void pedidoConVariosDetallesSeGuardaEnCascada() throws Exception {
        String json = mvc.perform(post("/api/pedidos").with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"clienteId": 7, "detalles": [
                                  {"producto": "Cafe latte", "cantidad": 2, "precioUnitario": 2500},
                                  {"producto": "Brownie", "cantidad": 1, "precioUnitario": 1800}]}"""))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.detalles.length()").value(2))
                .andExpect(jsonPath("$.cantidad").value(3))
                .andExpect(jsonPath("$.producto").value("Cafe latte y 1 mas"))
                .andExpect(jsonPath("$.estado").value("RECIBIDO"))
                .andReturn().getResponse().getContentAsString();
        long id = JsonPath.<Number>read(json, "$.id").longValue();

        Pedido guardado = repo.findById(id).orElseThrow();
        assertThat(guardado.getDetalles()).hasSize(2)
                .allSatisfy(d -> assertThat(d.getPedido().getId()).isEqualTo(id));

        mvc.perform(get("/api/pedidos").param("clienteId", "7").with(admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].detalles[1].producto").value("Brownie"));
    }

    @Test
    void pedidoSimpleCreaUnDetalleYPutReemplazaLasLineas() throws Exception {
        String json = mvc.perform(post("/api/pedidos").with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"clienteId\":1,\"producto\":\"Te verde\",\"cantidad\":1}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.detalles[0].producto").value("Te verde"))
                .andReturn().getResponse().getContentAsString();
        long id = JsonPath.<Number>read(json, "$.id").longValue();

        mvc.perform(put("/api/pedidos/" + id).with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"clienteId\":1,\"detalles\":[{\"producto\":\"Mocha\",\"cantidad\":4}]}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.detalles.length()").value(1))
                .andExpect(jsonPath("$.detalles[0].producto").value("Mocha"))
                .andExpect(jsonPath("$.cantidad").value(4));

        assertThat(repo.findById(id).orElseThrow().getDetalles()).hasSize(1);
    }

    @Test
    void detalleInvalidoDevuelve400ConElCampoAnidado() throws Exception {
        mvc.perform(post("/api/pedidos").with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"clienteId\":1,\"detalles\":[{\"producto\":\"\",\"cantidad\":0}]}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.campos['detalles[0].cantidad']").exists());
    }

    @Test
    void elClienteNoPuedeFijarElEstado() throws Exception {
        mvc.perform(post("/api/pedidos").with(admin()).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"clienteId\":1,\"producto\":\"Cafe\",\"cantidad\":1,\"estado\":\"ENTREGADO\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("RECIBIDO"));
    }
}
