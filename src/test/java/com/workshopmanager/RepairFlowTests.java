package com.workshopmanager;

import com.workshopmanager.customer.Customer;
import com.workshopmanager.customer.CustomerRepository;
import com.workshopmanager.inventory.Part;
import com.workshopmanager.inventory.PartRepository;
import com.workshopmanager.vehicle.FuelType;
import com.workshopmanager.vehicle.Vehicle;
import com.workshopmanager.vehicle.VehicleRepository;
import java.math.BigDecimal;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import tools.jackson.databind.json.JsonMapper;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@WithMockUser(authorities = "SCOPE_MECHANIC")
class RepairFlowTests {

    @Autowired private CustomerRepository customers;
    @Autowired private VehicleRepository vehicles;
    @Autowired private PartRepository parts;
    @Autowired private MockMvc mvc;
    @Autowired private JsonMapper json;

    private String order;
    private Long partId;

    @BeforeEach
    void openOrder() throws Exception {
        String key = UUID.randomUUID().toString().substring(0, 12);
        var customer = customers.save(new Customer("Test", "Owner", null, null));
        var vehicle = vehicles.save(new Vehicle(customer, key, "Seat", "Leon", 2021, 100, FuelType.PETROL));
        partId = parts.save(new Part("Oil", key, null, new BigDecimal("12.35"), 3, 0)).getId();
        order = mvc.perform(post("/api/work-orders").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"vehicleId":%d,"description":"Oil change","laborCost":20.50}
                                """.formatted(vehicle.getId())))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn().getResponse().getHeader("Location");
    }

    private void assign(int quantity, int expectedStatus) throws Exception {
        mvc.perform(post(order + "/parts").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"partId\":" + partId + ",\"quantity\":" + quantity + "}"))
                .andExpect(status().is(expectedStatus));
    }

    private void transition(String next, int expectedStatus) throws Exception {
        mvc.perform(patch(order + "/status").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"" + next + "\"}"))
                .andExpect(status().is(expectedStatus));
    }

    private void checkStock(int stock, int reserved) {
        var current = parts.findById(partId).orElseThrow();
        assertThat(current.getStockQuantity()).isEqualTo(stock);
        assertThat(current.getReservedQuantity()).isEqualTo(reserved);
    }

    @Test
    void completingOnceConsumesStockAndAddsRevenueOnce() throws Exception {
        var before = revenue();
        assign(2, 200);
        checkStock(3, 2);
        transition("COMPLETED", 409);
        transition("IN_PROGRESS", 200);
        transition("COMPLETED", 200);
        transition("COMPLETED", 409);
        assign(1, 409);
        checkStock(1, 0);
        mvc.perform(get(order)).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCost").value(45.2))
                .andExpect(jsonPath("$.completedAt").exists());
        assertThat(revenue().subtract(before)).isEqualByComparingTo("45.20");
    }

    private BigDecimal revenue() throws Exception {
        var result = mvc.perform(get("/api/dashboard")).andExpect(status().isOk()).andReturn();
        return json.readTree(result.getResponse().getContentAsString()).get("revenue").decimalValue();
    }

    @Test
    void cancellationReleasesStockAndPreservesHistory() throws Exception {
        assign(4, 409);
        checkStock(3, 0);
        assign(2, 200);
        assign(1, 409);
        transition("CANCELLED", 200);
        checkStock(3, 0);
        mvc.perform(get(order)).andExpect(jsonPath("$.parts[0].quantity").value(2));
        mvc.perform(delete(order + "/parts/" + partId)).andExpect(status().isConflict());
    }

    @Test
    void removingALineRecalculatesTheTotalAndReleasesStock() throws Exception {
        assign(1, 200);
        mvc.perform(delete(order + "/parts/" + partId)).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCost").value(20.5))
                .andExpect(jsonPath("$.parts").isEmpty());
        checkStock(3, 0);
    }

    @Test
    void totalOverflowRollsBackReservationAndLine() throws Exception {
        mvc.perform(put(order).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"description\":\"Limit\",\"laborCost\":9999999999.99}"))
                .andExpect(status().isOk());
        assign(1, 409);
        checkStock(3, 0);
        mvc.perform(get(order)).andExpect(jsonPath("$.parts").isEmpty());
    }

    @Test
    @WithMockUser(authorities = "SCOPE_ADMIN")
    void restockAndFilter() throws Exception {
        mvc.perform(patch("/api/parts/{id}/stock", partId).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\":2}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.availableQuantity").value(5));
        String reference = parts.findById(partId).orElseThrow().getReference();
        mvc.perform(get("/api/parts").param("search", reference))
                .andExpect(status().isOk()).andExpect(jsonPath("$.page.totalElements").value(1));
        mvc.perform(get("/api/work-orders?status=PENDING"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].status").value("PENDING"));
    }

    @Test
    void openApiDescribesTheRepairFlow() throws Exception {
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/work-orders/{id}/status'].patch").exists());
    }
}
