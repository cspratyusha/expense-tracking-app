package com.expensetracker.app.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "budget_config")
public class BudgetConfig {
    @PrimaryKey
    public int id = 1;
    public double monthlyBudget;
}
