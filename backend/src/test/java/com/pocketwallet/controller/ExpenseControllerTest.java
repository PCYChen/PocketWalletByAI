package com.pocketwallet.service;

import com.pocketwallet.dto.ExpenseRequest;
import com.pocketwallet.dto.ExpenseResponse;
import com.pocketwallet.entity.Expense;
import com.pocketwallet.exception.ResourceNotFoundException;
import com.pocketwallet.repository.ExpenseRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for ExpenseService with a mocked repository.
 * These test the service's own logic (date defaulting, blank-to-null,
 * ordering, not-found handling) without starting Spring or MySQL.
 */
@ExtendWith(MockitoExtension.class)
class ExpenseServiceTest {

    @Mock
    private ExpenseRepository expenseRepository;

    @InjectMocks
    private ExpenseService expenseService;

    private Expense expense(Long id, String title, LocalDate date) {
        Expense expense = new Expense();
        expense.setId(id);
        expense.setTitle(title);
        expense.setAmount(new BigDecimal("120"));
        expense.setCategory("餐飲");
        expense.setExpenseDate(date);
        return expense;
    }

    @Test
    void findAll_shouldReturnExpensesNewestFirst() {
        Expense newer = expense(2L, "晚餐", LocalDate.of(2026, 11, 13));
        Expense older = expense(1L, "午餐", LocalDate.of(2026, 11, 12));
        when(expenseRepository.findAllByOrderByExpenseDateDesc())
                .thenReturn(List.of(newer, older));

        List<ExpenseResponse> result = expenseService.findAll();

        assertThat(result).hasSize(2);
        assertThat(result.get(0).title()).isEqualTo("晚餐");
        assertThat(result.get(1).title()).isEqualTo("午餐");
        verify(expenseRepository).findAllByOrderByExpenseDateDesc();
    }

    @Test
    void create_shouldDefaultExpenseDateToTodayWhenOmitted() {
        ExpenseRequest request = new ExpenseRequest(
                "午餐", new BigDecimal("120"), "餐飲", null, null);
        when(expenseRepository.save(any(Expense.class)))
                .thenAnswer(invocation -> {
                    Expense saved = invocation.getArgument(0);
                    saved.setId(1L);
                    return saved;
                });

        ExpenseResponse result = expenseService.create(request);

        assertThat(result.expenseDate()).isEqualTo(LocalDate.now());
        assertThat(result.title()).isEqualTo("午餐");
    }

    @Test
    void create_shouldTurnBlankCategoryAndNoteIntoNull() {
        ExpenseRequest request = new ExpenseRequest(
                "午餐", new BigDecimal("120"), "   ", LocalDate.of(2026, 11, 12), "");
        when(expenseRepository.save(any(Expense.class)))
                .thenAnswer(invocation -> {
                    Expense saved = invocation.getArgument(0);
                    saved.setId(1L);
                    return saved;
                });

        ExpenseResponse result = expenseService.create(request);

        assertThat(result.category()).isNull();
        assertThat(result.note()).isNull();
    }

    @Test
    void create_shouldTrimTitle() {
        ExpenseRequest request = new ExpenseRequest(
                "  午餐  ", new BigDecimal("120"), null, LocalDate.of(2026, 11, 12), null);
        when(expenseRepository.save(any(Expense.class)))
                .thenAnswer(invocation -> {
                    Expense saved = invocation.getArgument(0);
                    saved.setId(1L);
                    return saved;
                });

        ExpenseResponse result = expenseService.create(request);

        assertThat(result.title()).isEqualTo("午餐");
    }

    @Test
    void delete_shouldDeleteExistingExpense() {
        Expense existing = expense(1L, "午餐", LocalDate.of(2026, 11, 12));
        when(expenseRepository.findById(1L)).thenReturn(Optional.of(existing));

        expenseService.delete(1L);

        verify(expenseRepository).delete(existing);
    }

    @Test
    void delete_shouldThrowWhenExpenseDoesNotExist() {
        when(expenseRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> expenseService.delete(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("999");
        verify(expenseRepository, never()).delete(any(Expense.class));
    }
}
