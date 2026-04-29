package com.expensetracker.app.data;

import com.expensetracker.app.model.BudgetConfig;
import com.expensetracker.app.model.CategoryLimit;
import com.expensetracker.app.model.Expense;
import com.expensetracker.app.model.FrequencyLimit;
import com.expensetracker.app.model.SavingsGoal;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class ExpenseRepository {
    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM");
    private static final double DEFAULT_MONTHLY_BUDGET = 25000.0;
    private static final double DEFAULT_SAVINGS_GOAL = 5000.0;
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

    public void ensureDefaultSettings() {
        BudgetConfig budget = expenseDao.getBudget();
        if (budget == null) {
            saveBudget(DEFAULT_MONTHLY_BUDGET);
        }

        SavingsGoal goal = expenseDao.getSavingsGoal();
        if (goal == null) {
            saveSavingsGoal(DEFAULT_SAVINGS_GOAL);
        }

        if (expenseDao.getAllCategoryLimits().isEmpty()) {
            saveCategoryLimit("Food", 8000.0);
            saveCategoryLimit("Transport", 3500.0);
            saveCategoryLimit("Shopping", 5000.0);
        }

        if (expenseDao.getAllFrequencyLimits().isEmpty()) {
            saveFrequencyLimit("Food", "Swiggy", 4);
            saveFrequencyLimit("Food", "Zomato", 4);
        }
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

    public void saveFrequencyLimit(String category, String platform, int maxWeeklyCount) {
        FrequencyLimit frequencyLimit = new FrequencyLimit();
        frequencyLimit.category = category;
        frequencyLimit.platform = platform;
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

    public String getFrequencyAlert(String category, String platform) {
        if (category == null || category.isBlank() || platform == null || platform.isBlank()) {
            return "";
        }
        FrequencyLimit frequencyLimit = expenseDao.getFrequencyLimit(category, platform);
        if (frequencyLimit == null) {
            return "";
        }
        LocalDate now = LocalDate.now();
        LocalDate weekStart = now.with(DayOfWeek.MONDAY);
        LocalDate weekEnd = now.with(DayOfWeek.SUNDAY);
        int weeklyCount = expenseDao.countServiceInWeek(category, platform, weekStart.toString(), weekEnd.toString());
        if (weeklyCount > frequencyLimit.maxWeeklyCount) {
            return "Alert: Weekly limit exceeded for " + platform + " in " + category + ".";
        }
        if (weeklyCount == frequencyLimit.maxWeeklyCount) {
            return "Warning: Weekly limit reached for " + platform + " in " + category + ".";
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

    public double getConfiguredBudget() {
        BudgetConfig config = expenseDao.getBudget();
        return config == null ? 0 : config.monthlyBudget;
    }

    public double getConfiguredSavingsGoal() {
        SavingsGoal goal = expenseDao.getSavingsGoal();
        return goal == null ? 0 : goal.monthlyTarget;
    }

    public List<String> getCategoryLimitsSummary() {
        List<String> lines = new ArrayList<>();
        for (CategoryLimit item : expenseDao.getAllCategoryLimits()) {
            lines.add(item.category + " : " + String.format(Locale.US, "%.2f", item.monthlyLimit));
        }
        return lines;
    }

    public List<String> getFrequencyLimitsSummary() {
        List<String> lines = new ArrayList<>();
        for (FrequencyLimit item : expenseDao.getAllFrequencyLimits()) {
            lines.add(item.category + " / " + item.platform + " : " + item.maxWeeklyCount + " per week");
        }
        return lines;
    }

    public List<MonthlyPoint> getLastSixMonthTotals() {
        List<MonthlyPoint> points = new ArrayList<>();
        LocalDate current = LocalDate.now().withDayOfMonth(1);
        for (int i = 5; i >= 0; i--) {
            LocalDate month = current.minusMonths(i);
            String monthPrefix = month.format(MONTH_FORMAT);
            double total = expenseDao.getMonthlyTotal(monthPrefix);
            points.add(new MonthlyPoint(month.getMonth().name().substring(0, 3), total));
        }
        return points;
    }

    public List<DailyPoint> getCurrentMonthDailyTotals() {
        List<DailyPoint> points = new ArrayList<>();
        List<String> rows = expenseDao.getDailyTotals(LocalDate.now().format(MONTH_FORMAT));
        for (String row : rows) {
            String[] parts = row.split(":");
            if (parts.length == 2) {
                try {
                    points.add(new DailyPoint(Integer.parseInt(parts[0]), Double.parseDouble(parts[1])));
                } catch (Exception ignored) {
                    // Ignore malformed rows.
                }
            }
        }
        return points;
    }

    public BudgetState getBudgetState() {
        BudgetConfig budgetConfig = expenseDao.getBudget();
        if (budgetConfig == null || budgetConfig.monthlyBudget <= 0) {
            return new BudgetState("Budget not configured.", 0, 0, false, false);
        }
        double spent = getCurrentMonthTotal();
        double ratio = spent / budgetConfig.monthlyBudget;
        boolean near = ratio >= 0.9 && ratio < 1.0;
        boolean exceeded = ratio >= 1.0;
        String message;
        if (exceeded) {
            message = String.format(Locale.US, "Budget exceeded: %.2f/%.2f", spent, budgetConfig.monthlyBudget);
        } else if (near) {
            message = String.format(Locale.US, "Budget nearly reached: %.2f/%.2f", spent, budgetConfig.monthlyBudget);
        } else {
            message = String.format(Locale.US, "Budget healthy: %.2f/%.2f", spent, budgetConfig.monthlyBudget);
        }
        return new BudgetState(message, spent, budgetConfig.monthlyBudget, near, exceeded);
    }

    public CategoryLimitState getCategoryLimitState(String category) {
        CategoryLimit limit = expenseDao.getCategoryLimit(category);
        if (limit == null || limit.monthlyLimit <= 0) {
            return new CategoryLimitState(category, 0, 0, false, false);
        }
        double spent = expenseDao.getMonthlyCategoryTotal(LocalDate.now().format(MONTH_FORMAT), category);
        double ratio = spent / limit.monthlyLimit;
        boolean near = ratio >= 0.9 && ratio < 1.0;
        boolean exceeded = ratio >= 1.0;
        return new CategoryLimitState(category, spent, limit.monthlyLimit, near, exceeded);
    }

    public static class MonthlyPoint {
        public final String label;
        public final double value;

        public MonthlyPoint(String label, double value) {
            this.label = label;
            this.value = value;
        }
    }

    public static class BudgetState {
        public final String message;
        public final double spent;
        public final double budget;
        public final boolean nearLimit;
        public final boolean exceeded;

        public BudgetState(String message, double spent, double budget, boolean nearLimit, boolean exceeded) {
            this.message = message;
            this.spent = spent;
            this.budget = budget;
            this.nearLimit = nearLimit;
            this.exceeded = exceeded;
        }
    }

    public static class DailyPoint {
        public final int day;
        public final double value;

        public DailyPoint(int day, double value) {
            this.day = day;
            this.value = value;
        }
    }

    public static class CategoryLimitState {
        public final String category;
        public final double spent;
        public final double limit;
        public final boolean nearLimit;
        public final boolean exceeded;

        public CategoryLimitState(String category, double spent, double limit, boolean nearLimit, boolean exceeded) {
            this.category = category;
            this.spent = spent;
            this.limit = limit;
            this.nearLimit = nearLimit;
            this.exceeded = exceeded;
        }
    }
}
