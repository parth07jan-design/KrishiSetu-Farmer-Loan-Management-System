package com.krishisetu.desktop.ui.auth;

import com.krishisetu.desktop.api.ApiClient;
import com.krishisetu.desktop.i18n.I18n;
import com.krishisetu.desktop.model.ApiModels.AuthResponse;
import com.krishisetu.desktop.state.SessionManager;
import com.krishisetu.desktop.ui.components.FormFieldBuilder;
import com.krishisetu.desktop.ui.components.RoundedPanel;
import com.krishisetu.desktop.ui.components.StyledButton;
import com.krishisetu.desktop.ui.components.ToastBanner;
import com.krishisetu.desktop.ui.theme.Icons;
import com.krishisetu.desktop.ui.theme.Theme;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

public class RegisterPanel extends JPanel {

    private final Consumer<AuthResponse> onSuccess;
    private final Runnable onBackToLogin;
    private final ToastBanner banner = new ToastBanner();
    private final JTextField nameField = new JTextField();
    private final JTextField emailField = new JTextField();
    private final JTextField phoneField = new JTextField();
    private final JTextField villageField = new JTextField();
    private final JTextField districtField = new JTextField();
    private final JTextField stateField = new JTextField();
    private final JPasswordField passField = new JPasswordField();
    private final JPasswordField confirmField = new JPasswordField();

    public RegisterPanel(Consumer<AuthResponse> onSuccess, Runnable onBackToLogin) {
        this.onSuccess = onSuccess;
        this.onBackToLogin = onBackToLogin;
        I18n.addListener(this::rebuild);
        rebuild();
    }

    private void rebuild() {
        removeAll();
        setLayout(new BorderLayout());
        setBackground(Theme.CREAM);

        JPanel topBar = new JPanel(new BorderLayout());
        topBar.setBackground(Theme.FOREST);
        topBar.setBorder(new EmptyBorder(12, 24, 12, 24));
        JLabel brand = new JLabel("  " + I18n.t("app.brand") + " — " + I18n.t("app.tagline"),
                Icons.leafLogo(28, Theme.MINT), SwingConstants.LEFT);
        brand.setFont(Theme.heading());
        brand.setForeground(Theme.WHITE);
        StyledButton langBtn = new StyledButton(I18n.t("lang.toggle"), StyledButton.Variant.SECONDARY);
        langBtn.addActionListener(e -> I18n.toggleLanguage());
        topBar.add(brand, BorderLayout.WEST);
        topBar.add(langBtn, BorderLayout.EAST);

        RoundedPanel card = new RoundedPanel(18, Theme.WHITE, Theme.BORDER);
        card.setLayout(new BorderLayout(0, 16));
        card.setBorder(new EmptyBorder(28, 34, 28, 34));
        card.setPreferredSize(new Dimension(680, 520));

        JPanel head = new JPanel(new GridLayout(3, 1, 0, 4));
        head.setOpaque(false);
        head.add(FormFieldBuilder.pageHeader(I18n.t("auth.register.title")));
        JLabel sub = new JLabel(I18n.t("auth.register.subtitle"));
        sub.setFont(Theme.subtitle());
        sub.setForeground(Theme.TEXT_MUTED);
        head.add(sub);
        head.add(banner);

        JPanel form = new JPanel(new GridLayout(4, 2, 14, 12));
        form.setOpaque(false);
        form.add(FormFieldBuilder.field(I18n.t("auth.full_name") + " *", nameField));
        form.add(FormFieldBuilder.field(I18n.t("auth.phone") + " *", phoneField));
        form.add(FormFieldBuilder.field(I18n.t("auth.email") + " *", emailField));
        form.add(FormFieldBuilder.field(I18n.t("auth.village"), villageField));
        form.add(FormFieldBuilder.field(I18n.t("auth.district"), districtField));
        form.add(FormFieldBuilder.field(I18n.t("auth.state"), stateField));
        form.add(FormFieldBuilder.field(I18n.t("auth.password") + " *", passField));
        form.add(FormFieldBuilder.field(I18n.t("auth.confirm_password") + " *", confirmField));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 12, 0));
        actions.setOpaque(false);
        StyledButton backBtn = new StyledButton(I18n.t("auth.register.has_account"), StyledButton.Variant.GHOST);
        backBtn.addActionListener(e -> onBackToLogin.run());
        StyledButton submitBtn = new StyledButton(I18n.t("auth.register.btn"), StyledButton.Variant.PRIMARY);
        submitBtn.addActionListener(e -> doRegister(submitBtn));
        actions.add(backBtn);
        actions.add(submitBtn);

        card.add(head, BorderLayout.NORTH);
        card.add(form, BorderLayout.CENTER);
        card.add(actions, BorderLayout.SOUTH);

        JPanel center = new JPanel(new GridBagLayout());
        center.setOpaque(false);
        center.add(card);

        add(topBar, BorderLayout.NORTH);
        add(center, BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    private void doRegister(StyledButton btn) {
        String p1 = new String(passField.getPassword());
        String p2 = new String(confirmField.getPassword());
        if (nameField.getText().isBlank() || emailField.getText().isBlank() || phoneField.getText().isBlank()) {
            banner.showWarning("Please fill all required (*) fields.");
            return;
        }
        if (p1.length() < 8) {
            banner.showWarning("Password must be at least 8 characters.");
            return;
        }
        if (!p1.equals(p2)) {
            banner.showWarning("Passwords do not match.");
            return;
        }
        btn.setEnabled(false);
        banner.clear();

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("fullName", nameField.getText().trim());
        body.put("email", emailField.getText().trim());
        body.put("phone", phoneField.getText().trim());
        body.put("password", p1);
        body.put("languagePref", I18n.getLanguage());
        body.put("village", villageField.getText().trim());
        body.put("district", districtField.getText().trim());
        body.put("state", stateField.getText().trim());

        new SwingWorker<AuthResponse, Void>() {
            @Override protected AuthResponse doInBackground() {
                return ApiClient.registerFarmer(body);
            }
            @Override protected void done() {
                btn.setEnabled(true);
                try {
                    AuthResponse res = get();
                    SessionManager.setSession(res.token(), res.user());
                    onSuccess.accept(res);
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    banner.showError(cause.getMessage());
                }
            }
        }.execute();
    }
}
