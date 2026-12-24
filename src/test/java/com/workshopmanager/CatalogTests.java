package com.workshopmanager;

import com.workshopmanager.vehicle.VehicleRepository;
import com.workshopmanager.workorder.WorkOrder;
import com.workshopmanager.workorder.WorkOrderRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.json.JsonMapper;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
@Transactional
@WithMockUser(authorities = "SCOPE_ADMIN")
class CatalogTests {

    private static final String CUSTOMER = """
            {"firstName":"Alex","lastName":"Rivera","email":"alex@example.org"}
            """;
    private static final String VEHICLE = """
            {"customerId":%d,"licensePlate":" 1234abc ","brand":"Seat","model":"Leon",
             "year":2020,"mileage":500,"fuelType":"PETROL"}
            """;

    @Autowired private MockMvc mvc;
    @Autowired private JsonMapper json;
    @Autowired private VehicleRepository vehicles;
    @Autowired private WorkOrderRepository orders;

    private long create(String resource, String body) throws Exception {
        var result = mvc.perform(post(resource).contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andReturn();
        return json.readTree(result.getResponse().getContentAsString()).get("id").asLong();
    }

    @Test
    void createsUpdatesSearchesAndDeletesInDependencyOrder() throws Exception {
        long owner = create("/api/customers", CUSTOMER);
        long car = create("/api/vehicles", VEHICLE.formatted(owner));
        mvc.perform(get("/api/vehicles/{id}", car)).andExpect(status().isOk())
                .andExpect(jsonPath("$.licensePlate").value("1234ABC"));
        mvc.perform(put("/api/customers/{id}", owner).contentType(MediaType.APPLICATION_JSON)
                        .content(CUSTOMER.replace("Alex", "Sam")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.firstName").value("Sam"));
        mvc.perform(put("/api/vehicles/{id}", car).contentType(MediaType.APPLICATION_JSON)
                        .content(VEHICLE.formatted(owner).replace("500", "700")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.mileage").value(700));
        mvc.perform(get("/api/customers?search=sam&size=1&sort=lastName,asc"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.page.totalElements").value(1));
        mvc.perform(get("/api/vehicles?search=LEON&customerId={id}", owner))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].id").value(car));
        mvc.perform(get("/api/vehicles?search=unknown"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content").isEmpty());
        mvc.perform(delete("/api/customers/{id}", owner)).andExpect(status().isConflict());
        mvc.perform(delete("/api/vehicles/{id}", car)).andExpect(status().isNoContent());
        mvc.perform(delete("/api/customers/{id}", owner)).andExpect(status().isNoContent());
        mvc.perform(get("/api/customers/{id}", owner)).andExpect(status().isNotFound());
    }

    @Test
    void protectsVehicleHistory() throws Exception {
        long owner = create("/api/customers", CUSTOMER);
        long car = create("/api/vehicles", VEHICLE.formatted(owner));
        orders.saveAndFlush(new WorkOrder(vehicles.findById(car).orElseThrow(), "Inspect brakes"));
        mvc.perform(delete("/api/vehicles/{id}", car)).andExpect(status().isConflict());
    }

    @Test
    void rejectsDuplicateLicensePlatesRegardlessOfCase() throws Exception {
        long owner = create("/api/customers", CUSTOMER);
        create("/api/vehicles", VEHICLE.formatted(owner));
        mvc.perform(post("/api/vehicles").contentType(MediaType.APPLICATION_JSON)
                        .content(VEHICLE.formatted(owner).replace(" 1234abc ", "1234ABC")))
                .andExpect(status().isConflict());
    }

    @Test
    void rejectsInvalidInput() throws Exception {
        mvc.perform(post("/api/vehicles").contentType(MediaType.APPLICATION_JSON)
                        .content(VEHICLE.formatted(1).replace("500", "-1")))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.fields[0]").value("mileage"));
        mvc.perform(get("/api/customers?sort=unknown")).andExpect(status().isBadRequest());
        mvc.perform(post("/api/vehicles").contentType(MediaType.APPLICATION_JSON)
                        .content(VEHICLE.formatted(999999)))
                .andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(authorities = "SCOPE_MECHANIC")
    void mechanicCanReadButCannotModifyCatalog() throws Exception {
        mvc.perform(get("/api/customers")).andExpect(status().isOk());
        mvc.perform(get("/api/vehicles")).andExpect(status().isOk());
        mvc.perform(post("/api/customers").contentType(MediaType.APPLICATION_JSON).content(CUSTOMER))
                .andExpect(status().isForbidden());
        mvc.perform(delete("/api/vehicles/1")).andExpect(status().isForbidden());
    }
}
