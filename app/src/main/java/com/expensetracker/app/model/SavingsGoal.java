package com.expensetracker.app.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "savings_goal")
public class SavingsGoal {
    @PrimaryKey
    public int id = 1;
    public double monthlyTarget;
}
