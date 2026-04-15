package com.expensetracker.app.data;

import android.content.Context;

import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;

import com.expensetracker.app.model.BudgetConfig;
import com.expensetracker.app.model.CategoryLimit;
import com.expensetracker.app.model.Expense;
import com.expensetracker.app.model.FrequencyLimit;
import com.expensetracker.app.model.SavingsGoal;

@Database(
        entities = {Expense.class, BudgetConfig.class, CategoryLimit.class, FrequencyLimit.class, SavingsGoal.class},
        version = 1,
        exportSchema = false
)
public abstract class AppDatabase extends RoomDatabase {
    private static volatile AppDatabase INSTANCE;

    public abstract ExpenseDao expenseDao();

    public static AppDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                                    context.getApplicationContext(),
                                    AppDatabase.class,
                                    "expense_tracker.db")
                            // Safety fallback to prevent startup crash in case any future
                            // DAO call accidentally reaches main thread.
                            .allowMainThreadQueries()
                            .fallbackToDestructiveMigration()
                            .build();
                }
            }
        }
        return INSTANCE;
    }
}
