package com.expensetracker.app.auth;

public final class AuthModels {
    private AuthModels() {
    }

    public static class SendOtpRequest {
        public String phoneNumber;
    }

    public static class VerifyOtpRequest {
        public String phoneNumber;
        public String otp;
    }

    public static class VerifyOtpResponse {
        public boolean success;
        public String token;
        public String message;
    }

    public static class GenericResponse {
        public boolean success;
        public String message;
    }
}
