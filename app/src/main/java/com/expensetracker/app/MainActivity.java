package com.expensetracker.app;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.expensetracker.app.data.AppDatabase;
import com.expensetracker.app.data.ExpenseRepository;
import com.expensetracker.app.model.Expense;
import com.expensetracker.app.service.NotificationHelper;
import com.expensetracker.app.service.OcrParser;
import com.expensetracker.app.ui.ExpenseAdapter;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.Legend;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends AppCompatActivity {
    private static final String TAG = "MainActivity";
    private final ExecutorService dbExecutor = Executors.newSingleThreadExecutor();
    private ExpenseRepository repository;
    private ExpenseAdapter adapter;
    private OcrParser ocrParser;
    private Uri selectedReceiptUri;

    private EditText amountInput;
    private AutoCompleteTextView categoryInput;
    private EditText notesInput;
    private EditText serviceInput;
    private EditText budgetInput;
    private EditText categoryLimitInput;
    private EditText categoryLimitNameInput;
    private EditText frequencyCategoryInput;
    private EditText frequencyPlatformInput;
    private EditText frequencyMaxInput;
    private EditText savingsGoalInput;
    private EditText chatInput;
    private TextView monthlySummary;
    private TextView smartResult;
    private TextView accountPane;
    private TextView savedCategoryLimitsText;
    private TextView savedFrequencyLimitsText;
    private PieChart categoryPieChart;
    private BarChart trendBarChart;
    private LineChart dailyLineChart;
    private LinearLayout sectionSmartAdd;
    private LinearLayout sectionDashboard;
    private LinearLayout sectionAnalytics;
    private LinearLayout sectionPlans;
    private final List<String> chatMessages = new ArrayList<>();
    private ArrayAdapter<String> chatAdapter;

    private final ActivityResultLauncher<String> filePickerLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::onFilePicked);
    private final ActivityResultLauncher<Void> cameraBillLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicturePreview(), this::onBillCaptured);
    private final ActivityResultLauncher<String> notificationPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (!granted) {
                    showToast("Notifications are off. Budget alerts will stay in-app.");
                }
            });
    private final ActivityResultLauncher<String[]> corePermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                // No-op. App continues with file picker if denied.
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        try {
            super.onCreate(savedInstanceState);
            setContentView(R.layout.activity_main);

            repository = new ExpenseRepository(AppDatabase.getInstance(this).expenseDao());
            adapter = new ExpenseAdapter();
            ocrParser = new OcrParser();

            bindViews();
            setupCategoryDropdown();
            setupRecycler();
            setupActions();
            setupCharts();
            NotificationHelper.ensureChannel(this);
            requestNotificationPermissionIfNeeded();
            requestCorePermissionsIfNeeded();
            dbExecutor.execute(() -> repository.ensureDefaultSettings());
            showSection("smart");
            refreshDashboard();
        } catch (Exception e) {
            Log.e(TAG, "Startup crash intercepted", e);
            Toast.makeText(this, "Startup failed. Please reopen app.", Toast.LENGTH_LONG).show();
            finish();
        }
    }

    private void bindViews() {
        amountInput = findViewById(R.id.inputAmount);
        categoryInput = findViewById(R.id.inputCategory);
        notesInput = findViewById(R.id.inputNotes);
        serviceInput = findViewById(R.id.inputService);
        budgetInput = findViewById(R.id.inputBudget);
        categoryLimitInput = findViewById(R.id.inputCategoryLimitAmount);
        categoryLimitNameInput = findViewById(R.id.inputCategoryLimitName);
        frequencyCategoryInput = findViewById(R.id.inputFrequencyCategory);
        frequencyPlatformInput = findViewById(R.id.inputFrequencyPlatform);
        frequencyMaxInput = findViewById(R.id.inputFrequencyMax);
        savingsGoalInput = findViewById(R.id.inputSavingsGoal);
        chatInput = findViewById(R.id.inputChatMessage);
        monthlySummary = findViewById(R.id.textMonthlySummary);
        smartResult = findViewById(R.id.textSmartResult);
        accountPane = findViewById(R.id.textAccountPane);
        savedCategoryLimitsText = findViewById(R.id.textSavedCategoryLimits);
        savedFrequencyLimitsText = findViewById(R.id.textSavedFrequencyLimits);
        categoryPieChart = findViewById(R.id.categoryPieChart);
        trendBarChart = findViewById(R.id.trendBarChart);
        dailyLineChart = findViewById(R.id.dailyLineChart);
        sectionSmartAdd = findViewById(R.id.sectionSmartAdd);
        sectionDashboard = findViewById(R.id.sectionDashboard);
        sectionAnalytics = findViewById(R.id.sectionAnalytics);
        sectionPlans = findViewById(R.id.sectionPlans);

        ListView chatList = findViewById(R.id.listChatMessages);
        chatAdapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, chatMessages);
        chatList.setAdapter(chatAdapter);
        chatMessages.add("Assistant: Ask if you can spend, set limits, or plan savings.");
        chatAdapter.notifyDataSetChanged();
    }

    private void setupCategoryDropdown() {
        String[] categories = {"Food", "Transport", "Bills", "Shopping", "Others"};
        categoryInput.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_dropdown_item_1line, categories));
    }

    private void setupRecycler() {
        RecyclerView recyclerView = findViewById(R.id.recyclerExpenses);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);
    }

    private void setupCharts() {
        categoryPieChart.setUsePercentValues(false);
        categoryPieChart.getDescription().setEnabled(false);
        categoryPieChart.setHoleRadius(55f);
        categoryPieChart.setTransparentCircleRadius(58f);
        categoryPieChart.setCenterText("Categories");
        categoryPieChart.getLegend().setOrientation(Legend.LegendOrientation.VERTICAL);
        categoryPieChart.getLegend().setVerticalAlignment(Legend.LegendVerticalAlignment.CENTER);

        trendBarChart.getDescription().setEnabled(false);
        trendBarChart.setFitBars(true);
        trendBarChart.getAxisRight().setEnabled(false);
        trendBarChart.getXAxis().setPosition(XAxis.XAxisPosition.BOTTOM);
        trendBarChart.getXAxis().setGranularity(1f);
        trendBarChart.getXAxis().setDrawGridLines(false);

        dailyLineChart.getDescription().setEnabled(false);
        dailyLineChart.getAxisRight().setEnabled(false);
        dailyLineChart.getXAxis().setPosition(XAxis.XAxisPosition.BOTTOM);
        dailyLineChart.getXAxis().setGranularity(1f);
        dailyLineChart.getXAxis().setDrawGridLines(false);
        dailyLineChart.setPinchZoom(true);
    }

    private void setupActions() {
        Button addExpenseButton = findViewById(R.id.buttonAddExpense);
        Button uploadBillButton = findViewById(R.id.buttonUploadBill);
        Button captureBillButton = findViewById(R.id.buttonCaptureBill);
        Button saveBudgetButton = findViewById(R.id.buttonSaveBudget);
        Button saveCategoryLimitButton = findViewById(R.id.buttonSaveCategoryLimit);
        Button saveFrequencyButton = findViewById(R.id.buttonSaveFrequencyLimit);
        Button saveSavingsButton = findViewById(R.id.buttonSaveSavingsGoal);
        Button sendChatButton = findViewById(R.id.buttonSendChat);
        BottomNavigationView bottomNavigation = findViewById(R.id.bottomNavigation);

        addExpenseButton.setOnClickListener(v -> saveExpense());
        uploadBillButton.setOnClickListener(v -> filePickerLauncher.launch("*/*"));
        captureBillButton.setOnClickListener(v -> openCameraForBill());
        saveBudgetButton.setOnClickListener(v -> saveBudget());
        saveCategoryLimitButton.setOnClickListener(v -> saveCategoryLimit());
        saveFrequencyButton.setOnClickListener(v -> saveFrequencyLimit());
        saveSavingsButton.setOnClickListener(v -> saveSavingsGoal());
        sendChatButton.setOnClickListener(v -> chatWithAssistant());
        bottomNavigation.setOnItemSelectedListener(item -> {
            if (item.getItemId() == R.id.nav_smart) {
                showSection("smart");
            } else if (item.getItemId() == R.id.nav_dashboard) {
                showSection("dashboard");
            } else if (item.getItemId() == R.id.nav_analytics) {
                showSection("analytics");
            } else if (item.getItemId() == R.id.nav_plans) {
                showSection("plans");
            }
            return true;
        });
        bottomNavigation.setSelectedItemId(R.id.nav_smart);
    }

    private void saveExpense() {
        String amountValue = amountInput.getText().toString().trim();
        String categoryValue = categoryInput.getText().toString().trim();
        if (amountValue.isEmpty() || categoryValue.isEmpty()) {
            showToast("Amount and category are required.");
            return;
        }
        Double parsedAmount = parseDoubleSafe(amountValue);
        if (parsedAmount == null) {
            showToast("Enter a valid amount.");
            return;
        }

        Expense expense = new Expense();
        expense.amount = parsedAmount;
        expense.category = categoryValue;
        expense.dateIso = LocalDate.now().toString();
        expense.notes = notesInput.getText().toString().trim();
        expense.serviceName = serviceInput.getText().toString().trim();
        expense.receiptUri = selectedReceiptUri == null ? null : selectedReceiptUri.toString();

        dbExecutor.execute(() -> {
            repository.addExpense(expense);
            String frequencyMessage = repository.getFrequencyAlert(expense.category, expense.serviceName);
            ExpenseRepository.CategoryLimitState categoryState = repository.getCategoryLimitState(expense.category);
            runOnUiThread(() -> {
                if (!frequencyMessage.isEmpty()) {
                    showToast(frequencyMessage);
                }
                maybeSendCategoryLimitNotification(categoryState);
                clearExpenseInputs();
                refreshDashboard();
            });
        });
    }

    private void onFilePicked(Uri uri) {
        if (uri == null) {
            return;
        }
        selectedReceiptUri = uri;
        String mime = getContentResolver().getType(uri);
        if (mime != null && mime.startsWith("image/")) {
            runOcrOnImage(uri);
        } else {
            showToast("Bill attached (non-image). OCR skipped.");
        }
    }

    private void openCameraForBill() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            showToast("Camera permission is required.");
            requestCorePermissionsIfNeeded();
            return;
        }
        cameraBillLauncher.launch(null);
    }

    private void onBillCaptured(Bitmap bitmap) {
        if (bitmap == null) {
            showToast("Camera capture cancelled.");
            return;
        }
        runOcrOnBitmap(bitmap);
    }

    private void runOcrOnImage(Uri imageUri) {
        try {
            InputImage image = InputImage.fromFilePath(this, imageUri);
            TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                    .process(image)
                    .addOnSuccessListener(result -> {
                        OcrParser.ParsedExpense parsed = ocrParser.parseText(result.getText());
                        amountInput.setText(String.valueOf(parsed.amount));
                        categoryInput.setText(parsed.category, false);
                        notesInput.setText(parsed.notes);
                        showToast("OCR completed. Review and save.");
                    })
                    .addOnFailureListener(e -> showToast("OCR failed: " + e.getMessage()));
        } catch (IOException e) {
            showToast("Unable to read image for OCR.");
        }
    }

    private void runOcrOnBitmap(Bitmap bitmap) {
        InputImage image = InputImage.fromBitmap(bitmap, 0);
        TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
                .process(image)
                .addOnSuccessListener(result -> {
                    OcrParser.ParsedExpense parsed = ocrParser.parseText(result.getText());
                    amountInput.setText(String.valueOf(parsed.amount));
                    categoryInput.setText(parsed.category, false);
                    notesInput.setText(parsed.notes);
                    showToast("Camera OCR completed. Review and save.");
                })
                .addOnFailureListener(e -> showToast("Camera OCR failed: " + e.getMessage()));
    }

    private void saveBudget() {
        String value = budgetInput.getText().toString().trim();
        if (value.isEmpty()) {
            return;
        }
        Double parsed = parseDoubleSafe(value);
        if (parsed == null) {
            showToast("Enter a valid budget amount.");
            return;
        }
        dbExecutor.execute(() -> {
            repository.saveBudget(parsed);
            runOnUiThread(this::refreshDashboard);
        });
    }

    private void saveCategoryLimit() {
        String category = categoryLimitNameInput.getText().toString().trim();
        String amount = categoryLimitInput.getText().toString().trim();
        if (category.isEmpty() || amount.isEmpty()) {
            return;
        }
        Double parsed = parseDoubleSafe(amount);
        if (parsed == null) {
            showToast("Enter a valid category limit.");
            return;
        }
        dbExecutor.execute(() -> {
            repository.saveCategoryLimit(category, parsed);
            runOnUiThread(() -> showToast("Category limit saved."));
        });
    }

    private void saveFrequencyLimit() {
        String category = frequencyCategoryInput.getText().toString().trim();
        String platform = frequencyPlatformInput.getText().toString().trim();
        String maxCount = frequencyMaxInput.getText().toString().trim();
        if (category.isEmpty() || platform.isEmpty() || maxCount.isEmpty()) {
            return;
        }
        Integer parsed = parseIntSafe(maxCount);
        if (parsed == null || parsed <= 0) {
            showToast("Enter valid weekly max count.");
            return;
        }
        dbExecutor.execute(() -> {
            repository.saveFrequencyLimit(category, platform, parsed);
            runOnUiThread(() -> {
                showToast("Frequency limit saved.");
                refreshDashboard();
            });
        });
    }

    private void saveSavingsGoal() {
        String target = savingsGoalInput.getText().toString().trim();
        if (target.isEmpty()) {
            return;
        }
        Double parsed = parseDoubleSafe(target);
        if (parsed == null) {
            showToast("Enter a valid savings target.");
            return;
        }
        dbExecutor.execute(() -> {
            repository.saveSavingsGoal(parsed);
            runOnUiThread(this::refreshDashboard);
        });
    }

    private void chatWithAssistant() {
        String message = chatInput.getText().toString().trim();
        if (message.isEmpty()) {
            return;
        }
        chatMessages.add("You: " + message);
        chatAdapter.notifyDataSetChanged();
        chatInput.setText("");

        Matcher amountMatcher = Pattern.compile("(\\d+(?:\\.\\d+)?)").matcher(message);
        Double amount = null;
        if (amountMatcher.find()) {
            amount = parseDoubleSafe(amountMatcher.group(1));
        }

        String category = "Others";
        String[] categories = {"Food", "Transport", "Bills", "Shopping", "Others"};
        String lowerMessage = message.toLowerCase(Locale.US);
        for (String knownCategory : categories) {
            if (lowerMessage.contains(knownCategory.toLowerCase(Locale.US))) {
                category = knownCategory;
                break;
            }
        }

        if (amount == null) {
            String reply = "Assistant: Share an amount and category, for example 'Can I spend 450 on Food?'";
            chatMessages.add(reply);
            chatAdapter.notifyDataSetChanged();
            smartResult.setText(reply);
            return;
        }

        final double finalAmount = amount;
        final String finalCategory = category;
        dbExecutor.execute(() -> {
            String affordability = repository.checkAffordability(finalAmount, finalCategory);
            String reply = "Assistant: " + affordability + " For " + finalCategory + ", amount " + String.format(Locale.US, "%.2f", finalAmount) + ".";
            runOnUiThread(() -> {
                chatMessages.add(reply);
                chatAdapter.notifyDataSetChanged();
                smartResult.setText(reply);
            });
        });
    }

    private void refreshDashboard() {
        dbExecutor.execute(() -> {
            ExpenseRepository.BudgetState budgetState = repository.getBudgetState();
            List<String> categoryBreakdown = repository.getCurrentMonthBreakdown();
            List<ExpenseRepository.MonthlyPoint> trendPoints = repository.getLastSixMonthTotals();
            List<ExpenseRepository.DailyPoint> dailyPoints = repository.getCurrentMonthDailyTotals();
            List<Expense> recentExpenses = repository.getRecentExpenses();
            double configuredBudget = repository.getConfiguredBudget();
            double configuredSavingsGoal = repository.getConfiguredSavingsGoal();
            List<String> frequencyLimits = repository.getFrequencyLimitsSummary();
            List<String> categoryLimits = repository.getCategoryLimitsSummary();

            runOnUiThread(() -> {
                monthlySummary.setText(formatMonthlySummary(budgetState, configuredSavingsGoal));
                accountPane.setText(String.format(
                        Locale.US,
                        "Primary Account\nSpent %.2f | Budget %.2f",
                        budgetState.spent,
                        budgetState.budget
                ));
                savedCategoryLimitsText.setText(categoryLimits.isEmpty()
                        ? "No category limits saved yet."
                        : "Saved category limits:\n- " + String.join("\n- ", categoryLimits));
                savedFrequencyLimitsText.setText(frequencyLimits.isEmpty()
                        ? "No frequency limits saved yet."
                        : "Saved frequency limits:\n- " + String.join("\n- ", frequencyLimits));
                adapter.setExpenses(recentExpenses);
                renderCategoryPie(categoryBreakdown);
                renderTrendBar(trendPoints);
                renderDailyLine(dailyPoints);
                prefillBasicSettings(configuredBudget, configuredSavingsGoal);
                maybeSendBudgetNotification(budgetState);
            });
        });
    }

    private void renderCategoryPie(List<String> breakdownLines) {
        List<PieEntry> entries = new ArrayList<>();
        for (String line : breakdownLines) {
            String[] parts = line.split(":");
            if (parts.length == 2) {
                Double amount = parseDoubleSafe(parts[1]);
                if (amount != null && amount > 0) {
                    entries.add(new PieEntry(amount.floatValue(), parts[0]));
                }
            }
        }
        if (entries.isEmpty()) {
            categoryPieChart.clear();
            categoryPieChart.setNoDataText("No category data this month.");
            categoryPieChart.invalidate();
            return;
        }
        PieDataSet dataSet = new PieDataSet(entries, "Monthly Category Spend");
        dataSet.setColors(
                ContextCompat.getColor(this, R.color.chart_green),
                ContextCompat.getColor(this, R.color.chart_blue),
                ContextCompat.getColor(this, R.color.chart_orange),
                ContextCompat.getColor(this, R.color.chart_pink),
                ContextCompat.getColor(this, R.color.chart_purple)
        );
        dataSet.setValueTextSize(12f);
        PieData data = new PieData(dataSet);
        categoryPieChart.setData(data);
        categoryPieChart.invalidate();
    }

    private void renderTrendBar(List<ExpenseRepository.MonthlyPoint> points) {
        List<BarEntry> entries = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        for (int i = 0; i < points.size(); i++) {
            ExpenseRepository.MonthlyPoint point = points.get(i);
            entries.add(new BarEntry(i, (float) point.value));
            labels.add(point.label);
        }
        BarDataSet dataSet = new BarDataSet(entries, "Last 6 Months");
        dataSet.setColor(ContextCompat.getColor(this, R.color.chart_blue));
        dataSet.setValueTextSize(11f);
        BarData barData = new BarData(dataSet);
        barData.setBarWidth(0.75f);
        trendBarChart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));
        trendBarChart.setData(barData);
        trendBarChart.invalidate();
    }

    private void renderDailyLine(List<ExpenseRepository.DailyPoint> points) {
        List<Entry> entries = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        for (int i = 0; i < points.size(); i++) {
            ExpenseRepository.DailyPoint point = points.get(i);
            entries.add(new Entry(i, (float) point.value));
            labels.add(String.valueOf(point.day));
        }

        if (entries.isEmpty()) {
            dailyLineChart.clear();
            dailyLineChart.setNoDataText("No daily spend data yet this month.");
            dailyLineChart.invalidate();
            return;
        }

        LineDataSet lineDataSet = new LineDataSet(entries, "Daily Spend");
        lineDataSet.setColor(ContextCompat.getColor(this, R.color.chart_pink));
        lineDataSet.setCircleColor(ContextCompat.getColor(this, R.color.chart_blue));
        lineDataSet.setCircleRadius(3.5f);
        lineDataSet.setLineWidth(2.5f);
        lineDataSet.setValueTextSize(10f);
        lineDataSet.setDrawFilled(true);
        lineDataSet.setFillColor(ContextCompat.getColor(this, R.color.purple_200));
        dailyLineChart.getXAxis().setValueFormatter(new IndexAxisValueFormatter(labels));
        dailyLineChart.setData(new LineData(lineDataSet));
        dailyLineChart.invalidate();
    }

    private void maybeSendBudgetNotification(ExpenseRepository.BudgetState budgetState) {
        String state = getSharedPreferences("notifications", MODE_PRIVATE).getString("budget_state", "healthy");
        if (budgetState.exceeded) {
            if (!"exceeded".equals(state)) {
                NotificationHelper.showBudgetAlert(
                        this,
                        "Budget exceeded",
                        String.format(Locale.US, "Spent %.2f out of %.2f", budgetState.spent, budgetState.budget),
                        1001
                );
                getSharedPreferences("notifications", MODE_PRIVATE).edit().putString("budget_state", "exceeded").apply();
            }
        } else if (budgetState.nearLimit) {
            if (!"near".equals(state)) {
                NotificationHelper.showBudgetAlert(
                        this,
                        "Budget near limit",
                        String.format(Locale.US, "You are at %.2f/%.2f", budgetState.spent, budgetState.budget),
                        1002
                );
                getSharedPreferences("notifications", MODE_PRIVATE).edit().putString("budget_state", "near").apply();
            }
        } else {
            getSharedPreferences("notifications", MODE_PRIVATE).edit().putString("budget_state", "healthy").apply();
        }
    }

    private void maybeSendCategoryLimitNotification(ExpenseRepository.CategoryLimitState categoryState) {
        if (categoryState.limit <= 0) {
            return;
        }
        String key = "category_state_" + categoryState.category.toLowerCase(Locale.US);
        String state = getSharedPreferences("notifications", MODE_PRIVATE).getString(key, "healthy");
        if (categoryState.exceeded && !"exceeded".equals(state)) {
            NotificationHelper.showBudgetAlert(
                    this,
                    categoryState.category + " limit exceeded",
                    String.format(Locale.US, "Spent %.2f / %.2f in %s", categoryState.spent, categoryState.limit, categoryState.category),
                    2000 + Math.abs(categoryState.category.hashCode())
            );
            getSharedPreferences("notifications", MODE_PRIVATE).edit().putString(key, "exceeded").apply();
        } else if (categoryState.nearLimit && !"near".equals(state)) {
            NotificationHelper.showBudgetAlert(
                    this,
                    categoryState.category + " limit near",
                    String.format(Locale.US, "Spent %.2f / %.2f in %s", categoryState.spent, categoryState.limit, categoryState.category),
                    3000 + Math.abs(categoryState.category.hashCode())
            );
            getSharedPreferences("notifications", MODE_PRIVATE).edit().putString(key, "near").apply();
        } else if (!categoryState.nearLimit && !categoryState.exceeded) {
            getSharedPreferences("notifications", MODE_PRIVATE).edit().putString(key, "healthy").apply();
        }
    }

    private void showSection(String section) {
        sectionSmartAdd.setVisibility("smart".equals(section) ? View.VISIBLE : View.GONE);
        sectionDashboard.setVisibility("dashboard".equals(section) ? View.VISIBLE : View.GONE);
        sectionAnalytics.setVisibility("analytics".equals(section) ? View.VISIBLE : View.GONE);
        sectionPlans.setVisibility("plans".equals(section) ? View.VISIBLE : View.GONE);
    }

    private void prefillBasicSettings(double budget, double savingsGoal) {
        if (budget > 0 && budgetInput.getText().toString().trim().isEmpty()) {
            budgetInput.setText(String.format(Locale.US, "%.0f", budget));
        }
        if (savingsGoal > 0 && savingsGoalInput.getText().toString().trim().isEmpty()) {
            savingsGoalInput.setText(String.format(Locale.US, "%.0f", savingsGoal));
        }
    }

    private String formatMonthlySummary(ExpenseRepository.BudgetState budgetState, double savingsGoal) {
        double remaining = Math.max(0, budgetState.budget - budgetState.spent);
        return String.format(
                Locale.US,
                "This month\nSpent: %.2f\nBudget: %.2f\nRemaining: %.2f\nSavings target: %.2f\nStatus: %s",
                budgetState.spent,
                budgetState.budget,
                remaining,
                savingsGoal,
                budgetState.message
        );
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS);
        }
    }

    private void requestCorePermissionsIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            corePermissionLauncher.launch(new String[]{
                    Manifest.permission.CAMERA,
                    Manifest.permission.READ_MEDIA_IMAGES
            });
        } else {
            corePermissionLauncher.launch(new String[]{
                    Manifest.permission.CAMERA,
                    Manifest.permission.READ_EXTERNAL_STORAGE
            });
        }
    }

    private Double parseDoubleSafe(String input) {
        try {
            return Double.parseDouble(input.replace(",", ""));
        } catch (Exception ignored) {
            return null;
        }
    }

    private Integer parseIntSafe(String input) {
        try {
            return Integer.parseInt(input.trim());
        } catch (Exception ignored) {
            return null;
        }
    }

    private void clearExpenseInputs() {
        amountInput.setText("");
        notesInput.setText("");
        serviceInput.setText("");
        selectedReceiptUri = null;
    }

    private void showToast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onDestroy() {
        dbExecutor.shutdownNow();
        super.onDestroy();
    }
}
