package com.krishisetu.desktop.ui;

import com.krishisetu.desktop.api.ApiClient;
import com.krishisetu.desktop.i18n.I18n;
import com.krishisetu.desktop.model.ApiModels.AuthResponse;
import com.krishisetu.desktop.state.SessionManager;
import com.krishisetu.desktop.ui.admin.*;
import com.krishisetu.desktop.ui.auth.LoginPanel;
import com.krishisetu.desktop.ui.auth.RegisterPanel;
import com.krishisetu.desktop.ui.common.EmiCalculatorPanel;
import com.krishisetu.desktop.ui.common.NotificationsPanel;
import com.krishisetu.desktop.ui.components.StyledButton;
import com.krishisetu.desktop.ui.farmer.*;
import com.krishisetu.desktop.ui.theme.Icons;
import com.krishisetu.desktop.ui.theme.Theme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;

public class MainFrame extends JFrame {

    private final JPanel rootCardHost = new JPanel(new CardLayout());
    private JPanel shellPanel;
    private JPanel contentArea;
    private CardLayout contentCards;
    private final Map<String, JButton> navButtons = new LinkedHashMap<>();
    private JButton bellBtn;
    private String activeRoute = "DASHBOARD";

    public MainFrame() {
        super("KrishiSetu — Farmer Loan Management System");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1280, 800);
        setMinimumSize(new Dimension(1060, 680));
        setLocationRelativeTo(null);

        LoginPanel loginPanel = new LoginPanel(
                this::onAuthenticated,
                () -> showAuthCard("REGISTER"),
                () -> showStandaloneCalc()
        );
        RegisterPanel registerPanel = new RegisterPanel(
                this::onAuthenticated,
                () -> showAuthCard("LOGIN")
        );

        rootCardHost.add(loginPanel, "LOGIN");
        rootCardHost.add(registerPanel, "REGISTER");
        setContentPane(rootCardHost);

        I18n.addListener(() -> {
            if (SessionManager.isLoggedIn()) {
                buildAuthenticatedShell();
                navigate(activeRoute);
            }
        });

        showAuthCard("LOGIN");
    }

    private void showAuthCard(String name) {
        ((CardLayout) rootCardHost.getLayout()).show(rootCardHost, name);
    }

    private void showStandaloneCalc() {
        JDialog dlg = new JDialog(this, I18n.t("emi.title"), true);
        dlg.setSize(980, 680);
        dlg.setLocationRelativeTo(this);
        dlg.setContentPane(new EmiCalculatorPanel());
        dlg.setVisible(true);
    }

    private void onAuthenticated(AuthResponse res) {
        buildAuthenticatedShell();
        rootCardHost.add(shellPanel, "APP");
        showAuthCard("APP");
        navigate("DASHBOARD");
        refreshUnreadBadge();
    }

    private void buildAuthenticatedShell() {
        if (shellPanel != null) {
            rootCardHost.remove(shellPanel);
        }
        shellPanel = new JPanel(new BorderLayout());
        navButtons.clear();

        // Sidebar
        JPanel sidebar = new JPanel(new BorderLayout());
        sidebar.setBackground(Theme.FOREST_DARK);
        sidebar.setPreferredSize(new Dimension(245, 800));

        // Brand Header
        JPanel brandBox = new JPanel(new BorderLayout(10, 0));
        brandBox.setOpaque(false);
        brandBox.setBorder(new EmptyBorder(22, 18, 22, 16));
        brandBox.add(new JLabel(Icons.leafLogo(34, Theme.MINT)), BorderLayout.WEST);
        JPanel bt = new JPanel(new GridLayout(2, 1));
        bt.setOpaque(false);
        JLabel brandName = new JLabel(I18n.t("app.brand"));
        brandName.setFont(Theme.font(Font.BOLD, 20));
        brandName.setForeground(Theme.WHITE);
        JLabel roleLbl = new JLabel(SessionManager.isAdmin() ? "ADMIN PORTAL" : "FARMER PORTAL");
        roleLbl.setFont(Theme.font(Font.BOLD, 10));
        roleLbl.setForeground(Theme.MINT);
        bt.add(brandName);
        bt.add(roleLbl);
        brandBox.add(bt, BorderLayout.CENTER);
        sidebar.add(brandBox, BorderLayout.NORTH);

        // Nav list
        JPanel navList = new JPanel();
        navList.setOpaque(false);
        navList.setLayout(new BoxLayout(navList, BoxLayout.Y_AXIS));
        navList.setBorder(new EmptyBorder(6, 10, 10, 10));

        contentCards = new CardLayout();
        contentArea = new JPanel(contentCards);
        contentArea.setBackground(Theme.CREAM);

        if (SessionManager.isAdmin()) {
            addRoute(navList, "DASHBOARD", I18n.t("nav.dashboard"), "dashboard", new AdminDashboardPanel(this::navigate));
            addRoute(navList, "FARMERS", I18n.t("nav.farmers"), "farmers", new AdminFarmersPanel());
            addRoute(navList, "APPLICATIONS", I18n.t("nav.applications"), "applications", new AdminApplicationsPanel());
            addRoute(navList, "ALL_LOANS", I18n.t("nav.all_loans"), "loans", new AdminLoansPanel());
            addRoute(navList, "ALL_PAYMENTS", I18n.t("nav.all_payments"), "payments", new AdminPaymentsPanel());
            addRoute(navList, "OVERDUE", I18n.t("nav.overdue"), "overdue", new AdminOverduePanel());
            addRoute(navList, "EMI_CALC", I18n.t("nav.emi_calc"), "calc", new EmiCalculatorPanel());
            addRoute(navList, "REPORTS", I18n.t("nav.reports"), "reports", new AdminReportsPanel());
            addRoute(navList, "NOTIFICATIONS", I18n.t("nav.notifications"), "bell", new NotificationsPanel(this::refreshUnreadBadge));
            addRoute(navList, "SETTINGS", I18n.t("nav.settings"), "settings", new AdminSettingsPanel());
        } else {
            addRoute(navList, "DASHBOARD", I18n.t("nav.dashboard"), "dashboard", new FarmerDashboardPanel(this::navigate));
            addRoute(navList, "PROFILE", I18n.t("nav.profile"), "profile", new FarmerProfilePanel());
            addRoute(navList, "APPLY_LOAN", I18n.t("nav.apply_loan"), "apply", new ApplyLoanPanel(() -> navigate("MY_LOANS")));
            addRoute(navList, "MY_LOANS", I18n.t("nav.my_loans"), "loans", new FarmerLoansPanel());
            addRoute(navList, "PAYMENTS", I18n.t("nav.payments"), "payments", new FarmerPaymentsPanel());
            addRoute(navList, "EMI_CALC", I18n.t("nav.emi_calc"), "calc", new EmiCalculatorPanel());
            addRoute(navList, "NOTIFICATIONS", I18n.t("nav.notifications"), "bell", new NotificationsPanel(this::refreshUnreadBadge));
        }

        sidebar.add(navList, BorderLayout.CENTER);

        // Logout footer
        JPanel sideFoot = new JPanel(new BorderLayout());
        sideFoot.setOpaque(false);
        sideFoot.setBorder(new EmptyBorder(12, 12, 18, 12));
        StyledButton logoutBtn = new StyledButton(I18n.t("common.logout"), StyledButton.Variant.DANGER);
        logoutBtn.addActionListener(e -> {
            SessionManager.clear();
            showAuthCard("LOGIN");
        });
        sideFoot.add(logoutBtn, BorderLayout.CENTER);
        sidebar.add(sideFoot, BorderLayout.SOUTH);

        // Top Header Bar
        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(Theme.WHITE);
        topBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.BORDER),
                new EmptyBorder(10, 22, 10, 22)
        ));

        var user = SessionManager.getCurrentUser();
        JLabel userChip = new JLabel(
                (user != null ? user.fullName() : "") + "  (" + (user != null ? user.role() : "") + ")");
        userChip.setFont(Theme.bodyBold());
        userChip.setForeground(Theme.FOREST);

        JPanel rightControls = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        rightControls.setOpaque(false);

        bellBtn = new StyledButton(I18n.t("nav.notifications"), StyledButton.Variant.GHOST);
        bellBtn.setIcon(Icons.navIcon("bell", 16, Theme.FOREST));
        bellBtn.addActionListener(e -> navigate("NOTIFICATIONS"));

        StyledButton langBtn = new StyledButton(I18n.t("lang.toggle"), StyledButton.Variant.SECONDARY);
        langBtn.addActionListener(e -> {
            I18n.toggleLanguage();
            try { ApiClient.updateLanguage(I18n.getLanguage()); } catch (Exception ignored) {}
        });

        rightControls.add(bellBtn);
        rightControls.add(langBtn);
        topBar.add(userChip, BorderLayout.WEST);
        topBar.add(rightControls, BorderLayout.EAST);

        JPanel main = new JPanel(new BorderLayout());
        main.add(topBar, BorderLayout.NORTH);
        main.add(contentArea, BorderLayout.CENTER);

        shellPanel.add(sidebar, BorderLayout.WEST);
        shellPanel.add(main, BorderLayout.CENTER);
    }

    private void addRoute(JPanel navList, String key, String label, String iconKind, JPanel panel) {
        contentArea.add(panel, key);
        JButton btn = new JButton("  " + label, Icons.navIcon(iconKind, 17, Theme.SAGE));
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setFont(Theme.bodyBold());
        btn.setForeground(new Color(220, 238, 226));
        btn.setBackground(Theme.FOREST_DARK);
        btn.setOpaque(true);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setBorder(new EmptyBorder(12, 14, 12, 12));
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        btn.setAlignmentX(Component.LEFT_ALIGNMENT);
        btn.addActionListener(e -> navigate(key));
        navButtons.put(key, btn);
        navList.add(btn);
        navList.add(Box.createVerticalStrut(4));
    }

    public void navigate(String key) {
        if (!navButtons.containsKey(key)) key = "DASHBOARD";
        activeRoute = key;
        contentCards.show(contentArea, key);
        for (Map.Entry<String, JButton> e : navButtons.entrySet()) {
            boolean active = e.getKey().equals(key);
            e.getValue().setBackground(active ? Theme.EMERALD : Theme.FOREST_DARK);
            e.getValue().setForeground(active ? Theme.WHITE : new Color(216, 236, 224));
        }
        refreshUnreadBadge();
    }

    private void refreshUnreadBadge() {
        if (!SessionManager.isLoggedIn() || bellBtn == null) return;
        new SwingWorker<Long, Void>() {
            @Override protected Long doInBackground() {
                try { return ApiClient.getUnreadCount().unreadCount(); }
                catch (Exception e) { return 0L; }
            }
            @Override protected void done() {
                try {
                    long count = get();
                    bellBtn.setText(count > 0 ? I18n.t("nav.notifications") + " (" + count + ")" : I18n.t("nav.notifications"));
                } catch (Exception ignored) {}
            }
        }.execute();
    }
}
