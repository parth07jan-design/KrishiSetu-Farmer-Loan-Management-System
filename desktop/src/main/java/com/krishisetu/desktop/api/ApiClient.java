package com.krishisetu.desktop.api;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.krishisetu.desktop.config.DesktopConfig;
import com.krishisetu.desktop.model.ApiModels.*;
import com.krishisetu.desktop.state.SessionManager;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class ApiClient {

    private static final String BASE = DesktopConfig.getApiBaseUrl();
    private static final Duration TIMEOUT = Duration.ofSeconds(DesktopConfig.getTimeoutSeconds());
    private static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
    private static final ObjectMapper MAPPER = new ObjectMapper()
            .registerModule(new JavaTimeModule())
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    private ApiClient() {}

    // ---------------- AUTH ----------------
    public static AuthResponse login(String email, String password) {
        return post("/api/auth/login", Map.of("email", email, "password", password),
                new TypeReference<ApiEnvelope<AuthResponse>>() {});
    }

    public static AuthResponse registerFarmer(Map<String, Object> payload) {
        return post("/api/auth/register", payload,
                new TypeReference<ApiEnvelope<AuthResponse>>() {});
    }

    public static UserSummary updateLanguage(String lang) {
        return patch("/api/auth/language", Map.of("languagePref", lang),
                new TypeReference<ApiEnvelope<UserSummary>>() {});
    }

    // ---------------- HEALTH ----------------
    public static Map<String, Object> checkHealth() {
        return get("/api/health", new TypeReference<ApiEnvelope<Map<String, Object>>>() {});
    }

    // ---------------- EMI ----------------
    public static EmiCalculationResponse calculateEmi(String principal, String rate, int tenureMonths) {
        Map<String, Object> body = Map.of(
                "principal", principal,
                "annualInterestRate", rate,
                "tenureMonths", tenureMonths
        );
        return post("/api/emi/calculate", body, new TypeReference<ApiEnvelope<EmiCalculationResponse>>() {});
    }

    // ---------------- FARMER ----------------
    public static FarmerDashboardStats getFarmerDashboard() {
        return get("/api/farmer/dashboard", new TypeReference<ApiEnvelope<FarmerDashboardStats>>() {});
    }

    public static FarmerProfile getFarmerProfile() {
        return get("/api/farmer/profile", new TypeReference<ApiEnvelope<FarmerProfile>>() {});
    }

    public static FarmerProfile updateFarmerProfile(Map<String, Object> body) {
        return put("/api/farmer/profile", body, new TypeReference<ApiEnvelope<FarmerProfile>>() {});
    }

    // ---------------- LOANS ----------------
    public static List<LoanTypeInfo> getLoanTypes() {
        return get("/api/loans/types", new TypeReference<ApiEnvelope<List<LoanTypeInfo>>>() {});
    }

    public static LoanApplication applyForLoan(Map<String, Object> body) {
        return post("/api/loans/applications", body, new TypeReference<ApiEnvelope<LoanApplication>>() {});
    }

    public static List<LoanApplication> getMyApplications() {
        return get("/api/loans/applications/my", new TypeReference<ApiEnvelope<List<LoanApplication>>>() {});
    }

    public static LoanApplication getApplication(Long id) {
        return get("/api/loans/applications/" + id, new TypeReference<ApiEnvelope<LoanApplication>>() {});
    }

    public static LoanDocument uploadDocument(Long applicationId, String docType, File file) {
        try {
            String boundary = "----KrishiSetuBoundary" + UUID.randomUUID();
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            String mime = Files.probeContentType(file.toPath());
            if (mime == null) {
                String lower = file.getName().toLowerCase();
                if (lower.endsWith(".pdf")) mime = "application/pdf";
                else if (lower.endsWith(".png")) mime = "image/png";
                else mime = "image/jpeg";
            }

            // docType field
            out.write(("--" + boundary + "\r\n").getBytes(StandardCharsets.UTF_8));
            out.write("Content-Disposition: form-data; name=\"docType\"\r\n\r\n".getBytes(StandardCharsets.UTF_8));
            out.write((docType + "\r\n").getBytes(StandardCharsets.UTF_8));

            // file part
            out.write(("--" + boundary + "\r\n").getBytes(StandardCharsets.UTF_8));
            out.write(("Content-Disposition: form-data; name=\"file\"; filename=\"" + file.getName() + "\"\r\n").getBytes(StandardCharsets.UTF_8));
            out.write(("Content-Type: " + mime + "\r\n\r\n").getBytes(StandardCharsets.UTF_8));
            out.write(Files.readAllBytes(file.toPath()));
            out.write(("\r\n--" + boundary + "--\r\n").getBytes(StandardCharsets.UTF_8));

            HttpRequest.Builder b = HttpRequest.newBuilder()
                    .uri(URI.create(BASE + "/api/loans/applications/" + applicationId + "/documents"))
                    .timeout(Duration.ofSeconds(30))
                    .header("Content-Type", "multipart/form-data; boundary=" + boundary)
                    .POST(HttpRequest.BodyPublishers.ofByteArray(out.toByteArray()));
            attachAuth(b);

            HttpResponse<String> res = HTTP.send(b.build(), HttpResponse.BodyHandlers.ofString());
            return unwrap(res, new TypeReference<ApiEnvelope<LoanDocument>>() {});
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception e) {
            throw new ApiException(0, "UPLOAD_ERROR", "Document upload failed: " + e.getMessage());
        }
    }

    public static byte[] downloadDocumentBytes(Long documentId) {
        try {
            HttpRequest.Builder b = HttpRequest.newBuilder()
                    .uri(URI.create(BASE + "/api/loans/documents/" + documentId + "/download"))
                    .timeout(Duration.ofSeconds(30))
                    .GET();
            attachAuth(b);
            HttpResponse<byte[]> res = HTTP.send(b.build(), HttpResponse.BodyHandlers.ofByteArray());
            if (res.statusCode() >= 400) {
                throw new ApiException(res.statusCode(), "DOWNLOAD_FAILED", "Could not download document (HTTP " + res.statusCode() + ").");
            }
            return res.body();
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception e) {
            throw new ApiException(0, "NETWORK_ERROR", "Network error: " + e.getMessage());
        }
    }

    public static List<LoanAccount> getMyLoans() {
        return get("/api/loans/my", new TypeReference<ApiEnvelope<List<LoanAccount>>>() {});
    }

    public static List<EmiScheduleItem> getEmiSchedule(Long loanAccountId) {
        return get("/api/loans/" + loanAccountId + "/emi-schedule",
                new TypeReference<ApiEnvelope<List<EmiScheduleItem>>>() {});
    }

    // ---------------- PAYMENTS ----------------
    public static RazorpayConfig getPaymentConfig() {
        return get("/api/payments/config", new TypeReference<ApiEnvelope<RazorpayConfig>>() {});
    }

    public static RazorpayOrder createRazorpayOrder(Long emiScheduleId) {
        return post("/api/payments/razorpay/order", Map.of("emiScheduleId", emiScheduleId),
                new TypeReference<ApiEnvelope<RazorpayOrder>>() {});
    }

    public static Payment verifyRazorpayPayment(String orderId, String paymentId, String signature) {
        return post("/api/payments/razorpay/verify",
                Map.of("razorpayOrderId", orderId, "razorpayPaymentId", paymentId, "razorpaySignature", signature),
                new TypeReference<ApiEnvelope<Payment>>() {});
    }

    public static Payment getOrderStatus(String orderId) {
        return get("/api/payments/order/" + enc(orderId) + "/status",
                new TypeReference<ApiEnvelope<Payment>>() {});
    }

    public static List<Payment> getMyPayments() {
        return get("/api/payments/my", new TypeReference<ApiEnvelope<List<Payment>>>() {});
    }

    public static Payment getReceipt(Long paymentId) {
        return get("/api/payments/" + paymentId + "/receipt", new TypeReference<ApiEnvelope<Payment>>() {});
    }

    // ---------------- NOTIFICATIONS ----------------
    public static List<NotificationItem> getNotifications() {
        return get("/api/notifications", new TypeReference<ApiEnvelope<List<NotificationItem>>>() {});
    }

    public static UnreadCount getUnreadCount() {
        return get("/api/notifications/unread-count", new TypeReference<ApiEnvelope<UnreadCount>>() {});
    }

    public static void markNotificationRead(Long id) {
        patch("/api/notifications/" + id + "/read", Map.of(), new TypeReference<ApiEnvelope<Object>>() {});
    }

    public static void markAllNotificationsRead() {
        patch("/api/notifications/read-all", Map.of(), new TypeReference<ApiEnvelope<Object>>() {});
    }

    // ---------------- ADMIN ----------------
    public static AdminDashboardStats getAdminDashboard() {
        return get("/api/admin/dashboard", new TypeReference<ApiEnvelope<AdminDashboardStats>>() {});
    }

    public static List<FarmerListItem> listFarmers(String search) {
        String q = (search != null && !search.isBlank()) ? "?search=" + enc(search.trim()) : "";
        return get("/api/admin/farmers" + q, new TypeReference<ApiEnvelope<List<FarmerListItem>>>() {});
    }

    public static FarmerProfile getAdminFarmerProfile(Long userId) {
        return get("/api/admin/farmers/" + userId + "/profile", new TypeReference<ApiEnvelope<FarmerProfile>>() {});
    }

    public static List<LoanApplication> listAdminApplications(String status) {
        String q = (status != null && !status.isBlank() && !"ALL".equalsIgnoreCase(status)) ? "?status=" + enc(status) : "";
        return get("/api/admin/applications" + q, new TypeReference<ApiEnvelope<List<LoanApplication>>>() {});
    }

    public static LoanAccount approveApplication(Long applicationId, Map<String, Object> body) {
        return post("/api/admin/applications/" + applicationId + "/approve", body,
                new TypeReference<ApiEnvelope<LoanAccount>>() {});
    }

    public static LoanApplication rejectApplication(Long applicationId, Map<String, Object> body) {
        return post("/api/admin/applications/" + applicationId + "/reject", body,
                new TypeReference<ApiEnvelope<LoanApplication>>() {});
    }

    public static List<LoanAccount> listAllLoans() {
        return get("/api/admin/loans", new TypeReference<ApiEnvelope<List<LoanAccount>>>() {});
    }

    public static LoanAccount updateLoanStatus(Long loanId, String status, String remarks) {
        return patch("/api/admin/loans/" + loanId + "/status",
                Map.of("status", status, "remarks", remarks != null ? remarks : ""),
                new TypeReference<ApiEnvelope<LoanAccount>>() {});
    }

    public static List<Payment> listAllPayments() {
        return get("/api/admin/payments", new TypeReference<ApiEnvelope<List<Payment>>>() {});
    }

    public static Payment recordManualPayment(Map<String, Object> body) {
        return post("/api/admin/payments/manual", body, new TypeReference<ApiEnvelope<Payment>>() {});
    }

    public static List<EmiScheduleItem> listOverdueEmis() {
        return get("/api/admin/emis/overdue", new TypeReference<ApiEnvelope<List<EmiScheduleItem>>>() {});
    }

    public static void sendManualReminder(Long emiId) {
        post("/api/admin/emis/" + emiId + "/remind", Map.of(), new TypeReference<ApiEnvelope<Object>>() {});
    }

    public static ReminderRunResult runRemindersNow() {
        return post("/api/admin/reminders/run", Map.of(), new TypeReference<ApiEnvelope<ReminderRunResult>>() {});
    }

    public static PortfolioReport getPortfolioReport() {
        return get("/api/admin/reports/portfolio", new TypeReference<ApiEnvelope<PortfolioReport>>() {});
    }

    public static Map<String, String> getSettings() {
        return get("/api/admin/settings", new TypeReference<ApiEnvelope<Map<String, String>>>() {});
    }

    public static Map<String, String> updateSettings(Map<String, String> settings) {
        return put("/api/admin/settings", Map.of("settings", settings),
                new TypeReference<ApiEnvelope<Map<String, String>>>() {});
    }

    public static List<AuditLogItem> getAuditLogs() {
        return get("/api/admin/audit-logs", new TypeReference<ApiEnvelope<List<AuditLogItem>>>() {});
    }

    // ---------------- HTTP HELPERS ----------------
    private static <T> T get(String path, TypeReference<ApiEnvelope<T>> ref) {
        return send("GET", path, null, ref);
    }

    private static <T> T post(String path, Object body, TypeReference<ApiEnvelope<T>> ref) {
        return send("POST", path, body, ref);
    }

    private static <T> T put(String path, Object body, TypeReference<ApiEnvelope<T>> ref) {
        return send("PUT", path, body, ref);
    }

    private static <T> T patch(String path, Object body, TypeReference<ApiEnvelope<T>> ref) {
        return send("PATCH", path, body, ref);
    }

    private static <T> T send(String method, String path, Object body, TypeReference<ApiEnvelope<T>> ref) {
        try {
            HttpRequest.Builder b = HttpRequest.newBuilder()
                    .uri(URI.create(BASE + path))
                    .timeout(TIMEOUT)
                    .header("Accept", "application/json");
            attachAuth(b);

            if (body != null) {
                String json = MAPPER.writeValueAsString(body);
                b.header("Content-Type", "application/json");
                b.method(method, HttpRequest.BodyPublishers.ofString(json, StandardCharsets.UTF_8));
            } else {
                b.method(method, HttpRequest.BodyPublishers.noBody());
            }

            HttpResponse<String> res = HTTP.send(b.build(), HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            return unwrap(res, ref);
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception e) {
            throw new ApiException(0, "CONNECTION_ERROR",
                    "Cannot connect to backend server at " + BASE + ". Please ensure Spring Boot backend is running.");
        }
    }

    private static <T> T unwrap(HttpResponse<String> res, TypeReference<ApiEnvelope<T>> ref) {
        String body = res.body();
        try {
            ApiEnvelope<T> env = MAPPER.readValue(body, ref);
            if (res.statusCode() >= 400 || !env.success()) {
                throw new ApiException(res.statusCode(),
                        env.code() != null ? env.code() : "ERROR",
                        env.message() != null ? env.message() : "Request failed (HTTP " + res.statusCode() + ")");
            }
            return env.data();
        } catch (ApiException ex) {
            throw ex;
        } catch (Exception e) {
            throw new ApiException(res.statusCode(), "HTTP_" + res.statusCode(),
                    "Unexpected server response (HTTP " + res.statusCode() + ").");
        }
    }

    private static void attachAuth(HttpRequest.Builder b) {
        String token = SessionManager.getToken();
        if (token != null && !token.isBlank()) {
            b.header("Authorization", "Bearer " + token);
        }
    }

    private static String enc(String val) {
        return URLEncoder.encode(val, StandardCharsets.UTF_8);
    }
}
