package vn.iotstar.filter;

import com.nimbusds.jwt.JWTClaimsSet;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.servlet.HandlerExceptionResolver;
import vn.iotstar.entity.UserToken;
import vn.iotstar.repository.UserTokenRepository;
import vn.iotstar.services.NimbusJwtService;

import java.io.IOException;

@Component
public class NimbusJwtAuthenticationFilter extends OncePerRequestFilter {
    private final NimbusJwtService jwtService;
    private final UserDetailsService userDetailsService;
    private final UserTokenRepository userTokenRepository;
    private final HandlerExceptionResolver handlerExceptionResolver;

    public NimbusJwtAuthenticationFilter(NimbusJwtService jwtService,
                                         UserDetailsService userDetailsService,
                                         UserTokenRepository userTokenRepository,
                                         @Qualifier("handlerExceptionResolver") HandlerExceptionResolver handlerExceptionResolver) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
        this.userTokenRepository = userTokenRepository;
        this.handlerExceptionResolver = handlerExceptionResolver;
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain) throws ServletException, IOException {
        final String authHeader = request.getHeader("Authorization");
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }
        try {
            final String jwt = authHeader.substring(7);
            JWTClaimsSet claims = jwtService.parseAndVerify(jwt);

            if (!"ACCESS".equals(String.valueOf(claims.getClaim("tokenType")))) {
                throw new SecurityException("Only ACCESS tokens are accepted for API requests");
            }

            UserToken stored = userTokenRepository.findByJti(claims.getJWTID())
                    .orElseThrow(() -> new SecurityException("Token record not found in database"));
            if (stored.isRevoked() || stored.isExpired()) {
                throw new SecurityException("Access token has been revoked in database");
            }

            String userEmail = claims.getSubject();
            if (userEmail != null && SecurityContextHolder.getContext().getAuthentication() == null) {
                UserDetails userDetails = userDetailsService.loadUserByUsername(userEmail);
                UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                        userDetails, null, userDetails.getAuthorities());
                authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authToken);
            }
            filterChain.doFilter(request, response);
        } catch (Exception ex) {
            handlerExceptionResolver.resolveException(request, response, null, ex);
        }
    }
}
