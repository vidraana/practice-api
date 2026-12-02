package shop.security;

import com.jayway.jsonpath.JsonPath;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import shop.ShopApplication;
import shop.model.*;
import shop.repository.OrderRepository;
import shop.support.PostgresTestConfiguration;
import shop.support.TestData;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(classes = {
        ShopApplication.class,
        PostgresTestConfiguration.class
})
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class SecurityIntegrationTest {

    private static final String PASSWORD = "TestPassword123!";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private EntityManager em;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private OrderRepository orderRepository;

    private User customer;
    private User admin;

    @BeforeEach
    void setUp() {
        customer = new User(
                "Test",
                "Customer",
                "security_customer",
                passwordEncoder.encode(PASSWORD),
                "security-customer@example.invalid",
                UserRole.CUSTOMER
        );

        admin = new User(
                "Test",
                "Admin",
                "security_admin",
                passwordEncoder.encode(PASSWORD),
                "security-admin@example.invalid",
                UserRole.ADMIN
        );

        em.persist(customer);
        em.persist(admin);
        em.flush();
    }

    @Test
    void shouldLoginAndAccessCurrentUser() throws Exception {
        String token = login("security_customer");

        mockMvc.perform(get("/user")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username")
                        .value("security_customer"))
                .andExpect(jsonPath("$.role").value("CUSTOMER"))
                .andExpect(jsonPath("$.password").doesNotExist())
                .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void shouldRejectIncorrectPassword() throws Exception {
        mockMvc.perform(post("/login")
                        .contentType(
                                MediaType.APPLICATION_FORM_URLENCODED)
                        .param("username", "security_customer")
                        .param("password", "WrongPassword"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectRequestWithoutToken() throws Exception {
        mockMvc.perform(get("/user"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldRejectInvalidToken() throws Exception {
        mockMvc.perform(get("/user")
                        .header("Authorization", "Bearer invalid-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void shouldAllowOnlyAdminToDeleteOrder() throws Exception {
        Product product = TestData.persistProduct(em);
        Location location = TestData.persistLocation(em);

        Order order = new Order(customer, TestData.address());
        order.addOrderDetail(product, location, 1);

        em.persist(order);
        em.flush();

        String customerToken = login("security_customer");
        String adminToken = login("security_admin");

        mockMvc.perform(delete("/api/orders/{id}", order.getId())
                        .header("Authorization",
                                "Bearer " + customerToken))
                .andExpect(status().isForbidden());

        assertTrue(orderRepository.existsById(order.getId()));

        mockMvc.perform(delete("/api/orders/{id}", order.getId())
                        .header("Authorization",
                                "Bearer " + adminToken))
                .andExpect(status().isNoContent());

        em.flush();
        em.clear();

        assertFalse(orderRepository.existsById(order.getId()));
    }

    @Test
    void shouldRejectOrderForAnotherUser() throws Exception {
        Product product = TestData.persistProduct(em);

        String token = login("security_customer");

        long ordersBefore = orderRepository.count();

        mockMvc.perform(post("/api/orders")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "userId": "%s",
                                "createdAt": "2026-01-01T12:00:00",
                                "address": {
                                    "country": "Austria",
                                    "city": "Vienna",
                                    "streetAddress": "Test Street 1"
                                },
                                "items": [
                                    {
                                        "productId": "%s",
                                        "quantity": 1
                                    }
                                ]
                            }
                            """.formatted(
                                admin.getId(),
                                product.getId())))
                .andExpect(status().isForbidden());

        assertEquals(ordersBefore, orderRepository.count());
    }

    private String login(String username) throws Exception {
        String response = mockMvc.perform(post("/login")
                        .contentType(
                                MediaType.APPLICATION_FORM_URLENCODED)
                        .param("username", username)
                        .param("password", PASSWORD))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.idToken").isNotEmpty())
                .andReturn()
                .getResponse()
                .getContentAsString();

        return JsonPath.read(response, "$.idToken");
    }
}