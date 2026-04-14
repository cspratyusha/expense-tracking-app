package com.expensetracker.app.model;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "frequency_limits")
public class FrequencyLimit {
    @PrimaryKey(autoGenerate = true)
    public long id;
    public String serviceName;
    public int maxWeeklyCount;
}
