package com.expensetracker.app.service;

import android.content.Context;
import android.util.Log;

import com.expensetracker.app.auth.AuthModels;
import com.expensetracker.app.model.Expense;
import com.expensetracker.app.network.BackendClient;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public final class BackendSyncService {
    private static final String TAG = "BackendSyncService";

    private BackendSyncService() {
    }

    public static void syncExpense(Context context, Expense expense) {
        String token = AuthManager.getToken(context);
        if (token == null || token.isBlank()) {
            return;
        }

        BackendClient.getApi()
                .syncExpense("Bearer " + token, expense)
                .enqueue(new Callback<AuthModels.GenericResponse>() {
                    @Override
                    public void onResponse(Call<AuthModels.GenericResponse> call, Response<AuthModels.GenericResponse> response) {
                        if (!response.isSuccessful()) {
                            Log.w(TAG, "Expense sync failed: " + response.code());
                        }
                    }

                    @Override
                    public void onFailure(Call<AuthModels.GenericResponse> call, Throwable throwable) {
                        Log.e(TAG, "Expense sync error", throwable);
                    }
                });
    }
}
