package com.expensetracker.app.data;

import com.expensetracker.app.model.BudgetConfig;
import com.expensetracker.app.model.CategoryLimit;
import com.expensetracker.app.model.Expense;
import com.expensetracker.app.model.FrequencyLimit;
import com.expensetracker.app.model.SavingsGoal;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class ExpenseRepository {
    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM");
    private final ExpenseDao expenseDao;

    public ExpenseRepository(ExpenseDao expenseDao) {
        this.expenseDao = expenseDao;
    }

    public long addExpense(Expense expense) {
        return expenseDao.insertExpense(expense);
    }

    public List<Expense> getRecentExpenses() {
        return expenseDao.getRecentExpenses();
    }

    public double getCurrentMonthTotal() {
        return expenseDao.getMonthlyTotal(LocalDate.now().format(MONTH_FORMAT));
    }

    public List<String> getCurrentMonthBreakdown() {
        return expenseDao.getCategoryBreakdown(LocalDate.now().format(MONTH_FORMAT));
    }

    public void saveBudget(double monthlyBudget) {
        BudgetConfig budgetConfig = new BudgetConfig();
        budgetConfig.monthlyBudget = monthlyBudget;
        expenseDao.upsertBudget(budgetConfig);
    }

    public void saveSavingsGoal(double target) {
        SavingsGoal savingsGoal = new SavingsGoal();
        savingsGoal.monthlyTarget = target;
        expenseDao.upsertSavingsGoal(savingsGoal);
    }

    public void saveCategoryLimit(String category, double limit) {
        CategoryLimit categoryLimit = new CategoryLimit();
        categoryLimit.category = category;
        categoryLimit.monthlyLimit = limit;
        expenseDao.insertCategoryLimit(categoryLimit);
    }

    public void saveFrequencyLimit(String serviceName, int maxWeeklyCount) {
        FrequencyLimit frequencyLimit = new FrequencyLimit();
        frequencyLimit.serviceName = serviceName;
        frequencyLimit.maxWeeklyCount = maxWeeklyCount;
        expenseDao.insertFrequencyLimit(frequencyLimit);
    }

    public String checkAffordability(double amount, String category) {
        String monthPrefix = LocalDate.now().format(MONTH_FORMAT);
        double monthSpent = expenseDao.getMonthlyTotal(monthPrefix);
        BudgetConfig budgetConfig = expenseDao.getBudget();

        CategoryLimit categoryLimit = expenseDao.getCategoryLimit(category);
        double catSpent = expenseDao.getMonthlyCategoryTotal(monthPrefix, category);

        boolean budgetBlocked = budgetConfig != null && monthSpent + amount > budgetConfig.monthlyBudget;
        boolean categoryBlocked = categoryLimit != null && catSpent + amount > categoryLimit.monthlyLimit;

        if (budgetBlocked || categoryBlocked) {
            return "Not recommended: This purchase can exceed your budget/limit.";
        }
        return "Affordable: This purchase fits current budget and category limits.";
    }

    public String getFrequencyAlert(String serviceName) {
        if (serviceName == null || serviceName.isBlank()) {
            return "";
        }
        FrequencyLimit frequencyLimit = expenseDao.getFrequencyLimit(serviceName);
        if (frequencyLimit == null) {
            return "";
        }
        LocalDate now = LocalDate.now();
        LocalDate weekStart = now.with(DayOfWeek.MONDAY);
        LocalDate weekEnd = now.with(DayOfWeek.SUNDAY);
        int weeklyCount = expenseDao.countServiceInWeek(serviceName, weekStart.toString(), weekEnd.toString());
        if (weeklyCount > frequencyLimit.maxWeeklyCount) {
            return "Alert: You exceeded weekly limit for " + serviceName + ".";
        }
        if (weeklyCount == frequencyLimit.maxWeeklyCount) {
            return "Warning: You reached weekly limit for " + serviceName + ".";
        }
        return "";
    }

    public String getSavingsStatus() {
        SavingsGoal goal = expenseDao.getSavingsGoal();
        if (goal == null) {
            return "Savings goal not configured.";
        }
        double spent = getCurrentMonthTotal();
        BudgetConfig budget = expenseDao.getBudget();
        if (budget == null) {
            return "Set monthly budget to track savings progress.";
        }
        double saved = Math.max(0, budget.monthlyBudget - spent);
        double pending = Math.max(0, goal.monthlyTarget - saved);
        return "Saved: " + String.format("%.2f", saved) + " | Target: " + String.format("%.2f", goal.monthlyTarget) + " | Remaining: " + String.format("%.2f", pending);
    }
}
