/* ============================================================================
   KrishiSetu — Complete Farmer & Admin Web Application
   ============================================================================ */

(() => {
  "use strict";

  const I18N = {
    en: {
      brand: "KrishiSetu",
      tagline: "Farmer Loan Management System",
      heroBadge: "Secure Agricultural Fintech",
      heroTitle: "Simple, Transparent Loans for Every Farmer",
      heroDesc: "Apply for crop, equipment, irrigation, or dairy loans online. Track approval status, reducing-balance EMI schedules, verified payment receipts, and due-date reminders — all in one place.",
      feat1Title: "EMI Calculator",
      feat1Sub: "Month-wise reducing balance",
      feat2Title: "BCrypt & RBAC",
      feat2Sub: "Role-based farmer/admin access",
      feat3Title: "Smart Reminders",
      feat3Sub: "Upcoming & overdue alerts",
      feat4Title: "Receipts & Reports",
      feat4Sub: "CSV export & printable views",
      tryCalc: "Try EMI Calculator",
      signIn: "Sign In",
      register: "Farmer Register",
      loginTitle: "Welcome Back",
      loginSubtitle: "Sign in with your Farmer or Admin account",
      email: "Email Address",
      password: "Password",
      registerTitle: "Create Farmer Account",
      registerSubtitle: "Register securely in under a minute",
      createAccount: "Create Account",
      logout: "Logout",
      notifications: "Alerts",
      langToggle: "हिन्दी"
    },
    hi: {
      brand: "कृषिसेतु",
      tagline: "किसान ऋण प्रबंधन प्रणाली",
      heroBadge: "सुरक्षित कृषि वित्त",
      heroTitle: "हर किसान के लिए सरल और पारदर्शी ऋण",
      heroDesc: "फसल, उपकरण, सिंचाई या डेयरी ऋण के लिए ऑनलाइन आवेदन करें। स्वीकृति स्थिति, ईएमआई अनुसूची, भुगतान रसीदें और देय-तिथि रिमाइंडर एक ही स्थान पर देखें।",
      feat1Title: "ईएमआई कैलकुलेटर",
      feat1Sub: "मासिक रिड्यूसिंग बैलेंस",
      feat2Title: "BCrypt और RBAC",
      feat2Sub: "किसान/प्रशासक भूमिका सुरक्षा",
      feat3Title: "स्मार्ट रिमाइंडर",
      feat3Sub: "आगामी और बकाया अलर्ट",
      feat4Title: "रसीदें और रिपोर्ट",
      feat4Sub: "CSV निर्यात और प्रिंट",
      tryCalc: "ईएमआई कैलकुलेटर खोलें",
      signIn: "लॉग इन करें",
      register: "किसान पंजीकरण",
      loginTitle: "स्वागत है",
      loginSubtitle: "अपने किसान या प्रशासक खाते से लॉग इन करें",
      email: "ईमेल पता",
      password: "पासवर्ड",
      registerTitle: "किसान खाता बनाएं",
      registerSubtitle: "एक मिनट में सुरक्षित पंजीकरण करें",
      createAccount: "खाता बनाएं",
      logout: "लॉग आउट",
      notifications: "सूचनाएं",
      langToggle: "English"
    }
  };

  let lang = localStorage.getItem("krishisetu_lang") || "en";
  let currentRoute = "DASHBOARD";
  let appModal, calcModal;

  // ---------------- HELPERS ----------------
  const $ = (sel, root = document) => root.querySelector(sel);
  const esc = (s) => String(s ?? "").replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;").replace(/"/g, "&quot;");

  function inr(v) {
    const n = Number(v || 0);
    return new Intl.NumberFormat("en-IN", { style: "currency", currency: "INR", maximumFractionDigits: 2 }).format(n);
  }

  function inrCompact(v) {
    const n = Number(v || 0);
    if (Math.abs(n) >= 10000000) return `₹${(n / 10000000).toFixed(2)} Cr`;
    if (Math.abs(n) >= 100000) return `₹${(n / 100000).toFixed(2)} L`;
    return inr(n);
  }

  function fmtDate(d) {
    if (!d) return "—";
    try {
      return new Date(d).toLocaleDateString("en-IN", { day: "2-digit", month: "short", year: "numeric" });
    } catch { return d; }
  }

  function fmtDateTime(dt) {
    if (!dt) return "—";
    try {
      return new Date(dt).toLocaleString("en-IN", { day: "2-digit", month: "short", year: "numeric", hour: "2-digit", minute: "2-digit" });
    } catch { return dt; }
  }

  function loanTypeLabel(t) {
    const map = {
      CROP_LOAN: "Crop Loan",
      EQUIPMENT_LOAN: "Equipment Loan",
      IRRIGATION_LOAN: "Irrigation Loan",
      DAIRY_LIVESTOCK: "Dairy & Livestock",
      LAND_DEVELOPMENT: "Land Development",
      SEED_FERTILIZER: "Seed & Fertilizer"
    };
    return map[t] || (t ? t.replaceAll("_", " ") : "—");
  }

  function statusBadge(status) {
    const s = String(status || "").toUpperCase();
    let cls = "status-info";
    if (["APPROVED", "PAID", "VERIFIED", "ACTIVE", "TRUE", "YES"].includes(s)) cls = "status-success";
    else if (["PENDING", "UNDER_REVIEW", "CREATED"].includes(s)) cls = "status-warning";
    else if (["REJECTED", "OVERDUE", "FAILED", "DEFAULTED", "FALSE", "NO"].includes(s)) cls = "status-danger";
    return `<span class="status-pill ${cls}">${esc(s)}</span>`;
  }

  function toast(message, type = "success") {
    const container = $("#toastContainer");
    const bg = type === "danger" ? "text-bg-danger" : type === "warning" ? "text-bg-warning" : "text-bg-success";
    const el = document.createElement("div");
    el.className = `toast align-items-center ${bg} border-0`;
    el.role = "alert";
    el.innerHTML = `<div class="d-flex"><div class="toast-body fw-semibold">${esc(message)}</div><button type="button" class="btn-close btn-close-white me-2 m-auto" data-bs-dismiss="toast"></button></div>`;
    container.appendChild(el);
    const t = new bootstrap.Toast(el, { delay: 4200 });
    t.show();
    el.addEventListener("hidden.bs.toast", () => el.remove());
  }

  function exportCsv(filename, headers, rows) {
    const csvCell = (v) => {
      const s = String(v ?? "").replace(/"/g, '""');
      return /[",\n]/.test(s) ? `"${s}"` : s;
    };
    const lines = [headers.map(csvCell).join(",")];
    rows.forEach((r) => lines.push(r.map(csvCell).join(",")));
    const blob = new Blob(["\uFEFF" + lines.join("\n")], { type: "text/csv;charset=utf-8;" });
    const url = URL.createObjectURL(blob);
    const a = document.createElement("a");
    a.href = url;
    a.download = filename;
    document.body.appendChild(a);
    a.click();
    a.remove();
    URL.revokeObjectURL(url);
  }

  function applyTranslations() {
    const dict = I18N[lang] || I18N.en;
    document.querySelectorAll("[data-i18n]").forEach((el) => {
      const key = el.getAttribute("data-i18n");
      if (dict[key]) el.textContent = dict[key];
    });
    document.querySelectorAll(".lang-label").forEach((el) => {
      el.textContent = dict.langToggle;
    });
  }

  // ---------------- HEALTH CHECK ----------------
  async function checkHealth() {
    const badge = $("#healthBadge");
    try {
      const h = await Api.health();
      const up = h?.database === "CONNECTED";
      badge.className = `badge rounded-pill health-pill ${up ? "up" : "down"}`;
      badge.textContent = up ? "API & MySQL Connected" : "API Up • DB Disconnected";
    } catch {
      badge.className = "badge rounded-pill health-pill down";
      badge.textContent = "Backend Offline";
    }
  }

  // ---------------- AUTH FLOW ----------------
  function showAuthAlert(msg, type = "danger") {
    const el = $("#authAlert");
    el.className = `alert alert-${type} py-2 px-3 small`;
    el.textContent = msg;
    el.classList.remove("d-none");
  }

  function hideAuthAlert() {
    $("#authAlert").classList.add("d-none");
  }

  function switchAuthTab(mode) {
    hideAuthAlert();
    const isLogin = mode === "login";
    $("#tabLogin").classList.toggle("active", isLogin);
    $("#tabRegister").classList.toggle("active", !isLogin);
    $("#loginForm").classList.toggle("d-none", !isLogin);
    $("#registerForm").classList.toggle("d-none", isLogin);
  }

  function enterApp(user) {
    $("#authView").classList.add("d-none");
    $("#appView").classList.remove("d-none");
    $("#sidebarRoleLabel").textContent = user.role === "ADMIN" ? "ADMIN PORTAL" : "FARMER PORTAL";
    $("#sidebarUserName").textContent = user.fullName || "User";
    $("#sidebarUserEmail").textContent = user.email || "";
    $("#userAvatar").textContent = (user.fullName || "U").charAt(0).toUpperCase();
    buildSidebar(user.role);
    navigate("DASHBOARD");
    refreshUnreadCount();
  }

  function logout() {
    Api.clearSession();
    $("#appView").classList.add("d-none");
    $("#authView").classList.remove("d-none");
    $("#loginPassword").value = "";
    switchAuthTab("login");
  }

  // ---------------- SIDEBAR & ROUTING ----------------
  function buildSidebar(role) {
    const routes = role === "ADMIN"
      ? [
          { key: "DASHBOARD", label: "Dashboard", icon: "bi-grid-1x2-fill" },
          { key: "FARMERS", label: "All Farmers", icon: "bi-people-fill" },
          { key: "APPLICATIONS", label: "Loan Applications", icon: "bi-file-earmark-text-fill" },
          { key: "ALL_LOANS", label: "Loan Accounts", icon: "bi-bank2" },
          { key: "ALL_PAYMENTS", label: "EMI Payments", icon: "bi-currency-rupee" },
          { key: "OVERDUE", label: "Overdue EMIs", icon: "bi-exclamation-triangle-fill" },
          { key: "EMI_CALC", label: "EMI Calculator", icon: "bi-calculator-fill" },
          { key: "REPORTS", label: "Reports", icon: "bi-bar-chart-fill" },
          { key: "NOTIFICATIONS", label: "Notifications", icon: "bi-bell-fill" },
          { key: "SETTINGS", label: "Reminders & Logs", icon: "bi-gear-fill" }
        ]
      : [
          { key: "DASHBOARD", label: "Dashboard", icon: "bi-grid-1x2-fill" },
          { key: "PROFILE", label: "My Profile", icon: "bi-person-vcard-fill" },
          { key: "APPLY_LOAN", label: "Apply for Loan", icon: "bi-plus-circle-fill" },
          { key: "MY_LOANS", label: "My Loans & EMIs", icon: "bi-bank2" },
          { key: "PAYMENTS", label: "Payments & Receipts", icon: "bi-receipt-cutoff" },
          { key: "EMI_CALC", label: "EMI Calculator", icon: "bi-calculator-fill" },
          { key: "NOTIFICATIONS", label: "Notifications", icon: "bi-bell-fill" }
        ];

    const nav = $("#sidebarNav");
    nav.innerHTML = routes.map((r) => `
      <a class="nav-link ${r.key === currentRoute ? "active" : ""}" data-route="${r.key}">
        <i class="bi ${r.icon}"></i><span>${esc(r.label)}</span>
      </a>
    `).join("");

    nav.querySelectorAll("[data-route]").forEach((link) => {
      link.addEventListener("click", () => {
        navigate(link.getAttribute("data-route"));
        closeMobileSidebar();
      });
    });
  }

  function closeMobileSidebar() {
    $("#sidebar").classList.remove("open");
    $("#sidebarBackdrop").classList.remove("show");
  }

  async function refreshUnreadCount() {
    try {
      const res = await Api.unreadCount();
      const n = res?.unreadCount || 0;
      const badge = $("#topBellBadge");
      badge.textContent = n;
      badge.classList.toggle("d-none", n <= 0);
    } catch { /* ignore */ }
  }

  async function navigate(route) {
    currentRoute = route;
    document.querySelectorAll("#sidebarNav .nav-link").forEach((el) => {
      el.classList.toggle("active", el.getAttribute("data-route") === route);
    });

    const user = Api.getUser();
    const isAdmin = user?.role === "ADMIN";
    const titles = {
      DASHBOARD: isAdmin ? "Administrator Dashboard" : "Farmer Dashboard",
      PROFILE: "My Farmer Profile",
      APPLY_LOAN: "Apply for Agricultural Loan",
      MY_LOANS: "My Loans & EMI Schedule",
      PAYMENTS: "Payment History & Receipts",
      EMI_CALC: "Reducing-Balance EMI Calculator",
      NOTIFICATIONS: "Notifications & Reminders",
      FARMERS: "Registered Farmers",
      APPLICATIONS: "Loan Applications Queue",
      ALL_LOANS: "All Loan Accounts & EMIs",
      ALL_PAYMENTS: "All EMI Payments",
      OVERDUE: "Overdue EMIs & Reminders",
      REPORTS: "Portfolio & Delinquency Reports",
      SETTINGS: "Reminder Settings & Audit Logs"
    };
    $("#pageTitle").textContent = titles[route] || "Dashboard";
    const host = $("#pageContent");
    host.innerHTML = `<div class="text-center py-5 text-muted"><div class="spinner-border text-success mb-2"></div><div>Loading…</div></div>`;

    try {
      switch (route) {
        case "DASHBOARD": isAdmin ? await renderAdminDashboard(host) : await renderFarmerDashboard(host); break;
        case "PROFILE": await renderFarmerProfile(host); break;
        case "APPLY_LOAN": await renderApplyLoan(host); break;
        case "MY_LOANS": await renderFarmerLoans(host); break;
        case "PAYMENTS": await renderFarmerPayments(host); break;
        case "EMI_CALC": renderEmiCalculator(host); break;
        case "NOTIFICATIONS": await renderNotifications(host); break;
        case "FARMERS": await renderAdminFarmers(host); break;
        case "APPLICATIONS": await renderAdminApplications(host); break;
        case "ALL_LOANS": await renderAdminLoans(host); break;
        case "ALL_PAYMENTS": await renderAdminPayments(host); break;
        case "OVERDUE": await renderAdminOverdue(host); break;
        case "REPORTS": await renderAdminReports(host); break;
        case "SETTINGS": await renderAdminSettings(host); break;
        default: host.innerHTML = `<div class="alert alert-warning">Unknown page</div>`;
      }
    } catch (err) {
      host.innerHTML = `<div class="alert alert-danger"><i class="bi bi-exclamation-octagon me-2"></i>${esc(err.message)}</div>`;
      if (err.status === 401) logout();
    }
  }

  // ---------------- KPI & MODAL HELPERS ----------------
  function kpiHtml(title, value, sub, icon, accent = "#2D6A4F") {
    return `
      <div class="kpi-card" style="--accent:${accent}">
        <div class="d-flex justify-content-between align-items-start mb-2">
          <span class="text-muted small fw-bold text-uppercase">${esc(title)}</span>
          <span class="kpi-icon" style="background:${accent}1f; color:${accent}"><i class="bi ${icon}"></i></span>
        </div>
        <div class="kpi-value mb-1">${esc(value)}</div>
        <div class="text-muted small">${esc(sub)}</div>
      </div>`;
  }

  function openModal(title, bodyHtml, footerHtml = `<button type="button" class="btn btn-outline-secondary" data-bs-dismiss="modal">Close</button>`) {
    $("#appModalTitle").textContent = title;
    $("#appModalBody").innerHTML = bodyHtml;
    $("#appModalFooter").innerHTML = footerHtml;
    appModal.show();
  }

  // ---------------- FARMER DASHBOARD ----------------
  async function renderFarmerDashboard(host) {
    const s = await Api.farmerDashboard();
    const user = Api.getUser();
    host.innerHTML = `
      ${s.overdueEmis > 0 ? `<div class="alert alert-danger d-flex align-items-center justify-content-between">
        <div><i class="bi bi-exclamation-triangle-fill me-2"></i>You have <strong>${s.overdueEmis}</strong> overdue EMI installment(s). Please pay promptly to avoid extra late fees.</div>
        <button class="btn btn-sm btn-danger" id="dashGoLoans">View EMIs</button>
      </div>` : ""}
      <div class="row g-3 mb-4">
        <div class="col-sm-6 col-xl-3">${kpiHtml("Total Borrowed", inrCompact(s.totalBorrowed), `${s.activeLoans} active loans`, "bi-bank2", "#1B4332")}</div>
        <div class="col-sm-6 col-xl-3">${kpiHtml("Total Repaid", inrCompact(s.totalPaid), `${s.approvedApplications} approved apps`, "bi-check-circle-fill", "#2D6A4F")}</div>
        <div class="col-sm-6 col-xl-3">${kpiHtml("Outstanding Balance", inrCompact(s.totalOutstanding), `${s.overdueEmis} overdue EMIs`, "bi-wallet2", "#D49A1A")}</div>
        <div class="col-sm-6 col-xl-3">${kpiHtml("Next Due EMI", s.nextDueDate ? inr(s.nextDueAmount) : "None", s.nextDueDate ? `Due: ${fmtDate(s.nextDueDate)}` : "All clear", "bi-calendar-event", "#075985")}</div>
      </div>

      <div class="row g-3">
        <div class="col-lg-6">
          <div class="surface-card p-4 h-100">
            <h5 class="fw-bold text-forest mb-3">Repayment Progress</h5>
            <canvas id="farmerDonut" class="chart-canvas"></canvas>
          </div>
        </div>
        <div class="col-lg-6">
          <div class="surface-card p-4 h-100 d-flex flex-column justify-content-between">
            <div>
              <h5 class="fw-bold text-forest mb-1">Welcome, ${esc(user?.fullName || "")}</h5>
              <p class="text-muted small mb-3">Applications: <strong>${s.totalApplications}</strong> • Pending: <strong>${s.pendingApplications}</strong> • Unread Alerts: <strong>${s.unreadNotifications}</strong></p>
              <div class="row g-2">
                <div class="col-sm-6"><button class="btn btn-forest w-100 py-2" data-go="APPLY_LOAN"><i class="bi bi-plus-circle me-1"></i> Apply for Loan</button></div>
                <div class="col-sm-6"><button class="btn btn-outline-forest w-100 py-2" data-go="MY_LOANS"><i class="bi bi-bank me-1"></i> My Loans & EMIs</button></div>
                <div class="col-sm-6"><button class="btn btn-outline-forest w-100 py-2" data-go="EMI_CALC"><i class="bi bi-calculator me-1"></i> EMI Calculator</button></div>
                <div class="col-sm-6"><button class="btn btn-outline-forest w-100 py-2" data-go="PROFILE"><i class="bi bi-person-vcard me-1"></i> Update Profile</button></div>
              </div>
            </div>
            <div class="mt-3 p-3 rounded-3 bg-cream small text-muted">
              <i class="bi bi-lightbulb text-warning me-1"></i> Tip: Keep your profile &amp; KYC documents updated for faster loan approval.
            </div>
          </div>
        </div>
      </div>`;

    Charts.drawDonut($("#farmerDonut"), s.loanSummaryByStatus);
    host.querySelectorAll("[data-go]").forEach((b) => b.addEventListener("click", () => navigate(b.getAttribute("data-go"))));
    $("#dashGoLoans")?.addEventListener("click", () => navigate("MY_LOANS"));
  }

  // ---------------- FARMER PROFILE ----------------
  async function renderFarmerProfile(host) {
    const p = await Api.getProfile();
    host.innerHTML = `
      <form id="profileForm" class="surface-card p-4">
        <div class="d-flex justify-content-between align-items-center mb-3 flex-wrap gap-2">
          <h5 class="fw-bold text-forest mb-0">Personal, Farm &amp; Bank Details</h5>
          <button type="submit" class="btn btn-forest px-4"><i class="bi bi-check2-circle me-1"></i> Save Profile</button>
        </div>
        <div class="row g-3">
          <div class="col-md-4"><label class="form-label small fw-bold">Full Name</label><input class="form-control" name="fullName" value="${esc(p.fullName)}" required></div>
          <div class="col-md-4"><label class="form-label small fw-bold">Mobile (10 digits)</label><input class="form-control" name="phone" value="${esc(p.phone)}" maxlength="10" required></div>
          <div class="col-md-4"><label class="form-label small fw-bold">Father's Name</label><input class="form-control" name="fatherName" value="${esc(p.fatherName || "")}"></div>
          <div class="col-md-3"><label class="form-label small fw-bold">Village</label><input class="form-control" name="village" value="${esc(p.village || "")}"></div>
          <div class="col-md-3"><label class="form-label small fw-bold">District</label><input class="form-control" name="district" value="${esc(p.district || "")}"></div>
          <div class="col-md-3"><label class="form-label small fw-bold">State</label><input class="form-control" name="state" value="${esc(p.state || "")}"></div>
          <div class="col-md-3"><label class="form-label small fw-bold">Pincode</label><input class="form-control" name="pincode" maxlength="6" value="${esc(p.pincode || "")}"></div>
          <div class="col-12"><label class="form-label small fw-bold">Address</label><input class="form-control" name="address" value="${esc(p.address || "")}"></div>

          <div class="col-12 pt-2"><h6 class="fw-bold text-emerald border-bottom pb-1">Farm &amp; Crop Details</h6></div>
          <div class="col-md-3"><label class="form-label small fw-bold">Land Area (Acres)</label><input type="number" step="0.01" min="0" class="form-control" name="landAreaAcres" value="${p.landAreaAcres ?? ""}"></div>
          <div class="col-md-3"><label class="form-label small fw-bold">Primary Crop</label><input class="form-control" name="primaryCrop" value="${esc(p.primaryCrop || "")}"></div>
          <div class="col-md-3"><label class="form-label small fw-bold">Soil Type</label><input class="form-control" name="soilType" value="${esc(p.soilType || "")}"></div>
          <div class="col-md-3"><label class="form-label small fw-bold">Annual Income (₹)</label><input type="number" step="0.01" min="0" class="form-control" name="annualIncome" value="${p.annualIncome ?? ""}"></div>

          <div class="col-12 pt-2"><h6 class="fw-bold text-emerald border-bottom pb-1">KYC &amp; Bank Details (Sensitive IDs Masked)</h6></div>
          <div class="col-md-3"><label class="form-label small fw-bold">ID Type</label>
            <select class="form-select" name="idType">
              ${["AADHAAR", "PAN", "VOTER_ID", "KISAN_CARD"].map((t) => `<option value="${t}" ${p.idType === t ? "selected" : ""}>${t}</option>`).join("")}
            </select>
          </div>
          <div class="col-md-3"><label class="form-label small fw-bold">ID Number</label><input class="form-control" name="idNumber" value="${esc(p.idNumberMasked || "")}" placeholder="Enter to update"></div>
          <div class="col-md-3"><label class="form-label small fw-bold">KCC Number</label><input class="form-control" name="kccNumber" value="${esc(p.kccNumber || "")}"></div>
          <div class="col-md-3"><label class="form-label small fw-bold">Bank Name</label><input class="form-control" name="bankName" value="${esc(p.bankName || "")}"></div>
          <div class="col-md-4"><label class="form-label small fw-bold">Account Holder</label><input class="form-control" name="accountHolder" value="${esc(p.accountHolder || "")}"></div>
          <div class="col-md-4"><label class="form-label small fw-bold">Account Number</label><input class="form-control" name="bankAccountNumber" value="${esc(p.bankAccountMasked || "")}" placeholder="Enter to update"></div>
          <div class="col-md-4"><label class="form-label small fw-bold">IFSC Code</label><input class="form-control text-uppercase" name="ifscCode" value="${esc(p.ifscCode || "")}" placeholder="e.g. SBIN0001234"></div>
        </div>
      </form>`;

    $("#profileForm").addEventListener("submit", async (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      const body = {};
      fd.forEach((v, k) => {
        const val = String(v).trim();
        if (k === "idNumber" || k === "bankAccountNumber") {
          if (val && !val.startsWith("XXXX")) body[k] = val;
        } else if (k === "landAreaAcres" || k === "annualIncome") {
          if (val) body[k] = Number(val);
        } else if (k === "ifscCode") {
          body[k] = val.toUpperCase();
        } else {
          body[k] = val;
        }
      });
      try {
        await Api.updateProfile(body);
        toast("Profile updated successfully!");
        renderFarmerProfile(host);
      } catch (err) { toast(err.message, "danger"); }
    });
  }

  // ---------------- APPLY FOR LOAN ----------------
  async function renderApplyLoan(host) {
    const types = await Api.loanTypes();
    host.innerHTML = `
      <form id="applyLoanForm" class="surface-card p-4">
        <h5 class="fw-bold text-forest mb-3">New Agricultural Loan Application</h5>
        <div class="row g-3">
          <div class="col-md-6">
            <label class="form-label small fw-bold">Loan Type *</label>
            <select class="form-select" id="applyType" required>
              ${types.map((t) => `<option value="${t.code}" data-rate="${t.defaultInterestRate}">${esc(t.labelEn)} (${t.defaultInterestRate}% p.a.)</option>`).join("")}
            </select>
          </div>
          <div class="col-md-6">
            <label class="form-label small fw-bold">Interest Rate (% p.a.)</label>
            <input type="text" class="form-control bg-light" id="applyRate" value="${types[0]?.defaultInterestRate || 7}%" readonly />
          </div>
          <div class="col-md-4">
            <label class="form-label small fw-bold">Requested Amount (₹) *</label>
            <input type="number" class="form-control" id="applyAmount" value="100000" min="1000" max="5000000" required />
          </div>
          <div class="col-md-4">
            <label class="form-label small fw-bold">Tenure (Months) *</label>
            <input type="number" class="form-control" id="applyTenure" value="12" min="3" max="240" required />
          </div>
          <div class="col-md-4">
            <label class="form-label small fw-bold">Harvest Season</label>
            <select class="form-select" id="applySeason">
              <option>Kharif</option><option>Rabi</option><option>Zaid</option><option>Year-Round</option>
            </select>
          </div>
          <div class="col-12">
            <label class="form-label small fw-bold">Collateral / Notes (Optional)</label>
            <input type="text" class="form-control" id="applyCollateral" placeholder="e.g. 4.5 acres agricultural land" />
          </div>
          <div class="col-12">
            <label class="form-label small fw-bold">Purpose of Loan * (min 10 characters)</label>
            <textarea class="form-control" id="applyPurpose" rows="3" minlength="10" maxlength="500" placeholder="Describe how you will use this loan (seeds, tractor, drip irrigation, etc.)" required></textarea>
          </div>
          <div class="col-12">
            <div class="emi-preview-box p-3 d-flex justify-content-between align-items-center flex-wrap gap-2">
              <span class="fw-bold text-forest"><i class="bi bi-calculator me-1"></i> Estimated Monthly EMI (Reducing Balance):</span>
              <span id="applyEmiPreview" class="fs-4 fw-bold text-forest">—</span>
            </div>
          </div>
          <div class="col-12">
            <label class="form-label small fw-bold">Supporting Documents (Optional — PDF, JPG, PNG up to 10 MB)</label>
            <input type="file" class="form-control" id="applyFiles" multiple accept=".pdf,.jpg,.jpeg,.png" />
          </div>
        </div>
        <div class="mt-4 text-end">
          <button type="submit" class="btn btn-forest px-4 py-2 fw-semibold" id="applySubmitBtn">
            <i class="bi bi-send-check me-1"></i> Submit Loan Application
          </button>
        </div>
      </form>`;

    function updatePreview() {
      const opt = $("#applyType").selectedOptions[0];
      const rate = Number(opt?.dataset.rate || 7);
      $("#applyRate").value = `${rate}%`;
      const p = Number($("#applyAmount").value || 0);
      const n = Number($("#applyTenure").value || 0);
      if (p <= 0 || n <= 0) { $("#applyEmiPreview").textContent = "—"; return; }
      const r = rate / 1200;
      const emi = r === 0 ? p / n : (p * r * Math.pow(1 + r, n)) / (Math.pow(1 + r, n) - 1);
      $("#applyEmiPreview").textContent = `${inr(emi)} / month`;
    }

    $("#applyType").addEventListener("change", updatePreview);
    $("#applyAmount").addEventListener("input", updatePreview);
    $("#applyTenure").addEventListener("input", updatePreview);
    updatePreview();

    $("#applyLoanForm").addEventListener("submit", async (e) => {
      e.preventDefault();
      const btn = $("#applySubmitBtn");
      btn.disabled = true;
      try {
        const app = await Api.applyLoan({
          loanType: $("#applyType").value,
          requestedAmount: Number($("#applyAmount").value),
          tenureMonths: Number($("#applyTenure").value),
          purpose: $("#applyPurpose").value.trim(),
          harvestSeason: $("#applySeason").value,
          collateralDetails: $("#applyCollateral").value.trim()
        });
        const files = $("#applyFiles").files;
        for (const f of files) {
          await Api.uploadDocument(app.id, "SUPPORTING_DOCUMENT", f);
        }
        toast(`Application ${app.applicationNo} submitted!`);
        navigate("MY_LOANS");
      } catch (err) {
        toast(err.message, "danger");
      } finally { btn.disabled = false; }
    });
  }

  // ---------------- FARMER LOANS & EMIs ----------------
  async function renderFarmerLoans(host) {
    const [apps, loans] = await Promise.all([Api.myApplications(), Api.myLoans()]);
    host.innerHTML = `
      <ul class="nav nav-tabs mb-3" role="tablist">
        <li class="nav-item"><button class="nav-link active" data-bs-toggle="tab" data-bs-target="#tabLoans" type="button">Approved Loans &amp; EMI Schedule (${loans.length})</button></li>
        <li class="nav-item"><button class="nav-link" data-bs-toggle="tab" data-bs-target="#tabApps" type="button">My Applications (${apps.length})</button></li>
      </ul>
      <div class="tab-content">
        <div class="tab-pane fade show active" id="tabLoans">
          <div class="surface-card p-3 mb-3">
            <div class="table-responsive">
              <table class="table table-clean mb-0" id="farmerLoansTable">
                <thead><tr><th>Loan Account</th><th>Type</th><th>Principal</th><th>EMI</th><th>Paid</th><th>Outstanding</th><th>Next Due</th><th>Status</th></tr></thead>
                <tbody>
                  ${loans.length ? loans.map((l) => `
                    <tr class="clickable" data-loan-id="${l.id}">
                      <td class="fw-bold text-forest">${esc(l.loanAccountNo)}</td>
                      <td>${esc(loanTypeLabel(l.loanType))}</td>
                      <td>${inr(l.principalAmount)}</td>
                      <td>${inr(l.monthlyEmi)}</td>
                      <td class="text-success fw-semibold">${inr(l.totalPaid)}</td>
                      <td class="fw-semibold">${inr(l.outstandingBalance)}</td>
                      <td>${l.nextDueDate ? fmtDate(l.nextDueDate) : "Closed"}</td>
                      <td>${statusBadge(l.status)}</td>
                    </tr>`).join("") : `<tr><td colspan="8" class="text-center text-muted py-4">No approved loans yet.</td></tr>`}
                </tbody>
              </table>
            </div>
          </div>
          <div class="surface-card p-3">
            <h6 class="fw-bold text-forest mb-2">EMI Schedule <span class="text-muted fw-normal small">(Click a loan row above)</span></h6>
            <div id="farmerEmiWrap" class="table-responsive">
              <div class="text-muted small py-3">Select a loan to view its month-wise EMI schedule.</div>
            </div>
          </div>
        </div>

        <div class="tab-pane fade" id="tabApps">
          <div class="surface-card p-3">
            <div class="mb-2"><input type="search" id="appSearch" class="form-control form-control-sm" style="max-width:300px;" placeholder="Search applications…"></div>
            <div class="table-responsive">
              <table class="table table-clean mb-0" id="farmerAppsTable">
                <thead><tr><th>App No</th><th>Type</th><th>Requested</th><th>Sanctioned</th><th>Tenure</th><th>Docs</th><th>Status</th><th>Action</th></tr></thead>
                <tbody>
                  ${apps.length ? apps.map((a) => `
                    <tr>
                      <td class="fw-bold">${esc(a.applicationNo)}</td>
                      <td>${esc(loanTypeLabel(a.loanType))}</td>
                      <td>${inr(a.requestedAmount)}</td>
                      <td>${a.sanctionedAmount ? inr(a.sanctionedAmount) : "—"}</td>
                      <td>${a.tenureMonths} mo</td>
                      <td>${a.documentCount}</td>
                      <td>${statusBadge(a.status)}</td>
                      <td><button class="btn btn-sm btn-outline-forest view-app-btn" data-id="${a.id}">Details &amp; Docs</button></td>
                    </tr>`).join("") : `<tr><td colspan="8" class="text-center text-muted py-4">No applications submitted yet.</td></tr>`}
                </tbody>
              </table>
            </div>
          </div>
        </div>
      </div>`;

    async function loadEmi(loanId) {
      const emis = await Api.emiSchedule(loanId);
      $("#farmerEmiWrap").innerHTML = `
        <table class="table table-clean mb-0">
          <thead><tr><th>#</th><th>Due Date</th><th>Opening</th><th>EMI</th><th>Principal</th><th>Interest</th><th>Late Fee</th><th>Total</th><th>Status</th><th>Action</th></tr></thead>
          <tbody>
            ${emis.map((e) => `
              <tr>
                <td>${e.installmentNo}</td>
                <td>${fmtDate(e.dueDate)}</td>
                <td>${inr(e.openingBalance)}</td>
                <td>${inr(e.emiAmount)}</td>
                <td>${inr(e.principalComponent)}</td>
                <td>${inr(e.interestComponent)}</td>
                <td>${inr(e.lateFee)}</td>
                <td class="fw-bold">${inr(e.totalPayable)}</td>
                <td>${statusBadge(e.status)}</td>
                <td>${e.status !== "PAID" ? `<button class="btn btn-sm btn-forest pay-emi-btn" data-emi='${JSON.stringify({ id: e.id, no: e.installmentNo, amt: e.totalPayable, loan: e.loanAccountNo })}'>Pay Now</button>` : `<span class="text-muted small">${fmtDate(e.paidAt)}</span>`}</td>
              </tr>`).join("")}
          </tbody>
        </table>`;
      $("#farmerEmiWrap").querySelectorAll(".pay-emi-btn").forEach((b) => {
        b.addEventListener("click", () => openPaymentModal(JSON.parse(b.getAttribute("data-emi")), () => renderFarmerLoans(host)));
      });
    }

    host.querySelectorAll("#farmerLoansTable tbody tr[data-loan-id]").forEach((tr) => {
      tr.addEventListener("click", () => {
        host.querySelectorAll("#farmerLoansTable tbody tr").forEach((r) => r.classList.remove("row-selected"));
        tr.classList.add("row-selected");
        loadEmi(tr.getAttribute("data-loan-id"));
      });
    });
    if (loans.length) {
      host.querySelector("#farmerLoansTable tbody tr[data-loan-id]").classList.add("row-selected");
      loadEmi(loans[0].id);
    }

    host.querySelectorAll(".view-app-btn").forEach((b) => {
      b.addEventListener("click", () => openAppDetailsModal(b.getAttribute("data-id"), true, () => renderFarmerLoans(host)));
    });
    $("#appSearch")?.addEventListener("input", (e) => filterTable("#farmerAppsTable", e.target.value));
  }

  async function openPaymentModal(emi, onPaid) {
    try {
      const cfg = await Api.paymentConfig();
      if (!cfg.configured) {
        openModal(`Pay EMI #${emi.no} (${emi.loan})`, `
          <div class="alert alert-warning">
            <strong>Razorpay TEST keys are not configured on the backend.</strong><br/>
            Set <code>RAZORPAY_KEY_ID</code> and <code>RAZORPAY_KEY_SECRET</code> in <code>backend/src/main/resources/application-local.properties</code> and restart the backend to enable online Checkout.<br/>
            Admins can also record verified offline Cash/UPI/NEFT receipts from <strong>Admin → EMI Payments</strong>.
          </div>`);
        return;
      }
      const order = await Api.createOrder(emi.id);
      openModal(`Pay EMI #${emi.no} — ${inr(emi.amt)}`, `
        <p class="small text-muted">Order <strong>${esc(order.orderId)}</strong> created (Receipt: <strong>${esc(order.receiptNo)}</strong>).</p>
        <div class="d-grid gap-2">
          <a href="${esc(order.checkoutUrl)}" target="_blank" class="btn btn-forest py-2"><i class="bi bi-credit-card me-1"></i> Open Razorpay TEST Checkout</a>
          <button type="button" class="btn btn-outline-forest" id="checkOrderStatusBtn">I Completed Payment — Verify Status</button>
        </div>
        <div id="payStatusBox" class="mt-3"></div>`);
      $("#checkOrderStatusBtn").addEventListener("click", async () => {
        try {
          const p = await Api.orderStatus(order.orderId);
          if (p.status === "VERIFIED") {
            appModal.hide();
            toast(`Payment VERIFIED! Receipt: ${p.receiptNo}`);
            if (onPaid) onPaid();
          } else {
            $("#payStatusBox").innerHTML = `<div class="alert alert-info small mb-0">Current status: <strong>${esc(p.status)}</strong></div>`;
          }
        } catch (err) { toast(err.message, "danger"); }
      });
    } catch (err) { toast(err.message, "danger"); }
  }

  async function openAppDetailsModal(appId, canUpload, onRefresh) {
    const a = await Api.getApplication(appId);
    const docsHtml = (a.documents || []).map((d) => `
      <tr>
        <td>${esc(d.docType)}</td>
        <td>${esc(d.originalFilename)}</td>
        <td>${Math.round((d.fileSizeBytes || 0) / 1024)} KB</td>
        <td><button class="btn btn-sm btn-outline-forest dl-doc-btn" data-id="${d.id}" data-name="${esc(d.originalFilename)}"><i class="bi bi-download"></i></button></td>
      </tr>`).join("") || `<tr><td colspan="4" class="text-muted text-center">No documents uploaded</td></tr>`;

    openModal(`Application ${a.applicationNo}`, `
      <div class="surface-card p-3 mb-3 small">
        <div class="row g-2">
          <div class="col-sm-6"><strong>Farmer:</strong> ${esc(a.farmerName)} (${esc(a.farmerPhone)})</div>
          <div class="col-sm-6"><strong>Status:</strong> ${statusBadge(a.status)}</div>
          <div class="col-sm-6"><strong>Loan Type:</strong> ${esc(loanTypeLabel(a.loanType))}</div>
          <div class="col-sm-6"><strong>Requested:</strong> ${inr(a.requestedAmount)} (${a.tenureMonths} mo @ ${a.interestRate}%)</div>
          <div class="col-12"><strong>Purpose:</strong> ${esc(a.purpose)}</div>
          <div class="col-12"><strong>Admin Remarks:</strong> ${esc(a.adminRemarks || "—")}</div>
        </div>
      </div>
      <h6 class="fw-bold text-forest">Supporting Documents</h6>
      <table class="table table-clean table-sm"><thead><tr><th>Type</th><th>File</th><th>Size</th><th></th></tr></thead><tbody>${docsHtml}</tbody></table>
      ${canUpload && a.status !== "REJECTED" ? `
        <div class="input-group input-group-sm mt-2">
          <input type="text" id="upDocType" class="form-control" value="LAND_RECORD" placeholder="Doc Type" style="max-width:150px;">
          <input type="file" id="upDocFile" class="form-control" accept=".pdf,.jpg,.jpeg,.png">
          <button class="btn btn-forest" id="upDocBtn" type="button">Upload</button>
        </div>` : ""}`);

    $("#appModalBody").querySelectorAll(".dl-doc-btn").forEach((b) => {
      b.addEventListener("click", () => Api.downloadFile(b.getAttribute("data-id"), b.getAttribute("data-name")).catch((e) => toast(e.message, "danger")));
    });
    $("#upDocBtn")?.addEventListener("click", async () => {
      const file = $("#upDocFile").files[0];
      if (!file) return toast("Choose a file first.", "warning");
      try {
        await Api.uploadDocument(appId, $("#upDocType").value || "SUPPORTING_DOCUMENT", file);
        toast("Document uploaded!");
        appModal.hide();
        if (onRefresh) onRefresh();
      } catch (err) { toast(err.message, "danger"); }
    });
  }

  // ---------------- PAYMENTS & RECEIPTS ----------------
  async function renderFarmerPayments(host) {
    const payments = await Api.myPayments();
    renderPaymentsTable(host, payments, "My_Payments.csv");
  }

  function renderPaymentsTable(host, payments, csvName) {
    host.innerHTML = `
      <div class="surface-card p-3">
        <div class="d-flex justify-content-between align-items-center mb-3 flex-wrap gap-2">
          <input type="search" id="paySearch" class="form-control form-control-sm" style="max-width:300px;" placeholder="Search receipt, loan, reference…">
          <button class="btn btn-sm btn-outline-forest" id="payCsvBtn"><i class="bi bi-filetype-csv me-1"></i> Export CSV</button>
        </div>
        <div class="table-responsive">
          <table class="table table-clean mb-0" id="payTable">
            <thead><tr><th>Receipt No</th><th>Farmer</th><th>Loan Account</th><th>EMI #</th><th>Amount</th><th>Method</th><th>Status</th><th>Paid At</th><th>Receipt</th></tr></thead>
            <tbody>
              ${payments.length ? payments.map((p) => `
                <tr>
                  <td class="fw-bold text-forest">${esc(p.receiptNo)}</td>
                  <td>${esc(p.farmerName)}</td>
                  <td>${esc(p.loanAccountNo)}</td>
                  <td>#${p.installmentNo}</td>
                  <td class="fw-bold">${inr(p.amount)}</td>
                  <td>${esc(p.paymentMethod)}</td>
                  <td>${statusBadge(p.status)}</td>
                  <td>${fmtDateTime(p.paidAt || p.createdAt)}</td>
                  <td><button class="btn btn-sm btn-outline-forest view-rcpt-btn" data-id="${p.id}">View</button></td>
                </tr>`).join("") : `<tr><td colspan="9" class="text-center text-muted py-4">No payments recorded yet.</td></tr>`}
            </tbody>
          </table>
        </div>
      </div>`;

    $("#paySearch").addEventListener("input", (e) => filterTable("#payTable", e.target.value));
    $("#payCsvBtn").addEventListener("click", () => exportCsv(csvName,
      ["Receipt", "Farmer", "Loan", "EMI", "Amount", "Method", "Status", "Paid At"],
      payments.map((p) => [p.receiptNo, p.farmerName, p.loanAccountNo, p.installmentNo, p.amount, p.paymentMethod, p.status, fmtDateTime(p.paidAt || p.createdAt)])
    ));
    host.querySelectorAll(".view-rcpt-btn").forEach((b) => {
      b.addEventListener("click", async () => {
        const p = await Api.receipt(b.getAttribute("data-id"));
        openModal(`Receipt ${p.receiptNo}`, `
          <div id="printableArea" class="receipt-box">
            <div class="d-flex justify-content-between align-items-center border-bottom pb-2 mb-3">
              <div><h5 class="fw-bold text-forest mb-0">KrishiSetu Payment Receipt</h5><small class="text-muted">${esc(p.receiptNo)}</small></div>
              ${statusBadge(p.status)}
            </div>
            <table class="table table-sm mb-0">
              <tr><th class="text-muted">Farmer</th><td>${esc(p.farmerName)} (${esc(p.farmerEmail)})</td></tr>
              <tr><th class="text-muted">Loan Account</th><td>${esc(p.loanAccountNo)}</td></tr>
              <tr><th class="text-muted">Installment</th><td>EMI #${p.installmentNo}</td></tr>
              <tr><th class="text-muted">Amount Paid</th><td class="fs-5 fw-bold text-forest">${inr(p.amount)}</td></tr>
              <tr><th class="text-muted">Method</th><td>${esc(p.paymentMethod)}</td></tr>
              <tr><th class="text-muted">Reference / Order</th><td>${esc(p.razorpayPaymentId || p.externalReference || p.razorpayOrderId || "—")}</td></tr>
              <tr><th class="text-muted">Date &amp; Time</th><td>${fmtDateTime(p.paidAt || p.createdAt)}</td></tr>
              <tr><th class="text-muted">Note</th><td>${esc(p.verificationNote || "—")}</td></tr>
            </table>
          </div>`,
          `<button class="btn btn-forest" onclick="window.print()"><i class="bi bi-printer me-1"></i> Print Receipt</button><button class="btn btn-outline-secondary" data-bs-dismiss="modal">Close</button>`);
      });
    });
  }

  // ---------------- EMI CALCULATOR ----------------
  function renderEmiCalculator(host) {
    host.innerHTML = `
      <div class="surface-card p-4 mb-3">
        <div class="row g-3 align-items-end">
          <div class="col-md-3"><label class="form-label small fw-bold">Principal (₹)</label><input type="number" id="calcP" class="form-control" value="150000" min="1000"></div>
          <div class="col-md-3"><label class="form-label small fw-bold">Annual Rate (%)</label><input type="number" step="0.01" id="calcR" class="form-control" value="7.00" min="0" max="40"></div>
          <div class="col-md-3"><label class="form-label small fw-bold">Tenure (Months)</label><input type="number" id="calcN" class="form-control" value="24" min="1" max="360"></div>
          <div class="col-md-3"><button type="button" id="calcGo" class="btn btn-forest w-100 py-2"><i class="bi bi-calculator me-1"></i> Calculate EMI</button></div>
        </div>
      </div>

      <div class="row g-3 mb-3">
        <div class="col-md-8">
          <div class="row g-3 h-100">
            <div class="col-sm-4">${kpiHtml("Monthly EMI", "—", "Reducing balance", "bi-cash-stack", "#2D6A4F")}</div>
            <div class="col-sm-4">${kpiHtml("Total Interest", "—", "Payable over tenure", "bi-percent", "#D49A1A")}</div>
            <div class="col-sm-4">${kpiHtml("Total Repayment", "—", "Principal + Interest", "bi-wallet-fill", "#1B4332")}</div>
          </div>
        </div>
        <div class="col-md-4">
          <div class="surface-card p-3 h-100"><canvas id="calcDonut" class="chart-canvas" style="height:150px;"></canvas></div>
        </div>
      </div>

      <div class="surface-card p-3">
        <div class="d-flex justify-content-between align-items-center mb-2">
          <h6 class="fw-bold text-forest mb-0">Month-Wise Amortization Schedule</h6>
          <button type="button" id="calcCsvBtn" class="btn btn-sm btn-outline-forest"><i class="bi bi-filetype-csv me-1"></i> Export CSV</button>
        </div>
        <div class="table-responsive" style="max-height:360px;">
          <table class="table table-clean mb-0">
            <thead><tr><th>#</th><th>Due Date</th><th>Opening</th><th>EMI</th><th>Principal</th><th>Interest</th><th>Closing</th></tr></thead>
            <tbody id="calcBody"></tbody>
          </table>
        </div>
      </div>`;

    let lastRes = null;
    async function runCalc() {
      const p = Number($("#calcP", host).value);
      const r = Number($("#calcR", host).value);
      const n = Number($("#calcN", host).value);
      if (p <= 0 || r < 0 || n < 1 || n > 360) return toast("Enter valid Principal > 0, Rate 0–40%, Tenure 1–360.", "warning");
      try {
        lastRes = await Api.calculateEmi(p, r, n);
        const vals = host.querySelectorAll(".kpi-value");
        vals[0].textContent = inr(lastRes.monthlyEmi);
        vals[1].textContent = inr(lastRes.totalInterest);
        vals[2].textContent = inr(lastRes.totalRepayment);
        Charts.drawDonut($("#calcDonut", host), { Principal: lastRes.principal, Interest: lastRes.totalInterest });
        $("#calcBody", host).innerHTML = lastRes.schedule.map((row) => `
          <tr>
            <td>${row.installmentNo}</td><td>${fmtDate(row.dueDate)}</td>
            <td>${inr(row.openingBalance)}</td><td class="fw-bold">${inr(row.emiAmount)}</td>
            <td>${inr(row.principalComponent)}</td><td>${inr(row.interestComponent)}</td>
            <td>${inr(row.closingBalance)}</td>
          </tr>`).join("");
      } catch (err) { toast(err.message, "danger"); }
    }

    $("#calcGo", host).addEventListener("click", runCalc);
    $("#calcCsvBtn", host).addEventListener("click", () => {
      if (!lastRes) return;
      exportCsv("EMI_Schedule.csv", ["#", "Due Date", "Opening", "EMI", "Principal", "Interest", "Closing"],
        lastRes.schedule.map((r) => [r.installmentNo, r.dueDate, r.openingBalance, r.emiAmount, r.principalComponent, r.interestComponent, r.closingBalance]));
    });
    runCalc();
  }

  // ---------------- NOTIFICATIONS ----------------
  async function renderNotifications(host) {
    const list = await Api.notifications();
    host.innerHTML = `
      <div class="surface-card p-3">
        <div class="d-flex justify-content-between align-items-center mb-3 flex-wrap gap-2">
          <h5 class="fw-bold text-forest mb-0">In-App Notifications &amp; Due-Date Reminders</h5>
          <button class="btn btn-sm btn-forest" id="markAllReadBtn"><i class="bi bi-check2-all me-1"></i> Mark All Read</button>
        </div>
        <div class="table-responsive">
          <table class="table table-clean mb-0">
            <thead><tr><th>Read</th><th>Type</th><th>Title</th><th>Message</th><th>Email</th><th>Date</th><th></th></tr></thead>
            <tbody>
              ${list.length ? list.map((n) => `
                <tr>
                  <td>${statusBadge(n.read ? "YES" : "NO")}</td>
                  <td><span class="badge bg-light text-dark border">${esc(n.type)}</span></td>
                  <td class="fw-semibold">${esc(n.title)}</td>
                  <td>${esc(n.message)}</td>
                  <td>${statusBadge(n.emailSent ? "YES" : "NO")}</td>
                  <td class="small text-muted">${fmtDateTime(n.createdAt)}</td>
                  <td>${!n.read ? `<button class="btn btn-sm btn-outline-forest mark-one-btn" data-id="${n.id}">Read</button>` : ""}</td>
                </tr>`).join("") : `<tr><td colspan="7" class="text-center text-muted py-4">No notifications yet.</td></tr>`}
            </tbody>
          </table>
        </div>
      </div>`;

    $("#markAllReadBtn").addEventListener("click", async () => {
      await Api.markAllRead();
      toast("All notifications marked as read.");
      refreshUnreadCount();
      renderNotifications(host);
    });
    host.querySelectorAll(".mark-one-btn").forEach((b) => {
      b.addEventListener("click", async () => {
        await Api.markRead(b.getAttribute("data-id"));
        refreshUnreadCount();
        renderNotifications(host);
      });
    });
  }

  // ---------------- ADMIN DASHBOARD ----------------
  async function renderAdminDashboard(host) {
    const s = await Api.adminDashboard();
    host.innerHTML = `
      <div class="row g-3 mb-4">
        <div class="col-sm-6 col-xl-4">${kpiHtml("Registered Farmers", String(s.totalFarmers), "Verified farmer accounts", "bi-people-fill", "#1B4332")}</div>
        <div class="col-sm-6 col-xl-4">${kpiHtml("Pending Applications", String(s.pendingApplications), `${s.approvedApplications} approved • ${s.rejectedApplications} rejected`, "bi-hourglass-split", "#D49A1A")}</div>
        <div class="col-sm-6 col-xl-4">${kpiHtml("Active Loans", String(s.activeLoans), `${s.closedLoans} closed • ${s.overdueLoans} overdue`, "bi-bank2", "#075985")}</div>
        <div class="col-sm-6 col-xl-4">${kpiHtml("Total Disbursed", inrCompact(s.totalDisbursed), `Outstanding: ${inrCompact(s.totalOutstanding)}`, "bi-cash-coin", "#2D6A4F")}</div>
        <div class="col-sm-6 col-xl-4">${kpiHtml("Total Collected", inrCompact(s.totalCollected), "Verified EMI payments", "bi-check-circle-fill", "#40916C")}</div>
        <div class="col-sm-6 col-xl-4">${kpiHtml("Overdue Amount", inrCompact(s.overdueAmount), `${s.overdueEmis} overdue installments`, "bi-exclamation-triangle-fill", "#B91C1C")}</div>
      </div>

      <div class="row g-3">
        <div class="col-lg-5">
          <div class="surface-card p-4 h-100">
            <h5 class="fw-bold text-forest mb-3">Applications by Status</h5>
            <canvas id="adminStatusDonut" class="chart-canvas"></canvas>
          </div>
        </div>
        <div class="col-lg-7">
          <div class="surface-card p-4 h-100">
            <div class="d-flex justify-content-between align-items-center mb-3">
              <h5 class="fw-bold text-forest mb-0">Monthly Collections (Last 6 Months)</h5>
              <button class="btn btn-sm btn-forest" id="goPendingBtn">Review Pending Queue</button>
            </div>
            <canvas id="adminBarChart" class="chart-canvas"></canvas>
          </div>
        </div>
      </div>`;

    Charts.drawDonut($("#adminStatusDonut"), s.applicationsByStatus);
    Charts.drawBar($("#adminBarChart"), s.monthlyCollections);
    $("#goPendingBtn").addEventListener("click", () => navigate("APPLICATIONS"));
  }

  // ---------------- ADMIN FARMERS ----------------
  async function renderAdminFarmers(host, query = "") {
    const farmers = await Api.adminFarmers(query);
    host.innerHTML = `
      <div class="surface-card p-3">
        <div class="d-flex justify-content-between align-items-center mb-3 flex-wrap gap-2">
          <div class="input-group input-group-sm" style="max-width:340px;">
            <input type="search" id="farmerSearchInput" class="form-control" value="${esc(query)}" placeholder="Search name, email, phone, district…">
            <button class="btn btn-forest" id="farmerSearchBtn" type="button">Search</button>
          </div>
          <button class="btn btn-sm btn-outline-forest" id="farmersCsvBtn"><i class="bi bi-filetype-csv me-1"></i> Export CSV</button>
        </div>
        <div class="table-responsive">
          <table class="table table-clean mb-0">
            <thead><tr><th>ID</th><th>Name</th><th>Email</th><th>Phone</th><th>Village / District</th><th>Land (Ac)</th><th>Crop</th><th>Apps / Loans</th><th>Active</th><th></th></tr></thead>
            <tbody>
              ${farmers.map((f) => `
                <tr>
                  <td>${f.userId}</td><td class="fw-bold">${esc(f.fullName)}</td><td>${esc(f.email)}</td><td>${esc(f.phone)}</td>
                  <td>${esc(f.village || "—")}, ${esc(f.district || "—")}</td>
                  <td>${f.landAreaAcres ?? "—"}</td><td>${esc(f.primaryCrop || "—")}</td>
                  <td>${f.totalApplications} / ${f.activeLoans}</td>
                  <td>${statusBadge(f.active ? "YES" : "NO")}</td>
                  <td><button class="btn btn-sm btn-outline-forest view-farmer-btn" data-id="${f.userId}">Profile</button></td>
                </tr>`).join("")}
            </tbody>
          </table>
        </div>
      </div>`;

    $("#farmerSearchBtn").addEventListener("click", () => renderAdminFarmers(host, $("#farmerSearchInput").value));
    $("#farmerSearchInput").addEventListener("keydown", (e) => { if (e.key === "Enter") renderAdminFarmers(host, e.target.value); });
    $("#farmersCsvBtn").addEventListener("click", () => exportCsv("Farmers.csv",
      ["ID", "Name", "Email", "Phone", "Village", "District", "Land", "Crop"],
      farmers.map((f) => [f.userId, f.fullName, f.email, f.phone, f.village, f.district, f.landAreaAcres, f.primaryCrop])));
    host.querySelectorAll(".view-farmer-btn").forEach((b) => {
      b.addEventListener("click", async () => {
        const p = await Api.adminFarmerProfile(b.getAttribute("data-id"));
        openModal(`Farmer Profile — ${p.fullName}`, `
          <div class="row g-2 small">
            <div class="col-sm-6"><strong>Email:</strong> ${esc(p.email)}</div>
            <div class="col-sm-6"><strong>Phone:</strong> ${esc(p.phone)}</div>
            <div class="col-sm-6"><strong>Father's Name:</strong> ${esc(p.fatherName || "—")}</div>
            <div class="col-sm-6"><strong>Location:</strong> ${esc(p.village || "—")}, ${esc(p.district || "—")}, ${esc(p.state || "—")}</div>
            <div class="col-sm-6"><strong>Land Area:</strong> ${p.landAreaAcres ?? "—"} Acres</div>
            <div class="col-sm-6"><strong>Primary Crop:</strong> ${esc(p.primaryCrop || "—")}</div>
            <div class="col-sm-6"><strong>ID (Masked):</strong> ${esc(p.idType || "—")} / ${esc(p.idNumberMasked || "—")}</div>
            <div class="col-sm-6"><strong>Bank (Masked):</strong> ${esc(p.bankName || "—")} (${esc(p.bankAccountMasked || "—")})</div>
            <div class="col-sm-6"><strong>IFSC:</strong> ${esc(p.ifscCode || "—")}</div>
            <div class="col-sm-6"><strong>KCC No:</strong> ${esc(p.kccNumber || "—")}</div>
          </div>`);
      });
    });
  }

  // ---------------- ADMIN APPLICATIONS ----------------
  async function renderAdminApplications(host, statusFilter = "PENDING") {
    const apps = await Api.adminApplications(statusFilter);
    host.innerHTML = `
      <div class="surface-card p-3">
        <div class="d-flex justify-content-between align-items-center mb-3 flex-wrap gap-2">
          <input type="search" id="adminAppSearch" class="form-control form-control-sm" style="max-width:280px;" placeholder="Search app no, farmer…">
          <div class="d-flex align-items-center gap-2">
            <label class="small fw-bold">Status:</label>
            <select id="adminAppFilter" class="form-select form-select-sm" style="width:150px;">
              ${["PENDING", "ALL", "APPROVED", "REJECTED"].map((s) => `<option value="${s}" ${s === statusFilter ? "selected" : ""}>${s}</option>`).join("")}
            </select>
          </div>
        </div>
        <div class="table-responsive">
          <table class="table table-clean mb-0" id="adminAppsTable">
            <thead><tr><th>App No</th><th>Farmer</th><th>Type</th><th>Requested</th><th>Tenure</th><th>Docs</th><th>Status</th><th>Actions</th></tr></thead>
            <tbody>
              ${apps.length ? apps.map((a) => `
                <tr>
                  <td class="fw-bold">${esc(a.applicationNo)}</td>
                  <td>${esc(a.farmerName)}<div class="small text-muted">${esc(a.farmerPhone)}</div></td>
                  <td>${esc(loanTypeLabel(a.loanType))}</td>
                  <td>${inr(a.requestedAmount)}</td>
                  <td>${a.tenureMonths} mo @ ${a.interestRate}%</td>
                  <td>${a.documentCount}</td>
                  <td>${statusBadge(a.status)}</td>
                  <td class="text-nowrap">
                    <button class="btn btn-sm btn-outline-forest app-view-btn" data-id="${a.id}">Details</button>
                    ${a.status === "PENDING" || a.status === "UNDER_REVIEW" ? `
                      <button class="btn btn-sm btn-forest app-approve-btn" data-app='${JSON.stringify({ id: a.id, no: a.applicationNo, amt: a.requestedAmount, rate: a.interestRate, farmer: a.farmerName })}'>Approve</button>
                      <button class="btn btn-sm btn-danger app-reject-btn" data-app='${JSON.stringify({ id: a.id, no: a.applicationNo, farmer: a.farmerName })}'>Reject</button>
                    ` : ""}
                  </td>
                </tr>`).join("") : `<tr><td colspan="8" class="text-center text-muted py-4">No applications found.</td></tr>`}
            </tbody>
          </table>
        </div>
      </div>`;

    $("#adminAppFilter").addEventListener("change", (e) => renderAdminApplications(host, e.target.value));
    $("#adminAppSearch").addEventListener("input", (e) => filterTable("#adminAppsTable", e.target.value));
    host.querySelectorAll(".app-view-btn").forEach((b) => b.addEventListener("click", () => openAppDetailsModal(b.getAttribute("data-id"), false)));

    host.querySelectorAll(".app-approve-btn").forEach((b) => {
      b.addEventListener("click", () => {
        const a = JSON.parse(b.getAttribute("data-app"));
        openModal(`Approve ${a.no}`, `
          <p class="small text-muted">Farmer: <strong>${esc(a.farmer)}</strong></p>
          <div class="mb-2"><label class="form-label small fw-bold">Sanctioned Amount (₹)</label><input type="number" id="decAmt" class="form-control" value="${a.amt}"></div>
          <div class="mb-2"><label class="form-label small fw-bold">Interest Rate (% p.a.)</label><input type="number" step="0.01" id="decRate" class="form-control" value="${a.rate}"></div>
          <div class="mb-2"><label class="form-label small fw-bold">Approval Remarks *</label><textarea id="decRemarks" class="form-control" rows="3" placeholder="Approved after KYC and land verification"></textarea></div>`,
          `<button class="btn btn-forest" id="confirmApproveBtn">Confirm Approval &amp; Generate EMIs</button><button class="btn btn-outline-secondary" data-bs-dismiss="modal">Cancel</button>`);
        $("#confirmApproveBtn").addEventListener("click", async () => {
          const remarks = $("#decRemarks").value.trim();
          if (!remarks) return toast("Please enter remarks.", "warning");
          try {
            const loan = await Api.approveApplication(a.id, {
              sanctionedAmount: Number($("#decAmt").value),
              interestRate: Number($("#decRate").value),
              remarks
            });
            appModal.hide();
            toast(`Approved! Loan Account ${loan.loanAccountNo} & EMI schedule created.`);
            renderAdminApplications(host, statusFilter);
          } catch (err) { toast(err.message, "danger"); }
        });
      });
    });

    host.querySelectorAll(".app-reject-btn").forEach((b) => {
      b.addEventListener("click", () => {
        const a = JSON.parse(b.getAttribute("data-app"));
        openModal(`Reject ${a.no}`, `
          <p class="small text-muted">Farmer: <strong>${esc(a.farmer)}</strong></p>
          <div class="mb-2"><label class="form-label small fw-bold">Rejection Reason / Remarks *</label><textarea id="rejRemarks" class="form-control" rows="3" placeholder="Enter clear reason for rejection"></textarea></div>`,
          `<button class="btn btn-danger" id="confirmRejectBtn">Confirm Rejection</button><button class="btn btn-outline-secondary" data-bs-dismiss="modal">Cancel</button>`);
        $("#confirmRejectBtn").addEventListener("click", async () => {
          const remarks = $("#rejRemarks").value.trim();
          if (!remarks) return toast("Please enter rejection remarks.", "warning");
          try {
            await Api.rejectApplication(a.id, { remarks });
            appModal.hide();
            toast(`Application ${a.no} rejected.`);
            renderAdminApplications(host, statusFilter);
          } catch (err) { toast(err.message, "danger"); }
        });
      });
    });
  }

  // ---------------- ADMIN LOANS ----------------
  async function renderAdminLoans(host) {
    const loans = await Api.adminLoans();
    host.innerHTML = `
      <div class="surface-card p-3 mb-3">
        <div class="d-flex justify-content-between align-items-center mb-2 flex-wrap gap-2">
          <input type="search" id="adminLoanSearch" class="form-control form-control-sm" style="max-width:280px;" placeholder="Search loan account or farmer…">
          <button class="btn btn-sm btn-outline-forest" id="adminLoanCsv"><i class="bi bi-filetype-csv me-1"></i> Export CSV</button>
        </div>
        <div class="table-responsive">
          <table class="table table-clean mb-0" id="adminLoansTable">
            <thead><tr><th>Loan Account</th><th>Farmer</th><th>Type</th><th>Principal</th><th>EMI</th><th>Paid</th><th>Outstanding</th><th>Status</th></tr></thead>
            <tbody>
              ${loans.map((l) => `
                <tr class="clickable" data-loan-id="${l.id}">
                  <td class="fw-bold text-forest">${esc(l.loanAccountNo)}</td>
                  <td>${esc(l.farmerName)}</td>
                  <td>${esc(loanTypeLabel(l.loanType))}</td>
                  <td>${inr(l.principalAmount)}</td>
                  <td>${inr(l.monthlyEmi)}</td>
                  <td class="text-success fw-semibold">${inr(l.totalPaid)}</td>
                  <td class="fw-semibold">${inr(l.outstandingBalance)}</td>
                  <td>${statusBadge(l.status)}</td>
                </tr>`).join("")}
            </tbody>
          </table>
        </div>
      </div>
      <div class="surface-card p-3">
        <h6 class="fw-bold text-forest mb-2">EMI Schedule for Selected Loan</h6>
        <div id="adminEmiWrap" class="table-responsive"><div class="text-muted small py-2">Select a loan above.</div></div>
      </div>`;

    async function loadSchedule(loanId) {
      const emis = await Api.emiSchedule(loanId);
      $("#adminEmiWrap").innerHTML = `
        <table class="table table-clean mb-0">
          <thead><tr><th>#</th><th>Due Date</th><th>EMI</th><th>Principal</th><th>Interest</th><th>Late Fee</th><th>Total</th><th>Status</th><th>Actions</th></tr></thead>
          <tbody>
            ${emis.map((e) => `
              <tr>
                <td>${e.installmentNo}</td><td>${fmtDate(e.dueDate)}</td>
                <td>${inr(e.emiAmount)}</td><td>${inr(e.principalComponent)}</td>
                <td>${inr(e.interestComponent)}</td><td>${inr(e.lateFee)}</td>
                <td class="fw-bold">${inr(e.totalPayable)}</td>
                <td>${statusBadge(e.status)}</td>
                <td class="text-nowrap">
                  ${e.status !== "PAID" ? `
                    <button class="btn btn-sm btn-forest rec-pay-btn" data-emi='${JSON.stringify({ id: e.id, no: e.installmentNo, amt: e.totalPayable })}'>Record Payment</button>
                    <button class="btn btn-sm btn-outline-forest send-rem-btn" data-id="${e.id}">Remind</button>
                  ` : `<span class="small text-muted">${fmtDate(e.paidAt)}</span>`}
                </td>
              </tr>`).join("")}
          </tbody>
        </table>`;

      $("#adminEmiWrap").querySelectorAll(".rec-pay-btn").forEach((b) => {
        b.addEventListener("click", () => {
          const emi = JSON.parse(b.getAttribute("data-emi"));
          openModal(`Record Verified Payment — EMI #${emi.no}`, `
            <p class="small text-muted">Amount: <strong>${inr(emi.amt)}</strong></p>
            <div class="mb-2"><label class="form-label small fw-bold">Method</label>
              <select id="manMethod" class="form-select"><option>UPI</option><option>NEFT</option><option>CASH</option><option>CHEQUE</option></select>
            </div>
            <div class="mb-2"><label class="form-label small fw-bold">Unique Reference / Receipt *</label><input id="manRef" class="form-control" placeholder="e.g. UPI-99887766"></div>
            <div class="mb-2"><label class="form-label small fw-bold">Verification Note</label><input id="manNote" class="form-control" value="Verified branch collection"></div>`,
            `<button class="btn btn-forest" id="confirmManPay">Save Verified Payment</button><button class="btn btn-outline-secondary" data-bs-dismiss="modal">Cancel</button>`);
          $("#confirmManPay").addEventListener("click", async () => {
            const ref = $("#manRef").value.trim();
            if (ref.length < 4) return toast("Reference must be at least 4 characters.", "warning");
            try {
              const p = await Api.recordManualPayment({
                emiScheduleId: emi.id,
                paymentMethod: $("#manMethod").value,
                externalReference: ref,
                verificationNote: $("#manNote").value.trim()
              });
              appModal.hide();
              toast(`Payment verified! Receipt: ${p.receiptNo}`);
              renderAdminLoans(host);
            } catch (err) { toast(err.message, "danger"); }
          });
        });
      });

      $("#adminEmiWrap").querySelectorAll(".send-rem-btn").forEach((b) => {
        b.addEventListener("click", async () => {
          try {
            await Api.sendReminder(b.getAttribute("data-id"));
            toast("Reminder sent to farmer!");
          } catch (err) { toast(err.message, "danger"); }
        });
      });
    }

    host.querySelectorAll("#adminLoansTable tbody tr[data-loan-id]").forEach((tr) => {
      tr.addEventListener("click", () => {
        host.querySelectorAll("#adminLoansTable tbody tr").forEach((r) => r.classList.remove("row-selected"));
        tr.classList.add("row-selected");
        loadSchedule(tr.getAttribute("data-loan-id"));
      });
    });
    if (loans.length) {
      host.querySelector("#adminLoansTable tbody tr[data-loan-id]").classList.add("row-selected");
      loadSchedule(loans[0].id);
    }
    $("#adminLoanSearch").addEventListener("input", (e) => filterTable("#adminLoansTable", e.target.value));
    $("#adminLoanCsv").addEventListener("click", () => exportCsv("All_Loans.csv",
      ["Loan Account", "Farmer", "Type", "Principal", "EMI", "Paid", "Outstanding", "Status"],
      loans.map((l) => [l.loanAccountNo, l.farmerName, l.loanType, l.principalAmount, l.monthlyEmi, l.totalPaid, l.outstandingBalance, l.status])));
  }

  // ---------------- ADMIN PAYMENTS, OVERDUE, REPORTS, SETTINGS ----------------
  async function renderAdminPayments(host) {
    const payments = await Api.adminPayments();
    renderPaymentsTable(host, payments, "All_Payments.csv");
  }

  async function renderAdminOverdue(host) {
    const list = await Api.overdueEmis();
    host.innerHTML = `
      <div class="surface-card p-3">
        <div class="d-flex justify-content-between align-items-center mb-3 flex-wrap gap-2">
          <h5 class="fw-bold text-forest mb-0">Overdue EMIs (${list.length})</h5>
          <button class="btn btn-sm btn-warning fw-bold" id="runRemNowBtn"><i class="bi bi-bell me-1"></i> Run Reminder Check Now</button>
        </div>
        <div class="table-responsive">
          <table class="table table-clean mb-0">
            <thead><tr><th>Loan Account</th><th>Farmer</th><th>Phone</th><th>EMI #</th><th>Due Date</th><th>Overdue</th><th>Total Due</th><th>Status</th><th></th></tr></thead>
            <tbody>
              ${list.length ? list.map((e) => `
                <tr>
                  <td class="fw-bold">${esc(e.loanAccountNo)}</td><td>${esc(e.farmerName)}</td><td>${esc(e.farmerPhone)}</td>
                  <td>#${e.installmentNo}</td><td>${fmtDate(e.dueDate)}</td><td>${e.daysOverdue} days</td>
                  <td class="fw-bold text-danger">${inr(e.totalPayable)}</td><td>${statusBadge(e.status)}</td>
                  <td><button class="btn btn-sm btn-outline-forest rem-ov-btn" data-id="${e.id}">Send Reminder</button></td>
                </tr>`).join("") : `<tr><td colspan="9" class="text-center text-success py-4 fw-semibold">No overdue EMIs!</td></tr>`}
            </tbody>
          </table>
        </div>
      </div>`;

    $("#runRemNowBtn").addEventListener("click", async () => {
      const r = await Api.runReminders();
      toast(`Scan complete: ${r.markedOverdueCount} marked overdue, ${r.dueSoonRemindersSent} due-soon, ${r.overdueRemindersSent} overdue alerts.`);
      renderAdminOverdue(host);
    });
    host.querySelectorAll(".rem-ov-btn").forEach((b) => {
      b.addEventListener("click", async () => {
        await Api.sendReminder(b.getAttribute("data-id"));
        toast("Reminder dispatched!");
      });
    });
  }

  async function renderAdminReports(host) {
    const r = await Api.portfolioReport();
    const s = r.summary;
    host.innerHTML = `
      <div class="row g-3 mb-3">
        <div class="col-sm-6 col-xl-3">${kpiHtml("Total Disbursed", inrCompact(s.totalDisbursed), `${s.activeLoans} active loans`, "bi-bank2", "#1B4332")}</div>
        <div class="col-sm-6 col-xl-3">${kpiHtml("Total Collected", inrCompact(s.totalCollected), "Verified payments", "bi-check-circle-fill", "#2D6A4F")}</div>
        <div class="col-sm-6 col-xl-3">${kpiHtml("Outstanding", inrCompact(s.totalOutstanding), `${s.closedLoans} closed loans`, "bi-wallet2", "#D49A1A")}</div>
        <div class="col-sm-6 col-xl-3">${kpiHtml("Overdue Amount", inrCompact(s.overdueAmount), `${s.overdueEmis} overdue EMIs`, "bi-exclamation-triangle-fill", "#B91C1C")}</div>
      </div>
      <div class="surface-card p-3">
        <div class="d-flex justify-content-between align-items-center mb-3 flex-wrap gap-2">
          <h5 class="fw-bold text-forest mb-0">Loan Portfolio Report</h5>
          <div class="d-flex gap-2">
            <button class="btn btn-sm btn-outline-forest" id="repCsvBtn"><i class="bi bi-filetype-csv me-1"></i> Export CSV</button>
            <button class="btn btn-sm btn-forest" onclick="window.print()"><i class="bi bi-printer me-1"></i> Print</button>
          </div>
        </div>
        <div id="printableArea" class="table-responsive">
          <table class="table table-clean mb-0">
            <thead><tr><th>Loan Account</th><th>Farmer</th><th>Type</th><th>Principal</th><th>Paid</th><th>Outstanding</th><th>Maturity</th><th>Status</th></tr></thead>
            <tbody>
              ${r.loans.map((l) => `
                <tr>
                  <td class="fw-bold">${esc(l.loanAccountNo)}</td><td>${esc(l.farmerName)}</td><td>${esc(loanTypeLabel(l.loanType))}</td>
                  <td>${inr(l.principalAmount)}</td><td>${inr(l.totalPaid)}</td><td>${inr(l.outstandingBalance)}</td>
                  <td>${fmtDate(l.maturityDate)}</td><td>${statusBadge(l.status)}</td>
                </tr>`).join("")}
            </tbody>
          </table>
        </div>
      </div>`;

    $("#repCsvBtn").addEventListener("click", () => exportCsv("Portfolio_Report.csv",
      ["Loan Account", "Farmer", "Type", "Principal", "Paid", "Outstanding", "Maturity", "Status"],
      r.loans.map((l) => [l.loanAccountNo, l.farmerName, l.loanType, l.principalAmount, l.totalPaid, l.outstandingBalance, l.maturityDate, l.status])));
  }

  async function renderAdminSettings(host) {
    const [settings, logs] = await Promise.all([Api.getSettings(), Api.auditLogs()]);
    host.innerHTML = `
      <form id="settingsForm" class="surface-card p-4 mb-3">
        <div class="d-flex justify-content-between align-items-center mb-3 flex-wrap gap-2">
          <h5 class="fw-bold text-forest mb-0">Reminder Schedule &amp; Policy Settings</h5>
          <div class="d-flex gap-2">
            <button type="button" class="btn btn-sm btn-warning fw-bold" id="setRunNowBtn">Run Reminders Now</button>
            <button type="submit" class="btn btn-sm btn-forest px-3">Save Settings</button>
          </div>
        </div>
        <div class="row g-3">
          <div class="col-md-6 form-check ms-2">
            <input class="form-check-input" type="checkbox" id="setRemEnabled" ${settings["reminders.enabled"] === "true" ? "checked" : ""}>
            <label class="form-check-label fw-semibold" for="setRemEnabled">Enable automated EMI reminders</label>
          </div>
          <div class="col-md-5 form-check ms-2">
            <input class="form-check-input" type="checkbox" id="setEmailEnabled" ${settings["reminders.email_enabled"] === "true" ? "checked" : ""}>
            <label class="form-check-label fw-semibold" for="setEmailEnabled">Enable SMTP email reminders</label>
          </div>
          <div class="col-md-4"><label class="form-label small fw-bold">Days Before Due</label><input type="number" id="setDays" class="form-control" value="${esc(settings["reminders.days_before_due"] || "3")}"></div>
          <div class="col-md-4"><label class="form-label small fw-bold">Late Fee (% monthly)</label><input type="text" id="setLate" class="form-control" value="${esc(settings["loans.late_fee_percent_monthly"] || "1.0")}"></div>
          <div class="col-md-4"><label class="form-label small fw-bold">Cron Schedule</label><input type="text" id="setCron" class="form-control" value="${esc(settings["reminders.cron"] || "0 0 8 * * *")}"></div>
        </div>
      </form>

      <div class="surface-card p-3">
        <div class="d-flex justify-content-between align-items-center mb-2">
          <h6 class="fw-bold text-forest mb-0">Security &amp; Activity Audit Logs</h6>
          <input type="search" id="auditSearch" class="form-control form-control-sm" style="max-width:260px;" placeholder="Filter audit logs…">
        </div>
        <div class="table-responsive" style="max-height:360px;">
          <table class="table table-clean mb-0" id="auditTable">
            <thead><tr><th>Time</th><th>Actor</th><th>Action</th><th>Entity</th><th>Details</th></tr></thead>
            <tbody>
              ${logs.map((a) => `
                <tr>
                  <td class="small text-muted text-nowrap">${fmtDateTime(a.createdAt)}</td>
                  <td>${esc(a.actorEmail || "—")}</td>
                  <td><span class="badge bg-light text-dark border">${esc(a.action)}</span></td>
                  <td>${esc(a.entityType)}${a.entityId ? ` #${a.entityId}` : ""}</td>
                  <td class="small">${esc(a.details)}</td>
                </tr>`).join("")}
            </tbody>
          </table>
        </div>
      </div>`;

    $("#settingsForm").addEventListener("submit", async (e) => {
      e.preventDefault();
      await Api.saveSettings({
        "reminders.enabled": String($("#setRemEnabled").checked),
        "reminders.email_enabled": String($("#setEmailEnabled").checked),
        "reminders.days_before_due": $("#setDays").value,
        "loans.late_fee_percent_monthly": $("#setLate").value,
        "reminders.cron": $("#setCron").value
      });
      toast("Settings saved!");
    });
    $("#setRunNowBtn").addEventListener("click", async () => {
      const r = await Api.runReminders();
      toast(`Reminders run: overdue=${r.markedOverdueCount}, dueSoon=${r.dueSoonRemindersSent}`);
    });
    $("#auditSearch").addEventListener("input", (e) => filterTable("#auditTable", e.target.value));
  }

  function filterTable(selector, query) {
    const q = (query || "").trim().toLowerCase();
    document.querySelectorAll(`${selector} tbody tr`).forEach((tr) => {
      tr.style.display = !q || tr.textContent.toLowerCase().includes(q) ? "" : "none";
    });
  }

  // ---------------- BOOTSTRAP ----------------
  document.addEventListener("DOMContentLoaded", () => {
    appModal = new bootstrap.Modal($("#appModal"));
    calcModal = new bootstrap.Modal($("#calcModal"));

    applyTranslations();
    checkHealth();

    $("#tabLogin").addEventListener("click", () => switchAuthTab("login"));
    $("#tabRegister").addEventListener("click", () => switchAuthTab("register"));
    $("#toggleLoginPwd").addEventListener("click", () => {
      const inp = $("#loginPassword");
      inp.type = inp.type === "password" ? "text" : "password";
    });

    $("#fillFarmerDemo").addEventListener("click", () => {
      switchAuthTab("login");
      $("#loginEmail").value = "farmer@krishisetu.in";
      $("#loginPassword").focus();
    });
    $("#fillAdminDemo").addEventListener("click", () => {
      switchAuthTab("login");
      $("#loginEmail").value = "admin@krishisetu.in";
      $("#loginPassword").focus();
    });

    $("#loginForm").addEventListener("submit", async (e) => {
      e.preventDefault();
      hideAuthAlert();
      const email = $("#loginEmail").value.trim();
      const password = $("#loginPassword").value;
      if (!email || !password) return showAuthAlert("Please enter both email and password.", "warning");
      const btn = $("#loginSubmitBtn");
      btn.disabled = true;
      try {
        const res = await Api.login(email, password);
        Api.setSession(res.token, res.user);
        enterApp(res.user);
      } catch (err) {
        showAuthAlert(err.message);
      } finally { btn.disabled = false; }
    });

    $("#registerForm").addEventListener("submit", async (e) => {
      e.preventDefault();
      hideAuthAlert();
      const p1 = $("#regPassword").value;
      const p2 = $("#regConfirm").value;
      if (p1 !== p2) return showAuthAlert("Passwords do not match.", "warning");
      const btn = $("#regSubmitBtn");
      btn.disabled = true;
      try {
        const res = await Api.register({
          fullName: $("#regName").value.trim(),
          phone: $("#regPhone").value.trim(),
          email: $("#regEmail").value.trim(),
          village: $("#regVillage").value.trim(),
          district: $("#regDistrict").value.trim(),
          state: $("#regState").value.trim(),
          password: p1,
          languagePref: lang
        });
        Api.setSession(res.token, res.user);
        toast("Welcome to KrishiSetu!");
        enterApp(res.user);
      } catch (err) {
        showAuthAlert(err.message);
      } finally { btn.disabled = false; }
    });

    $("#authCalcBtn").addEventListener("click", () => {
      renderEmiCalculator($("#calcModalBody"));
      calcModal.show();
    });

    document.querySelectorAll(".lang-toggle-btn").forEach((b) => {
      b.addEventListener("click", async () => {
        lang = lang === "en" ? "hi" : "en";
        localStorage.setItem("krishisetu_lang", lang);
        applyTranslations();
        if (Api.getToken()) {
          try { await Api.updateLanguage(lang); } catch { /* ignore */ }
        }
      });
    });

    $("#logoutBtn").addEventListener("click", logout);
    $("#topBellBtn").addEventListener("click", () => navigate("NOTIFICATIONS"));
    $("#openSidebarBtn").addEventListener("click", () => {
      $("#sidebar").classList.add("open");
      $("#sidebarBackdrop").classList.add("show");
    });
    $("#closeSidebarBtn").addEventListener("click", closeMobileSidebar);
    $("#sidebarBackdrop").addEventListener("click", closeMobileSidebar);

    const existing = Api.getUser();
    if (Api.getToken() && existing) {
      enterApp(existing);
    }
  });
})();
