/* ============================================================================
   KrishiSetu REST API Client (Fetch + Bearer Token + Multipart + Blob)
   ============================================================================ */

const Api = (() => {
  const TOKEN_KEY = "krishisetu_token";
  const USER_KEY = "krishisetu_user";
  const API_BASE_URL = "https://krishisetu-backend-sjzg.onrender.com";

  function getToken() {
    return localStorage.getItem(TOKEN_KEY) || "";
  }

  function getUser() {
    try {
      const raw = localStorage.getItem(USER_KEY);
      return raw ? JSON.parse(raw) : null;
    } catch {
      return null;
    }
  }

  function setSession(token, user) {
    localStorage.setItem(TOKEN_KEY, token);
    localStorage.setItem(USER_KEY, JSON.stringify(user));
  }

  function updateUser(user) {
    localStorage.setItem(USER_KEY, JSON.stringify(user));
  }

  function clearSession() {
    localStorage.removeItem(TOKEN_KEY);
    localStorage.removeItem(USER_KEY);
  }

  async function request(method, path, body, isMultipart = false) {
    const headers = { Accept: "application/json" };
    const token = getToken();
    if (token) headers.Authorization = `Bearer ${token}`;

    const opts = { method, headers };
    if (body !== undefined && body !== null) {
      if (isMultipart) {
        opts.body = body;
      } else {
        headers["Content-Type"] = "application/json";
        opts.body = JSON.stringify(body);
      }
    }

    let res;
    try {
      res = await fetch(`${API_BASE_URL}${path}`, opts);
    } catch {
      throw new Error("Cannot reach backend server. Ensure Spring Boot is running on this host.");
    }

    let payload = null;
    const text = await res.text();
    try {
      payload = text ? JSON.parse(text) : null;
    } catch {
      payload = null;
    }

    if (!res.ok || (payload && payload.success === false)) {
      const msg = payload?.message || `Request failed (HTTP ${res.status})`;
      const err = new Error(msg);
      err.status = res.status;
      err.code = payload?.code || "ERROR";
      err.fieldErrors = payload?.data || null;
      throw err;
    }

    return payload ? payload.data : null;
  }

  async function downloadFile(docId, filename) {
    const headers = {};
    const token = getToken();
    if (token) headers.Authorization = `Bearer ${token}`;
    const res = await fetch(`/api/loans/documents/${docId}/download`, { headers });
    if (!res.ok) throw new Error(`Download failed (HTTP ${res.status})`);
    const blob = await res.blob();
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = filename || `document-${docId}`;
    document.body.appendChild(a);
    a.click();
    a.remove();
    URL.revokeObjectURL(url);
  }

  return {
    getToken,
    getUser,
    setSession,
    updateUser,
    clearSession,
    downloadFile,

    // Public / Auth
    health: () => request("GET", "/api/health"),
    login: (email, password) => request("POST", "/api/auth/login", { email, password }),
    register: (data) => request("POST", "/api/auth/register", data),
    me: () => request("GET", "/api/auth/me"),
    updateLanguage: (languagePref) => request("PATCH", "/api/auth/language", { languagePref }),
    loanTypes: () => request("GET", "/api/loans/types"),
    calculateEmi: (principal, annualInterestRate, tenureMonths) =>
      request("POST", "/api/emi/calculate", { principal, annualInterestRate, tenureMonths }),

    // Farmer
    farmerDashboard: () => request("GET", "/api/farmer/dashboard"),
    getProfile: () => request("GET", "/api/farmer/profile"),
    updateProfile: (data) => request("PUT", "/api/farmer/profile", data),
    applyLoan: (data) => request("POST", "/api/loans/applications", data),
    myApplications: () => request("GET", "/api/loans/applications/my"),
    getApplication: (id) => request("GET", `/api/loans/applications/${id}`),
    uploadDocument: (appId, docType, file) => {
      const fd = new FormData();
      fd.append("docType", docType);
      fd.append("file", file);
      return request("POST", `/api/loans/applications/${appId}/documents`, fd, true);
    },
    myLoans: () => request("GET", "/api/loans/my"),
    emiSchedule: (loanId) => request("GET", `/api/loans/${loanId}/emi-schedule`),

    // Payments
    paymentConfig: () => request("GET", "/api/payments/config"),
    createOrder: (emiScheduleId) => request("POST", "/api/payments/razorpay/order", { emiScheduleId }),
    orderStatus: (orderId) => request("GET", `/api/payments/order/${encodeURIComponent(orderId)}/status`),
    myPayments: () => request("GET", "/api/payments/my"),
    receipt: (id) => request("GET", `/api/payments/${id}/receipt`),

    // Notifications
    notifications: () => request("GET", "/api/notifications"),
    unreadCount: () => request("GET", "/api/notifications/unread-count"),
    markRead: (id) => request("PATCH", `/api/notifications/${id}/read`, {}),
    markAllRead: () => request("PATCH", "/api/notifications/read-all", {}),

    // Admin
    adminDashboard: () => request("GET", "/api/admin/dashboard"),
    adminFarmers: (search = "") =>
      request("GET", `/api/admin/farmers${search ? `?search=${encodeURIComponent(search)}` : ""}`),
    adminFarmerProfile: (userId) => request("GET", `/api/admin/farmers/${userId}/profile`),
    adminApplications: (status = "") =>
      request("GET", `/api/admin/applications${status && status !== "ALL" ? `?status=${encodeURIComponent(status)}` : ""}`),
    approveApplication: (id, data) => request("POST", `/api/admin/applications/${id}/approve`, data),
    rejectApplication: (id, data) => request("POST", `/api/admin/applications/${id}/reject`, data),
    adminLoans: () => request("GET", "/api/admin/loans"),
    updateLoanStatus: (id, status, remarks) => request("PATCH", `/api/admin/loans/${id}/status`, { status, remarks }),
    adminPayments: () => request("GET", "/api/admin/payments"),
    recordManualPayment: (data) => request("POST", "/api/admin/payments/manual", data),
    overdueEmis: () => request("GET", "/api/admin/emis/overdue"),
    sendReminder: (emiId) => request("POST", `/api/admin/emis/${emiId}/remind`, {}),
    runReminders: () => request("POST", "/api/admin/reminders/run", {}),
    portfolioReport: () => request("GET", "/api/admin/reports/portfolio"),
    getSettings: () => request("GET", "/api/admin/settings"),
    saveSettings: (settings) => request("PUT", "/api/admin/settings", { settings }),
    auditLogs: () => request("GET", "/api/admin/audit-logs")
  };
})();
