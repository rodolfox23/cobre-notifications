package com.testprogramacion.notifications.infrastructure.rest;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(StubWebhookConfiguration.class)
class NotificationEventsApiIT {

    @Autowired
    private MockMvc mockMvc;

    @Test
    @DisplayName("GET list returns events for CLIENT001")
    void listByClient() throws Exception {
        mockMvc.perform(get("/notification_events").param("client_id", "CLIENT001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.totalElements").exists());
    }

    @Test
    @DisplayName("GET list filters by delivery_status")
    void listByStatus() throws Exception {
        mockMvc.perform(get("/notification_events")
                        .param("client_id", "CLIENT002")
                        .param("delivery_status", "failed"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].eventId").value("EVT003"));
    }

    @Test
    @DisplayName("GET list rejects invalid delivery_status")
    void listInvalidStatus() throws Exception {
        mockMvc.perform(get("/notification_events")
                        .param("client_id", "CLIENT001")
                        .param("delivery_status", "unknown"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("GET by id returns 200 when event belongs to client")
    void getByIdOk() throws Exception {
        mockMvc.perform(get("/notification_events/EVT001").param("client_id", "CLIENT001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eventId").value("EVT001"))
                .andExpect(jsonPath("$.clientId").value("CLIENT001"))
                .andExpect(jsonPath("$.createdAt").value("2024-03-15T09:30:22Z"))
                .andExpect(jsonPath("$.deliveryDate").value("2024-03-15T09:30:22Z"));
    }

    @Test
    @DisplayName("GET by id returns 404 when event belongs to another client")
    void getByIdWrongOwner() throws Exception {
        mockMvc.perform(get("/notification_events/EVT003").param("client_id", "CLIENT001"))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("GET list requires client_id")
    void listMissingClient() throws Exception {
        mockMvc.perform(get("/notification_events")).andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST replay returns 409 when event is not FAILED")
    void replayNotFailed() throws Exception {
        mockMvc.perform(post("/notification_events/EVT001/replay").param("client_id", "CLIENT001"))
                .andExpect(status().isConflict());
    }

    @Test
    @DisplayName("POST replay succeeds for FAILED event and updates status")
    void replayFailed() throws Exception {
        mockMvc.perform(post("/notification_events/EVT003/replay").param("client_id", "CLIENT002"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eventId").value("EVT003"))
                .andExpect(jsonPath("$.deliveryStatus").value("COMPLETED"));
    }

    @Test
    @DisplayName("GET list rejects invalid pagination")
    void listInvalidPagination() throws Exception {
        mockMvc.perform(get("/notification_events")
                        .param("client_id", "CLIENT001")
                        .param("size", "0"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("GET list returns 400 when from is after to")
    void listFromAfterTo() throws Exception {
        mockMvc.perform(get("/notification_events")
                        .param("client_id", "CLIENT001")
                        .param("from", "2024-03-15T12:00:00Z")
                        .param("to", "2024-03-15T09:00:00Z"))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("GET list filters by createdAt range (from/to)")
    void listByCreatedRange() throws Exception {
        mockMvc.perform(get("/notification_events")
                        .param("client_id", "CLIENT001")
                        .param("from", "2024-03-15T09:00:00Z")
                        .param("to", "2024-03-15T10:00:00Z"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content", hasSize(1)))
                .andExpect(jsonPath("$.content[0].eventId").value("EVT001"));
    }

    @Test
    @DisplayName("POST replay returns 404 when client does not own event")
    void replayWrongOwner() throws Exception {
        mockMvc.perform(post("/notification_events/EVT003/replay").param("client_id", "CLIENT001"))
                .andExpect(status().isNotFound());
    }
}
