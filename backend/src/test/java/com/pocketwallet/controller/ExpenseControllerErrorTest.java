package com.pocketwallet.controller;

import com.pocketwallet.dto.ExpenseRequest;
import com.pocketwallet.exception.ResourceNotFoundException;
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

import static org.mockito.Mockito.doThrow;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Error-path tests for ExpenseController: 404 on unknown id and
 * 400 with field errors on invalid input. The happy paths (200/201/204)
 * are already covered by ExpenseControllerTest.
 */
@WebMvcTest(ExpenseController.class)
class ExpenseControllerErrorTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ExpenseService expenseService;

    @Test
    void delete_unknownId_shouldReturn404() throws Exception {
        doThrow(new ResourceNotFoundException(999L))
                .when(expenseService).delete(999L);

        mockMvc.perform(delete("/api/expenses/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("找不到記帳紀錄：999"));
    }

    @Test
    void create_blankTitle_shouldReturn400WithFieldError() throws Exception {
        ExpenseRequest request = new ExpenseRequest(
                "   ", new BigDecimal("120"), "餐飲", LocalDate.of(2026, 11, 12), null);

        mockMvc.perform(post("/api/expenses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message").value("輸入資料有誤"))
                .andExpect(jsonPath("$.errors.title").exists());
    }

    @Test
    void create_zeroAmount_shouldReturn400WithFieldError() throws Exception {
        ExpenseRequest request = new ExpenseRequest(
                "午餐", new BigDecimal("0"), "餐飲", LocalDate.of(2026, 11, 12), null);

        mockMvc.perform(post("/api/expenses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.amount").exists());
    }

    @Test
    void create_missingAmount_shouldReturn400WithFieldError() throws Exception {
        // amount is null: build the JSON by hand so the null is explicit.
        String body = """
                {"title":"午餐","amount":null,"category":"餐飲",
                 "expenseDate":"2026-11-12","note":null}""";

        mockMvc.perform(post("/api/expenses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.amount").exists());
    }

    @Test
    void create_titleTooLong_shouldReturn400() throws Exception {
        ExpenseRequest request = new ExpenseRequest(
                "午".repeat(101), new BigDecimal("120"), "餐飲",
                LocalDate.of(2026, 11, 12), null);

        mockMvc.perform(post("/api/expenses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists());
    }
}
