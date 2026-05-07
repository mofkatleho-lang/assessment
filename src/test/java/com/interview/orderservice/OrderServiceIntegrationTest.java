package com.interview.orderservice;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.interview.orderservice.dto.request.CreateProductRequest;
import com.interview.orderservice.dto.request.OrderItemRequest;
import com.interview.orderservice.dto.request.PlaceOrderRequest;
import com.interview.orderservice.dto.response.OrderResponse;
import com.interview.orderservice.dto.response.ProductResponse;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.BEFORE_EACH_TEST_METHOD)
class OrderServiceIntegrationTest {

    private static final String USER = "admin";
    private static final String PASS = "secret";

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;

    // -------------------------------------------------------------------------
    // Helpers — write operations require HTTP Basic credentials
    // -------------------------------------------------------------------------

    private ProductResponse createProduct(String name, BigDecimal price, int stock) throws Exception {
        var req = new CreateProductRequest(name, null, price, stock);
        MvcResult result = mvc.perform(post("/api/products")
                        .with(httpBasic(USER, PASS))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();
        return mapper.readValue(result.getResponse().getContentAsString(), ProductResponse.class);
    }

    private OrderResponse placeOrder(Long productId, int quantity) throws Exception {
        var req = new PlaceOrderRequest(List.of(new OrderItemRequest(productId, quantity)));
        MvcResult result = mvc.perform(post("/api/orders")
                        .with(httpBasic(USER, PASS))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andReturn();
        return mapper.readValue(result.getResponse().getContentAsString(), OrderResponse.class);
    }

    // -------------------------------------------------------------------------
    // Product tests
    // -------------------------------------------------------------------------

    @Test
    void createAndFetchProduct() throws Exception {
        ProductResponse created = createProduct("Test Widget", new BigDecimal("29.99"), 10);

        assertThat(created.id()).isNotNull();
        assertThat(created.name()).isEqualTo("Test Widget");
        assertThat(created.stockQuantity()).isEqualTo(10);

        mvc.perform(get("/api/products/" + created.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Test Widget"));
    }

    @Test
    void listProductsWithPagination() throws Exception {
        mvc.perform(get("/api/products?page=0&size=5&sortBy=price&direction=asc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content").isArray())
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(5));
    }

    @Test
    void listProductsFilteredByName() throws Exception {
        mvc.perform(get("/api/products?name=keyboard"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Mechanical Keyboard"));
    }

    @Test
    void createProductValidationFails() throws Exception {
        var bad = new CreateProductRequest("Widget", null, null, 5);
        mvc.perform(post("/api/products")
                        .with(httpBasic(USER, PASS))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(bad)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    // -------------------------------------------------------------------------
    // Order placement tests
    // -------------------------------------------------------------------------

    @Test
    void placeOrderSuccessfullyReducesStock() throws Exception {
        ProductResponse product = createProduct("Gadget", new BigDecimal("19.99"), 10);

        OrderResponse order = placeOrder(product.id(), 3);

        assertThat(order.id()).isNotNull();
        assertThat(order.status().name()).isEqualTo("PLACED");
        assertThat(order.totalAmount()).isEqualByComparingTo("59.97");
        assertThat(order.items()).hasSize(1);
        assertThat(order.items().get(0).quantity()).isEqualTo(3);

        mvc.perform(get("/api/products/" + product.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stockQuantity").value(7));
    }

    @Test
    void placeOrderWithMultipleItems() throws Exception {
        ProductResponse p1 = createProduct("Item A", new BigDecimal("10.00"), 20);
        ProductResponse p2 = createProduct("Item B", new BigDecimal("25.00"), 5);

        var req = new PlaceOrderRequest(List.of(
                new OrderItemRequest(p1.id(), 2),
                new OrderItemRequest(p2.id(), 1)
        ));

        mvc.perform(post("/api/orders")
                        .with(httpBasic(USER, PASS))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(req)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.totalAmount").value(45.00))
                .andExpect(jsonPath("$.items.length()").value(2));
    }

    @Test
    void placeOrderFailsOnInsufficientStock() throws Exception {
        ProductResponse product = createProduct("Rare Widget", new BigDecimal("99.99"), 2);

        var req = new PlaceOrderRequest(List.of(new OrderItemRequest(product.id(), 5)));
        mvc.perform(post("/api/orders")
                        .with(httpBasic(USER, PASS))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(req)))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.status").value(422))
                .andExpect(jsonPath("$.message").value(org.hamcrest.Matchers.containsString("Insufficient stock")));
    }

    @Test
    void placeOrderFailsForUnknownProduct() throws Exception {
        var req = new PlaceOrderRequest(List.of(new OrderItemRequest(9999L, 1)));
        mvc.perform(post("/api/orders")
                        .with(httpBasic(USER, PASS))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(req)))
                .andExpect(status().isNotFound());
    }

    @Test
    void placeOrderValidationRejectsEmptyItems() throws Exception {
        var req = new PlaceOrderRequest(List.of());
        mvc.perform(post("/api/orders")
                        .with(httpBasic(USER, PASS))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(mapper.writeValueAsString(req)))
                .andExpect(status().isBadRequest());
    }

    // -------------------------------------------------------------------------
    // Order cancellation tests
    // -------------------------------------------------------------------------

    @Test
    void cancelOrderRestoresStock() throws Exception {
        ProductResponse product = createProduct("Cancellable Item", new BigDecimal("50.00"), 10);
        OrderResponse order = placeOrder(product.id(), 4);

        mvc.perform(get("/api/products/" + product.id()))
                .andExpect(jsonPath("$.stockQuantity").value(6));

        mvc.perform(post("/api/orders/" + order.id() + "/cancel")
                        .with(httpBasic(USER, PASS)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));

        mvc.perform(get("/api/products/" + product.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stockQuantity").value(10));
    }

    @Test
    void cancelOrderTwiceIsRejected() throws Exception {
        ProductResponse product = createProduct("Double Cancel Item", new BigDecimal("20.00"), 5);
        OrderResponse order = placeOrder(product.id(), 1);

        mvc.perform(post("/api/orders/" + order.id() + "/cancel")
                        .with(httpBasic(USER, PASS)))
                .andExpect(status().isOk());

        mvc.perform(post("/api/orders/" + order.id() + "/cancel")
                        .with(httpBasic(USER, PASS)))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409));
    }

    @Test
    void getOrderById() throws Exception {
        ProductResponse product = createProduct("Lookup Item", new BigDecimal("15.00"), 10);
        OrderResponse placed = placeOrder(product.id(), 2);

        mvc.perform(get("/api/orders/" + placed.id()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(placed.id()))
                .andExpect(jsonPath("$.status").value("PLACED"))
                .andExpect(jsonPath("$.items[0].productName").value("Lookup Item"));
    }

    @Test
    void getOrderNotFound() throws Exception {
        mvc.perform(get("/api/orders/99999"))
                .andExpect(status().isNotFound());
    }

    // -------------------------------------------------------------------------
    // Reporting tests
    // -------------------------------------------------------------------------

    @Test
    void topSellingExcludesCancelledOrders() throws Exception {
        ProductResponse product = createProduct("Report Product", new BigDecimal("10.00"), 20);

        placeOrder(product.id(), 5);
        OrderResponse cancelledOrder = placeOrder(product.id(), 3);

        mvc.perform(post("/api/orders/" + cancelledOrder.id() + "/cancel")
                        .with(httpBasic(USER, PASS)))
                .andExpect(status().isOk());

        String today = java.time.LocalDate.now().toString();
        mvc.perform(get("/api/reports/top-selling?startDate=" + today + "&endDate=" + today + "&limit=10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Report Product"))
                .andExpect(jsonPath("$[0].totalQuantitySold").value(5));
    }
}
