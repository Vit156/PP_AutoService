# Car Service Management System (Лабораторна робота №4)

Система управління автосервісом із REST API, багаторівневим тестуванням (Unit, Integration з Testcontainers PostgreSQL + MockMvc, E2E з RestTestClient) та пагінацією списку замовлень.

## Стек технологій
* **Java 25** (Eclipse Temurin)
* **Spring Boot 4.0.0** (Web MVC, Validation, Data JPA)
* **PostgreSQL 17** та **Flyway** (`V1__init_schema.sql`, `V2__add_version_to_service_orders.sql`)
* **Lombok**
* **JUnit 5**, **Mockito**, **Testcontainers** (`postgres:17-alpine`), **MockMvc**, **RestTestClient**

---

## 1. Запуск бази даних та застосунку

### База даних PostgreSQL 17
Для роботи застосунку потрібна база даних `autoservice_db` на порту `5432` (налаштування підключення знаходяться у `src/main/resources/application.properties`).
Під час запуску Flyway автоматично застосовує міграції з `src/main/resources/db/migration`.

### Запуск REST-сервера
* **Через IntelliJ IDEA:** запустіть головний клас `com.autoservice.AutoServiceApplication` (сервер стартує на `http://localhost:8080`).
* **Через Maven:**
  ```bash
  mvn spring-boot:run