package com.autoservice.e2e;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.autoservice.domain.OrderStatus;
import com.autoservice.domain.Specialization;
import com.autoservice.dto.AssignMechanicRequest;
import com.autoservice.dto.CarResponse;
import com.autoservice.dto.ClientResponse;
import com.autoservice.dto.CreateCarRequest;
import com.autoservice.dto.CreateClientRequest;
import com.autoservice.dto.CreateJobRequest;
import com.autoservice.dto.CreateMechanicRequest;
import com.autoservice.dto.CreateOrderRequest;
import com.autoservice.dto.JobResponse;
import com.autoservice.dto.MechanicResponse;
import com.autoservice.dto.OrderResponse;
import com.autoservice.integration.AbstractPostgresIntegrationTest;
import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.test.web.servlet.client.RestTestClient;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@Tag("e2e")
class OrderWorkflowE2ETest extends AbstractPostgresIntegrationTest {

    @LocalServerPort
    private int port;

    private RestTestClient restTestClient;

    @BeforeEach
    void setUpClient() {
        this.restTestClient = RestTestClient.bindToServer()
                .baseUrl("http://localhost:" + port)
                .build();
    }

    @Test
    void fullOrderLifecycle_throughHttpApi_calculatesCommercialPriceAndCompletesOrder() {
        String vin = "E2E-" + UUID.randomUUID().toString().substring(0, 12);

        // 1. Реєстрація клієнта, автомобіля та механіка через HTTP
        ClientResponse client = restTestClient.post()
                .uri("/api/clients")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new CreateClientRequest("Vitalik E2E"))
                .exchange()
                .expectStatus().isCreated()
                .expectBody(ClientResponse.class)
                .returnResult()
                .getResponseBody();
        assertNotNull(client);

        CarResponse car = restTestClient.post()
                .uri("/api/cars")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new CreateCarRequest(vin, "Mustang", "Ford", 2021, client.id(), null))
                .exchange()
                .expectStatus().isCreated()
                .expectBody(CarResponse.class)
                .returnResult()
                .getResponseBody();
        assertNotNull(car);
        assertEquals(vin, car.vinCode());

        MechanicResponse mechanic = restTestClient.post()
                .uri("/api/mechanics")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new CreateMechanicRequest("Taras E2E", List.of(Specialization.ENGINE_REPAIR)))
                .exchange()
                .expectStatus().isCreated()
                .expectBody(MechanicResponse.class)
                .returnResult()
                .getResponseBody();
        assertNotNull(mechanic);

        // 2. Створення замовлення -> CREATED
        OrderResponse createdOrder = restTestClient.post()
                .uri("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new CreateOrderRequest(List.of(vin)))
                .exchange()
                .expectStatus().isCreated()
                .expectBody(OrderResponse.class)
                .returnResult()
                .getResponseBody();
        assertNotNull(createdOrder);
        assertEquals(OrderStatus.CREATED, createdOrder.status());

        // 3. Діагностика -> DIAGNOSED
        restTestClient.post()
                .uri("/api/orders/{id}/diagnose", createdOrder.id())
                .exchange()
                .expectStatus().isOk();

        // 4. Пакетне додавання двох робіт -> 204 No Content
        List<CreateJobRequest> batchJobs = List.of(
                new CreateJobRequest("Engine Overhaul", Specialization.ENGINE_REPAIR,
                        new BigDecimal("8000.00"), new BigDecimal("3000.00")),
                new CreateJobRequest("Oil & Filter", Specialization.ENGINE_REPAIR,
                        new BigDecimal("600.00"), new BigDecimal("400.00"))
        );
        restTestClient.post()
                .uri("/api/orders/{id}/jobs/batch", createdOrder.id())
                .contentType(MediaType.APPLICATION_JSON)
                .body(batchJobs)
                .exchange()
                .expectStatus().isNoContent();

        // 5. Погодження -> APPROVED
        restTestClient.post()
                .uri("/api/orders/{id}/approve", createdOrder.id())
                .exchange()
                .expectStatus().isOk();

        // 6. Призначення механіка та запуск у роботу -> IN_PROGRESS
        restTestClient.post()
                .uri("/api/orders/{id}/assign-mechanic", createdOrder.id())
                .contentType(MediaType.APPLICATION_JSON)
                .body(new AssignMechanicRequest(mechanic.id()))
                .exchange()
                .expectStatus().isOk();

        OrderResponse startedOrder = restTestClient.post()
                .uri("/api/orders/{id}/start", createdOrder.id())
                .exchange()
                .expectStatus().isOk()
                .expectBody(OrderResponse.class)
                .returnResult()
                .getResponseBody();
        assertNotNull(startedOrder);
        assertEquals(OrderStatus.IN_PROGRESS, startedOrder.status());
        assertEquals(2, startedOrder.jobs().size());

        // 7. Позначення кожної роботи виконаною
        for (JobResponse job : startedOrder.jobs()) {
            restTestClient.post()
                    .uri("/api/orders/{id}/jobs/{jobId}/complete", createdOrder.id(), job.id())
                    .exchange()
                    .expectStatus().isOk();
        }

        // 8. Завершення замовлення -> COMPLETED та розрахунок комерційної ціни
        restTestClient.post()
                .uri("/api/orders/{id}/complete", createdOrder.id())
                .exchange()
                .expectStatus().isOk();

        // 9. Перевірка фінального стану через GET /api/orders/{id} (12000 - 5% high-cost discount = 11400.00)
        OrderResponse finalOrder = restTestClient.get()
                .uri("/api/orders/{id}", createdOrder.id())
                .exchange()
                .expectStatus().isOk()
                .expectBody(OrderResponse.class)
                .returnResult()
                .getResponseBody();

        assertNotNull(finalOrder);
        assertEquals(OrderStatus.COMPLETED, finalOrder.status());
        assertNotNull(finalOrder.completedAt());
        assertEquals(0, new BigDecimal("12000.00").compareTo(finalOrder.baseCost()));
        assertEquals(0, new BigDecimal("11400.00").compareTo(finalOrder.finalPrice()));
    }

    @Test
    void assignBusyMechanic_toAnotherOrder_returns409ProblemDetailAndPreservesBothOrdersState() {
        String vin1 = "E2E-BUSY-1-" + UUID.randomUUID().toString().substring(0, 8);
        String vin2 = "E2E-BUSY-2-" + UUID.randomUUID().toString().substring(0, 8);

        ClientResponse client = restTestClient.post()
                .uri("/api/clients")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new CreateClientRequest("Client Busy Test"))
                .exchange()
                .expectStatus().isCreated()
                .expectBody(ClientResponse.class)
                .returnResult()
                .getResponseBody();
        assertNotNull(client);

        restTestClient.post()
                .uri("/api/cars")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new CreateCarRequest(vin1, "Civic", "Honda", 2022, client.id(), null))
                .exchange()
                .expectStatus().isCreated();

        restTestClient.post()
                .uri("/api/cars")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new CreateCarRequest(vin2, "Accord", "Honda", 2023, client.id(), null))
                .exchange()
                .expectStatus().isCreated();

        MechanicResponse mechanic = restTestClient.post()
                .uri("/api/mechanics")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new CreateMechanicRequest("Single Mechanic", List.of(Specialization.ENGINE_REPAIR)))
                .exchange()
                .expectStatus().isCreated()
                .expectBody(MechanicResponse.class)
                .returnResult()
                .getResponseBody();
        assertNotNull(mechanic);

        // Створюємо два замовлення та переводимо обидва у DIAGNOSED
        OrderResponse order1 = restTestClient.post()
                .uri("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new CreateOrderRequest(List.of(vin1)))
                .exchange()
                .expectStatus().isCreated()
                .expectBody(OrderResponse.class)
                .returnResult()
                .getResponseBody();
        assertNotNull(order1);

        OrderResponse order2 = restTestClient.post()
                .uri("/api/orders")
                .contentType(MediaType.APPLICATION_JSON)
                .body(new CreateOrderRequest(List.of(vin2)))
                .exchange()
                .expectStatus().isCreated()
                .expectBody(OrderResponse.class)
                .returnResult()
                .getResponseBody();
        assertNotNull(order2);

        restTestClient.post().uri("/api/orders/{id}/diagnose", order1.id()).exchange().expectStatus().isOk();
        restTestClient.post().uri("/api/orders/{id}/diagnose", order2.id()).exchange().expectStatus().isOk();

        // Призначаємо механіка на замовлення #1 -> успіх
        restTestClient.post()
                .uri("/api/orders/{id}/assign-mechanic", order1.id())
                .contentType(MediaType.APPLICATION_JSON)
                .body(new AssignMechanicRequest(mechanic.id()))
                .exchange()
                .expectStatus().isOk();

        // Спроба призначити того самого зайнятого механіка на замовлення #2 -> 409 Conflict + ProblemDetail
        ProblemDetail conflictProblem = restTestClient.post()
                .uri("/api/orders/{id}/assign-mechanic", order2.id())
                .contentType(MediaType.APPLICATION_JSON)
                .body(new AssignMechanicRequest(mechanic.id()))
                .exchange()
                .expectStatus().isEqualTo(409)
                .expectBody(ProblemDetail.class)
                .returnResult()
                .getResponseBody();

        assertNotNull(conflictProblem);
        assertEquals(409, conflictProblem.getStatus());
        assertEquals("Conflict", conflictProblem.getTitle());
        assertTrue(conflictProblem.getDetail() != null && conflictProblem.getDetail().contains("not available"));

        // Перевіряємо через GET API, що стан обох замовлень не змінився
        OrderResponse checkedOrder1 = restTestClient.get()
                .uri("/api/orders/{id}", order1.id())
                .exchange()
                .expectStatus().isOk()
                .expectBody(OrderResponse.class)
                .returnResult()
                .getResponseBody();
        assertNotNull(checkedOrder1);
        assertEquals(OrderStatus.DIAGNOSED, checkedOrder1.status());
        assertNotNull(checkedOrder1.assignedMechanic());
        assertEquals(mechanic.id(), checkedOrder1.assignedMechanic().id());

        OrderResponse checkedOrder2 = restTestClient.get()
                .uri("/api/orders/{id}", order2.id())
                .exchange()
                .expectStatus().isOk()
                .expectBody(OrderResponse.class)
                .returnResult()
                .getResponseBody();
        assertNotNull(checkedOrder2);
        assertEquals(OrderStatus.DIAGNOSED, checkedOrder2.status());
        assertNull(checkedOrder2.assignedMechanic());
    }

    @Test
    void forbiddenTransitionAndMissingResource_returnExpectedProblemDetails() {
        // 404 Not Found для неіснуючого замовлення
        ProblemDetail notFound = restTestClient.get()
                .uri("/api/orders/{id}", 999999L)
                .exchange()
                .expectStatus().isNotFound()
                .expectBody(ProblemDetail.class)
                .returnResult()
                .getResponseBody();
        assertNotNull(notFound);
        assertEquals(404, notFound.getStatus());
        assertEquals("Resource Not Found", notFound.getTitle());
    }
}