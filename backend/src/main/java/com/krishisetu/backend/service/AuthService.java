package com.krishisetu.backend.service;

import com.krishisetu.backend.dto.AuthDtos.*;
import com.krishisetu.backend.entity.FarmerProfile;
import com.krishisetu.backend.entity.NotificationType;
import com.krishisetu.backend.entity.Role;
import com.krishisetu.backend.entity.User;
import com.krishisetu.backend.exception.ApiException;
import com.krishisetu.backend.repository.FarmerProfileRepository;
import com.krishisetu.backend.repository.UserRepository;
import com.krishisetu.backend.security.TokenService;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final FarmerProfileRepository profileRepository;
    private final PasswordEncoder passwordEncoder;
    private final TokenService tokenService;
    private final NotificationService notificationService;
    private final AuditLogService auditLogService;

    public AuthService(UserRepository userRepository,
                       FarmerProfileRepository profileRepository,
                       PasswordEncoder passwordEncoder,
                       TokenService tokenService,
                       NotificationService notificationService,
                       AuditLogService auditLogService) {
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.notificationService = notificationService;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public AuthResponse registerFarmer(RegisterRequest req) {
        String email = req.email().trim().toLowerCase();
        String phone = req.phone().trim();

        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ApiException(HttpStatus.CONFLICT, "EMAIL_EXISTS", "An account with this email already exists.");
        }
        if (userRepository.existsByPhone(phone)) {
            throw new ApiException(HttpStatus.CONFLICT, "PHONE_EXISTS", "An account with this phone number already exists.");
        }

        User user = new User();
        user.setFullName(req.fullName().trim());
        user.setEmail(email);
        user.setPhone(phone);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setRole(Role.FARMER);
        user.setLanguagePref("hi".equalsIgnoreCase(req.languagePref()) ? "hi" : "en");
        user.setActive(true);
        user = userRepository.save(user);

        FarmerProfile profile = new FarmerProfile();
        profile.setUser(user);
        profile.setVillage(trimOrNull(req.village()));
        profile.setDistrict(trimOrNull(req.district()));
        profile.setState(trimOrNull(req.state()));
        profile.setAccountHolder(user.getFullName());
        profileRepository.save(profile);

        notificationService.notify(
                user,
                NotificationType.SYSTEM,
                "Welcome to KrishiSetu!",
                "Your farmer account is ready. Please complete your profile before applying for a loan.",
                "USER",
                user.getId(),
                true
        );
        auditLogService.log(user.getId(), user.getEmail(), "FARMER_REGISTER", "USER", user.getId(),
                "Registered new farmer account: " + user.getFullName());

        String token = tokenService.createToken(user);
        return new AuthResponse(token, toSummary(user));
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest req) {
        String email = req.email().trim().toLowerCase();
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS",
                        "Invalid email or password."));
        if (!user.isActive()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "ACCOUNT_DISABLED",
                    "Your account is currently disabled. Please contact the administrator.");
        }
        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_CREDENTIALS",
                    "Invalid email or password.");
        }

        auditLogService.log(user.getId(), user.getEmail(), "LOGIN", "USER", user.getId(),
                "User signed in with role " + user.getRole());

        String token = tokenService.createToken(user);
        return new AuthResponse(token, toSummary(user));
    }

    @Transactional(readOnly = true)
    public UserSummary getCurrentUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found."));
        return toSummary(user);
    }

    @Transactional
    public UserSummary updateLanguage(Long userId, String languagePref) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found."));
        user.setLanguagePref("hi".equalsIgnoreCase(languagePref) ? "hi" : "en");
        return toSummary(userRepository.save(user));
    }

    public static UserSummary toSummary(User u) {
        return new UserSummary(
                u.getId(), u.getFullName(), u.getEmail(), u.getPhone(),
                u.getRole(), u.getLanguagePref(), u.isActive(), u.getCreatedAt()
        );
    }

    private String trimOrNull(String v) {
        if (v == null || v.isBlank()) return null;
        return v.trim();
    }
}
