package vn.iotstar.services;

import com.nimbusds.jwt.JWTClaimsSet;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.iotstar.entity.User;
import vn.iotstar.entity.UserToken;
import vn.iotstar.models.*;
import vn.iotstar.repository.UserRepository;
import vn.iotstar.repository.UserTokenRepository;
import vn.iotstar.services.NimbusJwtService.GeneratedToken;

import java.util.List;

@Service
public class AuthenticationService {
    private final UserRepository userRepository;
    private final UserTokenRepository userTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final NimbusJwtService jwtService;

    public AuthenticationService(UserRepository userRepository,
                                 UserTokenRepository userTokenRepository,
                                 AuthenticationManager authenticationManager,
                                 PasswordEncoder passwordEncoder,
                                 NimbusJwtService jwtService) {
        this.userRepository = userRepository;
        this.userTokenRepository = userTokenRepository;
        this.authenticationManager = authenticationManager;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional
    public User signup(RegisterUserModel input) {
        if (userRepository.findByEmail(input.getEmail()).isPresent()) {
            throw new IllegalArgumentException("Email already exists: " + input.getEmail());
        }
        User user = new User();
        user.setFullName(input.getFullName());
        user.setEmail(input.getEmail());
        user.setImages(input.getImages());
        user.setPassword(passwordEncoder.encode(input.getPassword()));
        return userRepository.save(user);
    }

    @Transactional
    public LoginResponse login(LoginUserModel input) {
        authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(input.getEmail(), input.getPassword())
        );
        User user = userRepository.findByEmail(input.getEmail()).orElseThrow();
        return issueTokenPair(user);
    }

    @Transactional
    public LoginResponse refreshToken(String refreshTokenStr) throws Exception {
        if (refreshTokenStr == null || refreshTokenStr.isBlank()) {
            throw new IllegalArgumentException("Refresh token is required");
        }
        JWTClaimsSet claims = jwtService.parseAndVerify(refreshTokenStr);
        String tokenType = String.valueOf(claims.getClaim("tokenType"));
        if (!"REFRESH".equals(tokenType)) {
            throw new SecurityException("Provided token is not a REFRESH token");
        }

        UserToken stored = userTokenRepository.findByJti(claims.getJWTID())
                .orElseThrow(() -> new SecurityException("Refresh token not found in database"));
        if (stored.isRevoked() || stored.isExpired()) {
            throw new SecurityException("Refresh token has been revoked or expired");
        }

        User user = userRepository.findByEmail(claims.getSubject())
                .orElseThrow(() -> new SecurityException("User not found"));

        // Rotate: revoke previous active tokens for this user before issuing fresh pair
        revokeAllUserTokens(user.getId());
        return issueTokenPair(user);
    }

    @Transactional
    public void revokeToken(String rawAccessToken, String rawRefreshToken) {
        revokeSingle(rawAccessToken);
        revokeSingle(rawRefreshToken);
    }

    private void revokeSingle(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) return;
        String clean = rawToken.startsWith("Bearer ") ? rawToken.substring(7) : rawToken;
        userTokenRepository.findByToken(clean).ifPresent(t -> {
            t.setRevoked(true);
            t.setExpired(true);
            userTokenRepository.save(t);
        });
    }

    @Transactional
    public int revokeAllUserTokens(Integer userId) {
        List<UserToken> validTokens = userTokenRepository.findAllValidTokensByUser(userId);
        if (validTokens.isEmpty()) return 0;
        for (UserToken t : validTokens) {
            t.setRevoked(true);
            t.setExpired(true);
        }
        userTokenRepository.saveAll(validTokens);
        return validTokens.size();
    }

    private LoginResponse issueTokenPair(User user) {
        GeneratedToken access = jwtService.generateAccessToken(user);
        GeneratedToken refresh = jwtService.generateRefreshToken(user);
        saveToken(user, access);
        saveToken(user, refresh);

        LoginResponse res = new LoginResponse();
        res.setToken(access.token());
        res.setRefreshToken(refresh.token());
        res.setExpiresIn(jwtService.getAccessExpirationTime());
        res.setRefreshExpiresIn(jwtService.getRefreshExpirationTime());
        return res;
    }

    private void saveToken(User user, GeneratedToken gen) {
        UserToken entity = new UserToken();
        entity.setJti(gen.jti());
        entity.setToken(gen.token());
        entity.setTokenType(gen.tokenType());
        entity.setRevoked(false);
        entity.setExpired(false);
        entity.setCreatedAt(gen.issuedAt());
        entity.setExpiresAt(gen.expiresAt());
        entity.setUser(user);
        userTokenRepository.save(entity);
    }
}
