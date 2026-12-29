package com.krishisetu.backend.service;

import com.krishisetu.backend.dto.FarmerDtos.*;
import com.krishisetu.backend.entity.*;
import com.krishisetu.backend.exception.ApiException;
import com.krishisetu.backend.repository.*;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class FarmerService {

    private final UserRepository userRepository;
    private final FarmerProfileRepository profileRepository;
    private final LoanApplicationRepository applicationRepository;
    private final LoanAccountRepository loanAccountRepository;
    private final AuditLogService auditLogService;

    public FarmerService(UserRepository userRepository,
                         FarmerProfileRepository profileRepository,
                         LoanApplicationRepository applicationRepository,
                         LoanAccountRepository loanAccountRepository,
                         AuditLogService auditLogService) {
        this.userRepository = userRepository;
        this.profileRepository = profileRepository;
        this.applicationRepository = applicationRepository;
        this.loanAccountRepository = loanAccountRepository;
        this.auditLogService = auditLogService;
    }

    @Transactional
    public FarmerProfileResponse getProfile(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Farmer not found."));
        FarmerProfile profile = profileRepository.findByUserId(userId).orElseGet(() -> {
            FarmerProfile p = new FarmerProfile();
            p.setUser(user);
            p.setAccountHolder(user.getFullName());
            return profileRepository.save(p);
        });
        return toResponse(user, profile);
    }

    @Transactional
    public FarmerProfileResponse updateProfile(Long userId, FarmerProfileUpdateRequest req) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Farmer not found."));

        if (req.fullName() != null && !req.fullName().isBlank()) {
            user.setFullName(req.fullName().trim());
        }
        if (req.phone() != null && !req.phone().isBlank()) {
            String newPhone = req.phone().trim();
            if (!newPhone.equals(user.getPhone()) && userRepository.existsByPhone(newPhone)) {
                throw new ApiException(HttpStatus.CONFLICT, "PHONE_EXISTS", "Phone number is already registered.");
            }
            user.setPhone(newPhone);
        }
        userRepository.save(user);

        FarmerProfile profile = profileRepository.findByUserId(userId).orElseGet(() -> {
            FarmerProfile p = new FarmerProfile();
            p.setUser(user);
            return p;
        });

        if (req.fatherName() != null) profile.setFatherName(clean(req.fatherName()));
        if (req.village() != null) profile.setVillage(clean(req.village()));
        if (req.district() != null) profile.setDistrict(clean(req.district()));
        if (req.state() != null) profile.setState(clean(req.state()));
        if (req.pincode() != null) profile.setPincode(clean(req.pincode()));
        if (req.address() != null) profile.setAddress(clean(req.address()));
        if (req.landAreaAcres() != null) profile.setLandAreaAcres(req.landAreaAcres());
        if (req.primaryCrop() != null) profile.setPrimaryCrop(clean(req.primaryCrop()));
        if (req.soilType() != null) profile.setSoilType(clean(req.soilType()));
        if (req.annualIncome() != null) profile.setAnnualIncome(req.annualIncome());
        if (req.idType() != null) profile.setIdType(clean(req.idType()));
        if (req.idNumber() != null && !req.idNumber().isBlank()) {
            profile.setIdNumberMasked(maskSensitive(req.idNumber().trim()));
        }
        if (req.bankName() != null) profile.setBankName(clean(req.bankName()));
        if (req.accountHolder() != null) profile.setAccountHolder(clean(req.accountHolder()));
        if (req.bankAccountNumber() != null && !req.bankAccountNumber().isBlank()) {
            profile.setBankAccountMasked(maskSensitive(req.bankAccountNumber().trim()));
        }
        if (req.ifscCode() != null) {
            String ifsc = clean(req.ifscCode());
            profile.setIfscCode(ifsc != null ? ifsc.toUpperCase() : null);
        }
        if (req.kccNumber() != null) profile.setKccNumber(clean(req.kccNumber()));

        profile = profileRepository.save(profile);
        auditLogService.log(user.getId(), user.getEmail(), "PROFILE_UPDATE", "FARMER_PROFILE", profile.getId(),
                "Updated farmer profile details");
        return toResponse(user, profile);
    }

    @Transactional(readOnly = true)
    public List<FarmerListItem> listAllFarmers(String search) {
        String q = search == null ? "" : search.trim().toLowerCase();
        return userRepository.findByRoleOrderByCreatedAtDesc(Role.FARMER).stream()
                .map(u -> {
                    FarmerProfile p = profileRepository.findByUserId(u.getId()).orElse(null);
                    int apps = applicationRepository.findByFarmerIdOrderByCreatedAtDesc(u.getId()).size();
                    int activeLoans = (int) loanAccountRepository.findByFarmerIdOrderByCreatedAtDesc(u.getId())
                            .stream().filter(l -> l.getStatus() == LoanAccountStatus.ACTIVE || l.getStatus() == LoanAccountStatus.OVERDUE)
                            .count();
                    return new FarmerListItem(
                            u.getId(), u.getFullName(), u.getEmail(), u.getPhone(),
                            p != null ? p.getVillage() : null,
                            p != null ? p.getDistrict() : null,
                            p != null ? p.getState() : null,
                            p != null ? p.getLandAreaAcres() : null,
                            p != null ? p.getPrimaryCrop() : null,
                            u.isActive(), apps, activeLoans, u.getCreatedAt()
                    );
                })
                .filter(f -> q.isEmpty()
                        || f.fullName().toLowerCase().contains(q)
                        || f.email().toLowerCase().contains(q)
                        || f.phone().contains(q)
                        || (f.district() != null && f.district().toLowerCase().contains(q))
                        || (f.village() != null && f.village().toLowerCase().contains(q)))
                .toList();
    }

    public static String maskSensitive(String value) {
        String compact = value.replaceAll("\\s+", "");
        if (compact.startsWith("XXXX")) return compact;
        if (compact.length() <= 4) return "XXXX-" + compact;
        String last4 = compact.substring(compact.length() - 4);
        return "XXXX-XXXX-" + last4;
    }

    private String clean(String v) {
        String t = v.trim();
        return t.isEmpty() ? null : t;
    }

    private FarmerProfileResponse toResponse(User u, FarmerProfile p) {
        return new FarmerProfileResponse(
                u.getId(), u.getFullName(), u.getEmail(), u.getPhone(), u.getLanguagePref(),
                p.getFatherName(), p.getVillage(), p.getDistrict(), p.getState(), p.getPincode(), p.getAddress(),
                p.getLandAreaAcres(), p.getPrimaryCrop(), p.getSoilType(), p.getAnnualIncome(),
                p.getIdType(), p.getIdNumberMasked(), p.getBankName(), p.getAccountHolder(),
                p.getBankAccountMasked(), p.getIfscCode(), p.getKccNumber(), p.getUpdatedAt()
        );
    }
}
