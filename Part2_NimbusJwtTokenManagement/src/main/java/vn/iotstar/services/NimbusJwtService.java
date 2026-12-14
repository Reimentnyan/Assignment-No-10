package vn.iotstar.services;

import com.nimbusds.jose.*;
import com.nimbusds.jose.crypto.MACSigner;
import com.nimbusds.jose.crypto.MACVerifier;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import vn.iotstar.entity.User;

import java.text.ParseException;
import java.util.Base64;
import java.util.Date;
import java.util.UUID;

@Service
public class NimbusJwtService {
    @Value("${security.jwt.secret-key}")
    private String secretKey;

    @Value("${security.jwt.access-expiration-time}")
    private long accessExpiration;

    @Value("${security.jwt.refresh-expiration-time}")
    private long refreshExpiration;

    public record GeneratedToken(String token, String jti, Date issuedAt, Date expiresAt, String tokenType) {}

    public GeneratedToken generateAccessToken(User user) {
        return buildToken(user, accessExpiration, "ACCESS");
    }

    public GeneratedToken generateRefreshToken(User user) {
        return buildToken(user, refreshExpiration, "REFRESH");
    }

    private GeneratedToken buildToken(User user, long ttlMs, String tokenType) {
        try {
            String jti = UUID.randomUUID().toString();
            Date now = new Date();
            Date exp = new Date(now.getTime() + ttlMs);

            JWSHeader header = new JWSHeader.Builder(JWSAlgorithm.HS256)
                    .type(JOSEObjectType.JWT)
                    .build();

            JWTClaimsSet claims = new JWTClaimsSet.Builder()
                    .subject(user.getUsername())
                    .jwtID(jti)
                    .issuer("iotstar-nimbus-jwt")
                    .claim("fullName", user.getFullName())
                    .claim("tokenType", tokenType)
                    .issueTime(now)
                    .expirationTime(exp)
                    .build();

            SignedJWT signedJWT = new SignedJWT(header, claims);
            signedJWT.sign(new MACSigner(getSecretBytes()));
            return new GeneratedToken(signedJWT.serialize(), jti, now, exp, tokenType);
        } catch (JOSEException e) {
            throw new IllegalStateException("Failed to sign Nimbus JWT", e);
        }
    }

    public JWTClaimsSet parseAndVerify(String token) throws ParseException, JOSEException {
        SignedJWT signedJWT = SignedJWT.parse(token);
        JWSVerifier verifier = new MACVerifier(getSecretBytes());
        if (!signedJWT.verify(verifier)) {
            throw new SecurityException("The Nimbus JWT signature is invalid");
        }
        JWTClaimsSet claims = signedJWT.getJWTClaimsSet();
        if (claims.getExpirationTime() == null || claims.getExpirationTime().before(new Date())) {
            throw new IllegalStateException("The Nimbus JWT token has expired");
        }
        return claims;
    }

    public long getAccessExpirationTime() { return accessExpiration; }
    public long getRefreshExpirationTime() { return refreshExpiration; }

    private byte[] getSecretBytes() {
        return Base64.getDecoder().decode(secretKey);
    }
}
