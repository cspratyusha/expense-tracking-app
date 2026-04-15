package com.expensetracker.app.network;

import com.expensetracker.app.auth.AuthModels;
import com.expensetracker.app.model.Expense;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Header;
import retrofit2.http.POST;

public interface BackendApi {
    @POST("api/auth/send-otp")
    Call<AuthModels.GenericResponse> sendOtp(@Body AuthModels.SendOtpRequest request);

    @POST("api/auth/verify-otp")
    Call<AuthModels.VerifyOtpResponse> verifyOtp(@Body AuthModels.VerifyOtpRequest request);

    @POST("api/expenses")
    Call<AuthModels.GenericResponse> syncExpense(
            @Header("Authorization") String bearerToken,
            @Body Expense expense
    );
}
