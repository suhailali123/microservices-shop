package com.shop.payment;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.mockito.Mockito.*;

import com.shop.payment.event.PaymentEvent;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@Testcontainers
@SpringBootTest(properties = "payment.failure-threshold=100.00")
@AutoConfigureMockMvc
class PaymentServiceIntegrationTest {
    @Container
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("payment_test").withUsername("test").withPassword("test");

    @DynamicPropertySource
    static void databaseProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", POSTGRES::getUsername);
        registry.add("spring.datasource.password", POSTGRES::getPassword);
    }

    @Autowired MockMvc mvc;
    @MockBean(name = "kafkaTemplate") KafkaTemplate<String, PaymentEvent> kafkaTemplate;

    @Test
    void completesPaymentAndReusesIdempotentResult() throws Exception {
        String request = """
                {"orderNumber":42,"amount":25.00,"idempotencyKey":"order-42","email":"buyer@example.com"}
                """;
        mvc.perform(post("/api/payment").contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PAYMENT_COMPLETED"));
        mvc.perform(post("/api/payment").contentType(MediaType.APPLICATION_JSON).content(request))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PAYMENT_COMPLETED"));
        verify(kafkaTemplate, times(1)).send(eq("paymentTopic"), eq("order-42"), any());
    }

    @Test
    void returnsFailureForDeclinedPayment() throws Exception {
        mvc.perform(post("/api/payment").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"orderNumber":43,"amount":150.00,"idempotencyKey":"order-43","email":"buyer@example.com"}
                                """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("PAYMENT_FAILED"));
    }
}
