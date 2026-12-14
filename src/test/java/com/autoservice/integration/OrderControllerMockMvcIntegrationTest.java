package com.autoservice.integration;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import com.autoservice.domain.Car;
import com.autoservice.domain.Client;
import com.autoservice.domain.OrderStatus;
import com.autoservice.domain.ServiceOrder;
import com.autoservice.repository.CarRepository;
import com.autoservice.repository.ClientRepository;
import com.autoservice.repository.RepairOrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@Tag("integration")
class OrderControllerMockMvcIntegrationTest extends AbstractPostgresIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ClientRepository clientRepository;

    @Autowired
    private CarRepository carRepository;

    @Autowired
    private RepairOrderRepository repairOrderRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void cleanDatabase() {
        jdbcTemplate.execute(
                "TRUNCATE TABLE jobs, service_order_cars, service_orders, mechanic_specializations, mechanics, cars, clients RESTART IDENTITY CASCADE"
        );
    }

    @Test
    void postOrdersAndBatchJobs_whenOrderInApprovedState_returnsConflictAndLeavesDbUnchanged() throws Exception {
        Client client = clientRepository.save(new Client("Olena"));
        Car car = carRepository.save(new Car("VIN-MVC-001", "Octavia", "Skoda", 2021, client));
        ServiceOrder order = new ServiceOrder(car);
        order.diagnoseOrder();
        ServiceOrder savedOrder = repairOrderRepository.save(order);

        // 1. Успішне пакетне додавання робіт (204 No Content)
        String batchJson = """
                [
                  {"name": "Oil Change", "specialization": "ENGINE_REPAIR", "workCost": 500, "partsCost": 800},
                  {"name": "Filter Check", "specialization": "ENGINE_REPAIR", "workCost": 200, "partsCost": 100}
                ]
                """;
        mockMvc.perform(post("/api/orders/{id}/jobs/batch", savedOrder.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(batchJson))
                .andExpect(status().isNoContent());

        // 2. Погодження замовлення -> статус APPROVED
        mockMvc.perform(post("/api/orders/{id}/approve", savedOrder.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APPROVED"));

        // 3. Спроба додати ще роботи у статусі APPROVED -> 409 Conflict + ProblemDetail, стан БД не змінюється
        String rejectedBatchJson = """
                [
                  {"name": "Extra Work", "specialization": "ENGINE_REPAIR", "workCost": 300, "partsCost": 0}
                ]
                """;
        mockMvc.perform(post("/api/orders/{id}/jobs/batch", savedOrder.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(rejectedBatchJson))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Conflict"))
                .andExpect(jsonPath("$.status").value(409));

        ServiceOrder persisted = repairOrderRepository.findById(savedOrder.getId()).orElseThrow();
        assertEquals(OrderStatus.APPROVED, persisted.getStatus());
        assertEquals(2, persisted.getJobs().size());
    }

    @Test
    void registerCar_duplicateVin_returns409ProblemDetail() throws Exception {
        Client client = clientRepository.save(new Client("Taras"));
        carRepository.save(new Car("VIN-DUP-777", "Civic", "Honda", 2022, client));

        String duplicateCarJson = """
                {
                  "vinCode": "VIN-DUP-777",
                  "model": "Accord",
                  "brand": "Honda",
                  "year": 2023,
                  "ownerId": %d
                }
                """.formatted(client.getId());

        mockMvc.perform(post("/api/cars")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(duplicateCarJson))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.title").value("Conflict"))
                .andExpect(jsonPath("$.detail").value("Car with VIN code already exists: VIN-DUP-777"));
    }

    @Test
    void createClient_blankName_returns400ValidationProblemDetail() throws Exception {
        mockMvc.perform(post("/api/clients")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"   \"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Validation Error"))
                .andExpect(jsonPath("$.errors.name").exists());
    }

    @Test
    void getOrdersPagination_filteringSortingAndBoundaryPageSizes() throws Exception {
        Client client = clientRepository.save(new Client("Pagination Client"));
        Car car = carRepository.save(new Car("VIN-PAGE-001", "Camry", "Toyota", 2022, client));

        ServiceOrder order1 = repairOrderRepository.save(new ServiceOrder(car));
        ServiceOrder order2 = new ServiceOrder(car);
        order2.diagnoseOrder();
        order2 = repairOrderRepository.save(order2);
        ServiceOrder order3 = new ServiceOrder(car);
        order3.diagnoseOrder();
        order3 = repairOrderRepository.save(order3);

        // Фільтрація за статусом DIAGNOSED + сортування за id DESC + size=1 (мінімальний валідний розмір сторінки)
        mockMvc.perform(get("/api/orders")
                        .param("status", "DIAGNOSED")
                        .param("page", "0")
                        .param("size", "1")
                        .param("sort", "id,desc"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].id").value(order3.getId()))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2))
                .andExpect(jsonPath("$.first").value(true))
                .andExpect(jsonPath("$.last").value(false));

        // Максимально дозволений розмір сторінки (size=50 -> 200 OK)
        mockMvc.perform(get("/api/orders")
                        .param("page", "0")
                        .param("size", "50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.size").value(50))
                .andExpect(jsonPath("$.totalElements").value(3));

        // Перевищення верхньої межі (size=51 -> 400 Bad Request ProblemDetail)
        mockMvc.perform(get("/api/orders")
                        .param("page", "0")
                        .param("size", "51"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Bad Request"));

        // Нижче мінімальної межі (size=0 -> 400 Bad Request ProblemDetail)
        mockMvc.perform(get("/api/orders")
                        .param("page", "0")
                        .param("size", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Bad Request"));
    }
}