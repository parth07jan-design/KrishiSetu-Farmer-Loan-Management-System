package com.krishisetu.backend.controller;

import com.krishisetu.backend.dto.ApiResponse;
import com.krishisetu.backend.dto.LoanDtos.*;
import com.krishisetu.backend.security.CurrentUser;
import com.krishisetu.backend.security.SecurityUtil;
import com.krishisetu.backend.service.LoanService;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/loans")
public class LoanController {

    private final LoanService loanService;

    public LoanController(LoanService loanService) {
        this.loanService = loanService;
    }

    @GetMapping("/types")
    public ApiResponse<List<LoanTypeInfo>> loanTypes() {
        return ApiResponse.ok(loanService.listLoanTypes());
    }

    @PostMapping("/applications")
    public ResponseEntity<ApiResponse<LoanApplicationResponse>> apply(
            @Valid @RequestBody CreateLoanApplicationRequest req) {
        CurrentUser user = SecurityUtil.requireCurrentUser();
        LoanApplicationResponse res = loanService.applyForLoan(user.id(), req);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Loan application submitted successfully.", res));
    }

    @GetMapping("/applications/my")
    public ApiResponse<List<LoanApplicationResponse>> myApplications() {
        CurrentUser user = SecurityUtil.requireCurrentUser();
        return ApiResponse.ok(loanService.getMyApplications(user.id()));
    }

    @GetMapping("/applications/{applicationId}")
    public ApiResponse<LoanApplicationResponse> getApplication(@PathVariable Long applicationId) {
        CurrentUser user = SecurityUtil.requireCurrentUser();
        return ApiResponse.ok(loanService.getApplicationById(user, applicationId));
    }

    @PostMapping(value = "/applications/{applicationId}/documents", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<ApiResponse<LoanDocumentResponse>> uploadDocument(
            @PathVariable Long applicationId,
            @RequestParam(defaultValue = "SUPPORTING_DOCUMENT") String docType,
            @RequestPart("file") MultipartFile file) {
        CurrentUser user = SecurityUtil.requireCurrentUser();
        LoanDocumentResponse res = loanService.uploadDocument(user, applicationId, docType, file);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Document uploaded successfully.", res));
    }

    @GetMapping("/applications/{applicationId}/documents")
    public ApiResponse<List<LoanDocumentResponse>> listDocuments(@PathVariable Long applicationId) {
        CurrentUser user = SecurityUtil.requireCurrentUser();
        return ApiResponse.ok(loanService.listDocuments(user, applicationId));
    }

    @GetMapping("/documents/{documentId}/download")
    public ResponseEntity<Resource> downloadDocument(@PathVariable Long documentId) {
        CurrentUser user = SecurityUtil.requireCurrentUser();
        LoanService.DownloadedDocument dl = loanService.downloadDocument(user, documentId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(dl.metadata().getContentType()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        "attachment; filename=\"" + dl.metadata().getOriginalFilename().replace("\"", "_") + "\"")
                .body(dl.resource());
    }

    @GetMapping("/my")
    public ApiResponse<List<LoanAccountResponse>> myLoans() {
        CurrentUser user = SecurityUtil.requireCurrentUser();
        return ApiResponse.ok(loanService.getFarmerLoans(user.id()));
    }

    @GetMapping("/{loanAccountId}")
    public ApiResponse<LoanAccountResponse> getLoan(@PathVariable Long loanAccountId) {
        CurrentUser user = SecurityUtil.requireCurrentUser();
        return ApiResponse.ok(loanService.getLoanById(user, loanAccountId));
    }

    @GetMapping("/{loanAccountId}/emi-schedule")
    public ApiResponse<List<EmiScheduleItemResponse>> getSchedule(@PathVariable Long loanAccountId) {
        CurrentUser user = SecurityUtil.requireCurrentUser();
        return ApiResponse.ok(loanService.getEmiSchedule(user, loanAccountId));
    }
}
