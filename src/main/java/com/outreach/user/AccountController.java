package com.outreach.user;

import com.outreach.auth.AuthService;
import com.outreach.common.ApiResponse;
import com.outreach.common.CurrentUser;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import com.outreach.user.dto.AiConsentResponse;
import com.outreach.user.dto.UpdateAiConsentRequest;
import com.outreach.user.dto.InboxAutopilotResponse;
import com.outreach.user.dto.UpdateInboxAutopilotRequest;
import jakarta.validation.Valid;

/**
 * Authenticated self-service account actions. Lives outside the public
 * {@code /api/v1/auth/**} space so deletion always requires a valid JWT.
 */
@RestController
@RequestMapping("/api/v1/account")
@RequiredArgsConstructor
public class AccountController {

    private final AccountService accountService;
    private final AuthService authService;

    @GetMapping("/inbox-autopilot")
    public ResponseEntity<ApiResponse<InboxAutopilotResponse>> getInboxAutopilot() {
        User user = accountService.getUserForSettings(CurrentUser.getUserId());
        return ResponseEntity.ok(ApiResponse.ok(new InboxAutopilotResponse(
                Boolean.TRUE.equals(user.getInboxAutopilotEnabled()))));
    }

    @PutMapping("/inbox-autopilot")
    public ResponseEntity<ApiResponse<InboxAutopilotResponse>> updateInboxAutopilot(
            @Valid @RequestBody UpdateInboxAutopilotRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(
                accountService.updateInboxAutopilot(CurrentUser.getUserId(), request.enabled())));
    }

    @GetMapping("/ai-consent")
    public ResponseEntity<ApiResponse<AiConsentResponse>> getAiConsent() {
        return ResponseEntity.ok(ApiResponse.ok(
                accountService.getAiConsent(CurrentUser.getUserId())));
    }

    @PutMapping("/ai-consent")
    public ResponseEntity<ApiResponse<AiConsentResponse>> updateAiConsent(
            @Valid @RequestBody UpdateAiConsentRequest request) {
        return ResponseEntity.ok(ApiResponse.ok(
                accountService.updateAiConsent(CurrentUser.getUserId(), request.consent())));
    }

    @DeleteMapping
    public ResponseEntity<ApiResponse<Void>> deleteAccount(HttpServletResponse response) {
        accountService.deleteAccount(CurrentUser.getUserId());
        authService.logout(null, response);
        return ResponseEntity.ok(ApiResponse.ok(null));
    }
}
