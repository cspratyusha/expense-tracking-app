package com.expensetracker.app;

import android.net.Uri;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.AutoCompleteTextView;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.expensetracker.app.data.AppDatabase;
import com.expensetracker.app.data.ExpenseRepository;
import com.expensetracker.app.model.Expense;
import com.expensetracker.app.service.OcrParser;
import com.expensetracker.app.ui.ExpenseAdapter;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

import java.io.IOException;
import java.time.LocalDate;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity {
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
    private EditText frequencyServiceInput;
    private EditText frequencyMaxInput;
    private EditText savingsGoalInput;
    private EditText smartAmountInput;
    private EditText smartCategoryInput;
    private TextView monthlySummary;
    private TextView smartResult;

    private final ActivityResultLauncher<String> filePickerLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), this::onFilePicked);

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        repository = new ExpenseRepository(AppDatabase.getInstance(this).expenseDao());
        adapter = new ExpenseAdapter();
        ocrParser = new OcrParser();

        bindViews();
        setupCategoryDropdown();
        setupRecycler();
        setupActions();
        refreshDashboard();
    }

    private void bindViews() {
        amountInput = findViewById(R.id.inputAmount);
        categoryInput = findViewById(R.id.inputCategory);
        notesInput = findViewById(R.id.inputNotes);
        serviceInput = findViewById(R.id.inputService);
        budgetInput = findViewById(R.id.inputBudget);
        categoryLimitInput = findViewById(R.id.inputCategoryLimitAmount);
        categoryLimitNameInput = findViewById(R.id.inputCategoryLimitName);
        frequencyServiceInput = findViewById(R.id.inputFrequencyService);
        frequencyMaxInput = findViewById(R.id.inputFrequencyMax);
        savingsGoalInput = findViewById(R.id.inputSavingsGoal);
        smartAmountInput = findViewById(R.id.inputSmartAmount);
        smartCategoryInput = findViewById(R.id.inputSmartCategory);
        monthlySummary = findViewById(R.id.textMonthlySummary);
        smartResult = findViewById(R.id.textSmartResult);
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

    private void setupActions() {
        Button addExpenseButton = findViewById(R.id.buttonAddExpense);
        Button uploadBillButton = findViewById(R.id.buttonUploadBill);
        Button saveBudgetButton = findViewById(R.id.buttonSaveBudget);
        Button saveCategoryLimitButton = findViewById(R.id.buttonSaveCategoryLimit);
        Button saveFrequencyButton = findViewById(R.id.buttonSaveFrequencyLimit);
        Button saveSavingsButton = findViewById(R.id.buttonSaveSavingsGoal);
        Button smartCheckButton = findViewById(R.id.buttonSmartCheck);

        addExpenseButton.setOnClickListener(v -> saveExpense());
        uploadBillButton.setOnClickListener(v -> filePickerLauncher.launch("*/*"));
        saveBudgetButton.setOnClickListener(v -> saveBudget());
        saveCategoryLimitButton.setOnClickListener(v -> saveCategoryLimit());
        saveFrequencyButton.setOnClickListener(v -> saveFrequencyLimit());
        saveSavingsButton.setOnClickListener(v -> saveSavingsGoal());
        smartCheckButton.setOnClickListener(v -> smartCheck());
    }

    private void saveExpense() {
        String amountValue = amountInput.getText().toString().trim();
        String categoryValue = categoryInput.getText().toString().trim();
        if (amountValue.isEmpty() || categoryValue.isEmpty()) {
            showToast("Amount and category are required.");
            return;
        }

        Expense expense = new Expense();
        expense.amount = Double.parseDouble(amountValue);
        expense.category = categoryValue;
        expense.dateIso = LocalDate.now().toString();
        expense.notes = notesInput.getText().toString().trim();
        expense.serviceName = serviceInput.getText().toString().trim();
        expense.receiptUri = selectedReceiptUri == null ? null : selectedReceiptUri.toString();

        dbExecutor.execute(() -> {
            repository.addExpense(expense);
            String frequencyMessage = repository.getFrequencyAlert(expense.serviceName);
            runOnUiThread(() -> {
                if (!frequencyMessage.isEmpty()) {
                    showToast(frequencyMessage);
                }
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

    private void saveBudget() {
        String value = budgetInput.getText().toString().trim();
        if (value.isEmpty()) {
            return;
        }
        dbExecutor.execute(() -> {
            repository.saveBudget(Double.parseDouble(value));
            runOnUiThread(this::refreshDashboard);
        });
    }

    private void saveCategoryLimit() {
        String category = categoryLimitNameInput.getText().toString().trim();
        String amount = categoryLimitInput.getText().toString().trim();
        if (category.isEmpty() || amount.isEmpty()) {
            return;
        }
        dbExecutor.execute(() -> {
            repository.saveCategoryLimit(category, Double.parseDouble(amount));
            runOnUiThread(() -> showToast("Category limit saved."));
        });
    }

    private void saveFrequencyLimit() {
        String service = frequencyServiceInput.getText().toString().trim();
        String maxCount = frequencyMaxInput.getText().toString().trim();
        if (service.isEmpty() || maxCount.isEmpty()) {
            return;
        }
        dbExecutor.execute(() -> {
            repository.saveFrequencyLimit(service, Integer.parseInt(maxCount));
            runOnUiThread(() -> showToast("Frequency limit saved."));
        });
    }

    private void saveSavingsGoal() {
        String target = savingsGoalInput.getText().toString().trim();
        if (target.isEmpty()) {
            return;
        }
        dbExecutor.execute(() -> {
            repository.saveSavingsGoal(Double.parseDouble(target));
            runOnUiThread(this::refreshDashboard);
        });
    }

    private void smartCheck() {
        String amount = smartAmountInput.getText().toString().trim();
        String category = smartCategoryInput.getText().toString().trim();
        if (amount.isEmpty() || category.isEmpty()) {
            return;
        }
        dbExecutor.execute(() -> {
            String result = repository.checkAffordability(Double.parseDouble(amount), category);
            runOnUiThread(() -> smartResult.setText(result));
        });
    }

    private void refreshDashboard() {
        dbExecutor.execute(() -> {
            StringBuilder builder = new StringBuilder();
            builder.append("Current Month Total: ").append(String.format("%.2f", repository.getCurrentMonthTotal())).append("\n");
            builder.append("Category Breakdown:\n");
            for (String line : repository.getCurrentMonthBreakdown()) {
                builder.append("- ").append(line).append("\n");
            }
            builder.append(repository.getSavingsStatus());

            runOnUiThread(() -> {
                monthlySummary.setText(builder.toString());
                adapter.setExpenses(repository.getRecentExpenses());
            });
        });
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
}
