package com.example.order.client;

import com.example.order.dto.CreateOrderRequest;
import com.example.order.exception.ProductServiceUnavailableException;
import com.example.order.service.OrderService;
import com.github.tomakehurst.wiremock.junit5.WireMockExtension;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import static com.github.tomakehurst.wiremock.client.WireMock.*;
import static com.github.tomakehurst.wiremock.core.WireMockConfiguration.wireMockConfig;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
class ProductClientIntegrationTest {

    @RegisterExtension
    static WireMockExtension wireMock = WireMockExtension.newInstance()
            .options(wireMockConfig().dynamicPort())
            .build();

    @DynamicPropertySource
    static void registerProperties(DynamicPropertyRegistry registry) {
        registry.add("product-service.url", wireMock::baseUrl);
    }

    @Autowired private OrderService orderService;

    @AfterEach
    void resetStubs() {
        wireMock.resetAll();
    }

    @Test
    void placeOrder_succeedsWhenProductServiceReturns200() {
        wireMock.stubFor(get(urlEqualTo("/products/1"))
                .willReturn(aResponse()
                        .withStatus(200)
                        .withHeader("Content-Type", "application/json")
                        .withBody("""
                                {"id":1,"name":"Widget","price":10.00,"stockQuantity":100}
                                """)));

        var order = orderService.placeOrder(new CreateOrderRequest(1L, 2));

        assertThat(order.getProductName()).isEqualTo("Widget");
        assertThat(order.getTotalPrice()).isEqualByComparingTo("20.00");
    }

    @Test
    void placeOrder_fallbackFiresOnProductService5xx() {
        wireMock.stubFor(get(urlEqualTo("/products/1"))
                .willReturn(aResponse().withStatus(500)));

        assertThatThrownBy(() -> orderService.placeOrder(new CreateOrderRequest(1L, 2)))
                .isInstanceOf(ProductServiceUnavailableException.class)
                .hasMessageContaining("Product service unavailable");
    }
}
