package com.pocketwallet.controller;

import com.pocketwallet.dto.ExpenseRequest;
import com.pocketwallet.dto.ExpenseResponse;
import com.pocketwallet.service.ExpenseService;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Happy-path MockMvc tests for ExpenseController: list (200),
 * create (201), delete (204). Error paths are covered by
 * ExpenseControllerErrorTest.
 */
@WebMvcTest(ExpenseController.class)
class ExpenseControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ExpenseService expenseService;

    private ExpenseResponse sampleResponse() {
        return new ExpenseResponse(
                1L,
                "午餐",
                new BigDecimal("120"),
                "餐飲",
                LocalDate.of(2026, 11, 12),
                null,
                LocalDateTime.of(2026, 11, 12, 12, 0),
                LocalDateTime.of(2026, 11, 12, 12, 0));
    }

    @Test
    void list_shouldReturnExpenses() throws Exception {
        when(expenseService.findAll()).thenReturn(List.of(sampleResponse()));

        mockMvc.perform(get("/api/expenses"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].title").value("午餐"))
                .andExpect(jsonPath("$[0].amount").value(120));
    }

    @Test
    void create_shouldReturnCreatedExpense() throws Exception {
        ExpenseRequest request = new ExpenseRequest(
                "午餐", new BigDecimal("120"), "餐飲",
                LocalDate.of(2026, 11, 12), null);
        when(expenseService.create(request)).thenReturn(sampleResponse());

        mockMvc.perform(post("/api/expenses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.title").value("午餐"));
    }

    @Test
    void delete_shouldReturnNoContent() throws Exception {
        mockMvc.perform(delete("/api/expenses/1"))
                .andExpect(status().isNoContent());

        verify(expenseService).delete(1L);
    }
}
