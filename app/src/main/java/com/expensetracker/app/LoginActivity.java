package com.expensetracker.app;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.expensetracker.app.auth.AuthModels;
import com.expensetracker.app.network.BackendClient;
import com.expensetracker.app.service.AuthManager;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class LoginActivity extends AppCompatActivity {
    private EditText phoneInput;
    private EditText otpInput;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (AuthManager.isLoggedIn(this)) {
            goToMain();
            return;
        }
        setContentView(R.layout.activity_login);

        phoneInput = findViewById(R.id.inputPhone);
        otpInput = findViewById(R.id.inputOtp);
        Button sendOtpButton = findViewById(R.id.buttonSendOtp);
        Button verifyOtpButton = findViewById(R.id.buttonVerifyOtp);

        sendOtpButton.setOnClickListener(v -> sendOtp());
        verifyOtpButton.setOnClickListener(v -> verifyOtp());
    }

    private void sendOtp() {
        String phone = phoneInput.getText().toString().trim();
        if (phone.isEmpty()) {
            showToast("Enter phone number with country code.");
            return;
        }

        AuthModels.SendOtpRequest request = new AuthModels.SendOtpRequest();
        request.phoneNumber = phone;

        BackendClient.getApi().sendOtp(request).enqueue(new Callback<AuthModels.GenericResponse>() {
            @Override
            public void onResponse(Call<AuthModels.GenericResponse> call, Response<AuthModels.GenericResponse> response) {
                if (response.isSuccessful()) {
                    showToast("OTP sent. Check your phone.");
                } else {
                    showToast("Failed to send OTP. Verify backend URL/API.");
                }
            }

            @Override
            public void onFailure(Call<AuthModels.GenericResponse> call, Throwable throwable) {
                showToast("Network error while sending OTP.");
            }
        });
    }

    private void verifyOtp() {
        String phone = phoneInput.getText().toString().trim();
        String otp = otpInput.getText().toString().trim();
        if (phone.isEmpty() || otp.isEmpty()) {
            showToast("Enter phone and OTP.");
            return;
        }

        AuthModels.VerifyOtpRequest request = new AuthModels.VerifyOtpRequest();
        request.phoneNumber = phone;
        request.otp = otp;

        BackendClient.getApi().verifyOtp(request).enqueue(new Callback<AuthModels.VerifyOtpResponse>() {
            @Override
            public void onResponse(Call<AuthModels.VerifyOtpResponse> call, Response<AuthModels.VerifyOtpResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().success && response.body().token != null) {
                    AuthManager.saveToken(LoginActivity.this, response.body().token);
                    goToMain();
                } else {
                    showToast("Invalid OTP or backend response.");
                }
            }

            @Override
            public void onFailure(Call<AuthModels.VerifyOtpResponse> call, Throwable throwable) {
                showToast("Network error while verifying OTP.");
            }
        });
    }

    private void goToMain() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void showToast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
