package com.expensetracker.app.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "category_limits")
public class CategoryLimit {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public String category;
    public double monthlyLimit;
}
