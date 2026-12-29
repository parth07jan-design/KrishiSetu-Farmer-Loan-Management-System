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
import java.util.function.Consumer;

public class LoginPanel extends JPanel {

    private final Consumer<AuthResponse> onLoginSuccess;
    private final Runnable onOpenRegister;
    private final Runnable onOpenEmiCalc;
    private final ToastBanner banner = new ToastBanner();
    private final JTextField emailField = new JTextField(22);
    private final JPasswordField passField = new JPasswordField(22);

    public LoginPanel(Consumer<AuthResponse> onLoginSuccess,
                      Runnable onOpenRegister,
                      Runnable onOpenEmiCalc) {
        this.onLoginSuccess = onLoginSuccess;
        this.onOpenRegister = onOpenRegister;
        this.onOpenEmiCalc = onOpenEmiCalc;
        I18n.addListener(this::rebuild);
        rebuild();
    }

    private void rebuild() {
        removeAll();
        setLayout(new GridLayout(1, 2));
        setBackground(Theme.CREAM);

        // Left decorative agricultural fintech hero panel
        JPanel hero = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                GradientPaint gp = new GradientPaint(0, 0, Theme.FOREST_DARK, getWidth(), getHeight(), Theme.EMERALD);
                g2.setPaint(gp);
                g2.fillRect(0, 0, getWidth(), getHeight());
                // Soft organic field wave shapes
                g2.setColor(new Color(255, 255, 255, 18));
                g2.fillOval(-120, getHeight() - 260, getWidth() + 260, 420);
                g2.setColor(new Color(82, 183, 136, 38));
                g2.fillOval(-60, getHeight() - 180, getWidth() + 180, 340);
                g2.setColor(new Color(212, 154, 26, 40));
                g2.fillOval(getWidth() - 180, -80, 260, 260);
                g2.dispose();
            }
        };
        hero.setLayout(new BorderLayout());
        hero.setBorder(new EmptyBorder(48, 48, 48, 48));

        JPanel heroContent = new JPanel();
        heroContent.setOpaque(false);
        heroContent.setLayout(new BoxLayout(heroContent, BoxLayout.Y_AXIS));

        JLabel logo = new JLabel(Icons.leafLogo(64, Theme.MINT));
        logo.setAlignmentX(Component.LEFT_ALIGNMENT);
        JLabel brand = new JLabel(I18n.t("app.brand"));
        brand.setFont(Theme.font(Font.BOLD, 38));
        brand.setForeground(Theme.WHITE);
        brand.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel tag = new JLabel(I18n.t("app.tagline"));
        tag.setFont(Theme.font(Font.BOLD, 18));
        tag.setForeground(Theme.SAGE);
        tag.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel sub = new JLabel("<html><div style='width:340px;'>" + I18n.t("app.subtitle") + "</div></html>");
        sub.setFont(Theme.font(Font.PLAIN, 15));
        sub.setForeground(new Color(230, 245, 236));
        sub.setAlignmentX(Component.LEFT_ALIGNMENT);

        heroContent.add(Box.createVerticalGlue());
        heroContent.add(logo);
        heroContent.add(Box.createVerticalStrut(18));
        heroContent.add(brand);
        heroContent.add(Box.createVerticalStrut(6));
        heroContent.add(tag);
        heroContent.add(Box.createVerticalStrut(14));
        heroContent.add(sub);
        heroContent.add(Box.createVerticalStrut(28));

        String[] bullets = I18n.isHindi()
                ? new String[]{"✓  तुरंत कृषि ऋण आवेदन और ट्रैकिंग", "✓  पारदर्शी रिड्यूसिंग-बैलेंस ईएमआई कैलकुलेटर", "✓  सत्यापित Razorpay भुगतान रसीदें", "✓  स्वचालित देय-तिथि रिमाइंडर"}
                : new String[]{"✓  Fast agricultural loan application & tracking", "✓  Transparent reducing-balance EMI calculator", "✓  Verified Razorpay TEST payment receipts", "✓  Automated upcoming & overdue EMI reminders"};
        for (String b : bullets) {
            JLabel bl = new JLabel(b);
            bl.setFont(Theme.font(Font.PLAIN, 14));
            bl.setForeground(Theme.WHITE);
            bl.setAlignmentX(Component.LEFT_ALIGNMENT);
            heroContent.add(bl);
            heroContent.add(Box.createVerticalStrut(10));
        }
        heroContent.add(Box.createVerticalGlue());
        hero.add(heroContent, BorderLayout.CENTER);

        // Right login form card
        JPanel right = new JPanel(new BorderLayout());
        right.setBackground(Theme.CREAM);
        right.setBorder(new EmptyBorder(24, 36, 24, 36));

        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        topBar.setOpaque(false);
        StyledButton calcQuickBtn = new StyledButton(I18n.t("auth.login.emi_calc"), StyledButton.Variant.GHOST);
        calcQuickBtn.addActionListener(e -> onOpenEmiCalc.run());
        StyledButton langBtn = new StyledButton(I18n.t("lang.toggle"), StyledButton.Variant.SECONDARY);
        langBtn.addActionListener(e -> I18n.toggleLanguage());
        topBar.add(calcQuickBtn);
        topBar.add(langBtn);

        RoundedPanel card = new RoundedPanel(18, Theme.WHITE, Theme.BORDER);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setBorder(new EmptyBorder(34, 36, 34, 36));
        card.setMaximumSize(new Dimension(430, 500));

        JLabel title = new JLabel(I18n.t("auth.login.title"));
        title.setFont(Theme.title());
        title.setForeground(Theme.FOREST);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subtitle = new JLabel(I18n.t("auth.login.subtitle"));
        subtitle.setFont(Theme.subtitle());
        subtitle.setForeground(Theme.TEXT_MUTED);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        JPanel emailBox = FormFieldBuilder.field(I18n.t("auth.email"), emailField);
        emailBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        emailBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 68));

        JPanel passWrapper = new JPanel(new BorderLayout(6, 0));
        passWrapper.setOpaque(false);
        passWrapper.add(passField, BorderLayout.CENTER);
        char defaultEcho = passField.getEchoChar();
        JCheckBox showPwd = new JCheckBox(I18n.t("auth.show_password"));
        showPwd.setOpaque(false);
        showPwd.setFont(Theme.small());
        showPwd.addActionListener(e -> passField.setEchoChar(showPwd.isSelected() ? (char) 0 : defaultEcho));
        passWrapper.add(showPwd, BorderLayout.EAST);

        JPanel passBox = FormFieldBuilder.field(I18n.t("auth.password"), passWrapper);
        passBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        passBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 68));

        banner.setAlignmentX(Component.LEFT_ALIGNMENT);
        banner.setMaximumSize(new Dimension(Integer.MAX_VALUE, 54));

        StyledButton loginBtn = new StyledButton(I18n.t("auth.login.btn"), StyledButton.Variant.PRIMARY);
        loginBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        loginBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 46));
        loginBtn.addActionListener(e -> doLogin(loginBtn));
        passField.addActionListener(e -> doLogin(loginBtn));

        StyledButton regLink = new StyledButton(I18n.t("auth.login.no_account"), StyledButton.Variant.GHOST);
        regLink.setAlignmentX(Component.LEFT_ALIGNMENT);
        regLink.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        regLink.addActionListener(e -> onOpenRegister.run());

        card.add(title);
        card.add(Box.createVerticalStrut(4));
        card.add(subtitle);
        card.add(Box.createVerticalStrut(20));
        card.add(banner);
        card.add(Box.createVerticalStrut(12));
        card.add(emailBox);
        card.add(Box.createVerticalStrut(14));
        card.add(passBox);
        card.add(Box.createVerticalStrut(22));
        card.add(loginBtn);
        card.add(Box.createVerticalStrut(10));
        card.add(regLink);

        JPanel centerWrap = new JPanel(new GridBagLayout());
        centerWrap.setOpaque(false);
        centerWrap.add(card);

        right.add(topBar, BorderLayout.NORTH);
        right.add(centerWrap, BorderLayout.CENTER);

        add(hero);
        add(right);
        revalidate();
        repaint();
    }

    private void doLogin(StyledButton btn) {
        String email = emailField.getText().trim();
        String password = new String(passField.getPassword());
        if (email.isEmpty() || password.isEmpty()) {
            banner.showWarning("Please enter both email and password.");
            return;
        }
        btn.setEnabled(false);
        banner.clear();

        SwingWorker<AuthResponse, Void> worker = new SwingWorker<>() {
            @Override protected AuthResponse doInBackground() {
                return ApiClient.login(email, password);
            }
            @Override protected void done() {
                btn.setEnabled(true);
                try {
                    AuthResponse res = get();
                    SessionManager.setSession(res.token(), res.user());
                    if (res.user().languagePref() != null) {
                        I18n.setLanguage(res.user().languagePref());
                    }
                    passField.setText("");
                    onLoginSuccess.accept(res);
                } catch (Exception ex) {
                    Throwable cause = ex.getCause() != null ? ex.getCause() : ex;
                    banner.showError(cause.getMessage());
                }
            }
        };
        worker.execute();
    }
}
