package com.expensetracker.app.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "expenses")
public class Expense {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public double amount;
    public String category;
    public String dateIso;
    public String notes;
    public String serviceName;
    public String receiptUri;
}
