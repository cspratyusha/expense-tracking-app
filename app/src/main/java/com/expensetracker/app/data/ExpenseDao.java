package com.expensetracker.app.data;

import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import com.expensetracker.app.model.BudgetConfig;
import com.expensetracker.app.model.CategoryLimit;
import com.expensetracker.app.model.Expense;
import com.expensetracker.app.model.FrequencyLimit;
import com.expensetracker.app.model.SavingsGoal;

import java.util.List;

@Dao
public interface ExpenseDao {
    @Insert
    long insertExpense(Expense expense);

    @Query("SELECT * FROM expenses ORDER BY dateIso DESC LIMIT 20")
    List<Expense> getRecentExpenses();

    @Query("SELECT IFNULL(SUM(amount), 0) FROM expenses WHERE dateIso LIKE :monthPrefix || '%'")
    double getMonthlyTotal(String monthPrefix);

    @Query("SELECT IFNULL(SUM(amount), 0) FROM expenses WHERE dateIso LIKE :monthPrefix || '%' AND category = :category")
    double getMonthlyCategoryTotal(String monthPrefix, String category);

    @Query("SELECT category || ':' || IFNULL(SUM(amount), 0) FROM expenses WHERE dateIso LIKE :monthPrefix || '%' GROUP BY category")
    List<String> getCategoryBreakdown(String monthPrefix);

    @Query("SELECT SUBSTR(dateIso, 9, 2) || ':' || IFNULL(SUM(amount), 0) FROM expenses WHERE dateIso LIKE :monthPrefix || '%' GROUP BY SUBSTR(dateIso, 9, 2) ORDER BY SUBSTR(dateIso, 9, 2)")
    List<String> getDailyTotals(String monthPrefix);

    @Query("SELECT COUNT(*) FROM expenses WHERE LOWER(category) = LOWER(:category) AND LOWER(serviceName) = LOWER(:platform) AND dateIso BETWEEN :weekStart AND :weekEnd")
    int countServiceInWeek(String category, String platform, String weekStart, String weekEnd);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsertBudget(BudgetConfig config);

    @Query("SELECT * FROM budget_config WHERE id = 1")
    BudgetConfig getBudget();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void upsertSavingsGoal(SavingsGoal goal);

    @Query("SELECT * FROM savings_goal WHERE id = 1")
    SavingsGoal getSavingsGoal();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertCategoryLimit(CategoryLimit categoryLimit);

    @Query("SELECT * FROM category_limits WHERE LOWER(category) = LOWER(:category) LIMIT 1")
    CategoryLimit getCategoryLimit(String category);

    @Query("SELECT * FROM category_limits")
    List<CategoryLimit> getAllCategoryLimits();

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertFrequencyLimit(FrequencyLimit frequencyLimit);

    @Query("SELECT * FROM frequency_limits WHERE LOWER(category) = LOWER(:category) AND LOWER(platform) = LOWER(:platform) LIMIT 1")
    FrequencyLimit getFrequencyLimit(String category, String platform);

    @Query("SELECT * FROM frequency_limits")
    List<FrequencyLimit> getAllFrequencyLimits();
}
