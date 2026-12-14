package vn.iotstar.controllers;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import vn.iotstar.entity.User;
import vn.iotstar.models.*;
import vn.iotstar.services.AuthenticationService;

import java.util.Map;

@RequestMapping("/auth")
@RestController
public class AuthenticationController {
    private final AuthenticationService authenticationService;

    public AuthenticationController(AuthenticationService authenticationService) {
        this.authenticationService = authenticationService;
    }

    @PostMapping("/signup")
    public ResponseEntity<User> register(@RequestBody RegisterUserModel registerUser) {
        return ResponseEntity.ok(authenticationService.signup(registerUser));
    }

    @PostMapping("/login")
    public ResponseEntity<LoginResponse> authenticate(@RequestBody LoginUserModel loginUser) {
        return ResponseEntity.ok(authenticationService.login(loginUser));
    }

    @PostMapping("/refresh")
    public ResponseEntity<LoginResponse> refresh(@RequestBody TokenRequest request) throws Exception {
        return ResponseEntity.ok(authenticationService.refreshToken(request.getRefreshToken()));
    }

    @PostMapping("/revoke")
    public ResponseEntity<?> revoke(
            @RequestHeader(value = "Authorization", required = false) String authHeader,
            @RequestBody(required = false) TokenRequest body) {
        String refresh = (body != null) ? body.getRefreshToken() : null;
        authenticationService.revokeToken(authHeader, refresh);
        return ResponseEntity.ok(Map.of("status", true, "message", "Token(s) revoked in database"));
    }

    @PostMapping("/revoke-all")
    public ResponseEntity<?> revokeAll() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        User currentUser = (User) auth.getPrincipal();
        int count = authenticationService.revokeAllUserTokens(currentUser.getId());
        return ResponseEntity.ok(Map.of("status", true, "revokedCount", count, "message", "All user tokens revoked"));
    }
}
