package com.example.newsrec.auth;

import com.example.newsrec.auth.AuthDtos.AuthResponse;
import com.example.newsrec.auth.AuthDtos.LoginRequest;
import com.example.newsrec.auth.AuthDtos.RegisterRequest;
import com.example.newsrec.common.ApiException;
import com.example.newsrec.config.AppProperties;
import com.example.newsrec.security.JwtAuthenticationFilter;
import com.example.newsrec.security.JwtService;
import com.example.newsrec.security.RevokedToken;
import com.example.newsrec.security.RevokedTokenRepository;
import com.example.newsrec.user.User;
import com.example.newsrec.user.UserDtos.UserSelfResponse;
import com.example.newsrec.user.UserRepository;
import com.example.newsrec.user.UserService;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Locale;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final UserService userService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final RevokedTokenRepository revokedTokenRepository;
    private final JwtAuthenticationFilter jwtFilter;
    private final AppProperties properties;

    public AuthService(
            UserRepository userRepository,
            UserService userService,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            RevokedTokenRepository revokedTokenRepository,
            JwtAuthenticationFilter jwtFilter,
            AppProperties properties
    ) {
        this.userRepository = userRepository;
        this.userService = userService;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.revokedTokenRepository = revokedTokenRepository;
        this.jwtFilter = jwtFilter;
        this.properties = properties;
    }

    public AuthResponse register(RegisterRequest req, HttpServletResponse response) {
        String normalizedEmail = req.email().trim().toLowerCase(Locale.ROOT);
        String username = req.username().trim();

        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ApiException(HttpStatus.CONFLICT, "An account with this email already exists");
        }
        if (userRepository.existsByUsernameIgnoreCase(username)) {
            throw new ApiException(HttpStatus.CONFLICT, "Username is already taken");
        }

        User user = new User();
        user.setName(req.name().trim());
        user.setUsername(username);
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(req.password()));
        user.setCreatedAt(Instant.now());
        user.setUpdatedAt(Instant.now());

        User saved = userRepository.save(user);
        setAuthCookie(response, jwtService.generateToken(saved.getId(), saved.getUsername()));
        return new AuthResponse(userService.toSelfResponse(saved), "Registration successful");
    }

    public AuthResponse login(LoginRequest req, HttpServletResponse response) {
        String identifier = req.identifier().trim();
        User user = userRepository.findByEmailIgnoreCase(identifier.toLowerCase(Locale.ROOT))
                .or(() -> userRepository.findByUsernameIgnoreCase(identifier))
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Invalid credentials"));

        if (!"ACTIVE".equalsIgnoreCase(user.getStatus())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        }

        if (!passwordEncoder.matches(req.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        }

        setAuthCookie(response, jwtService.generateToken(user.getId(), user.getUsername()));
        return new AuthResponse(userService.toSelfResponse(user), "Login successful");
    }

    public void logout(HttpServletRequest request, HttpServletResponse response) {
        String token = jwtFilter.extractToken(request);
        if (token != null) {
            try {
                Claims claims = jwtService.parseClaims(token);
                String jti = claims.getId();
                if (jti != null && !revokedTokenRepository.existsByJti(jti)) {
                    Instant exp = claims.getExpiration() != null
                            ? claims.getExpiration().toInstant()
                            : Instant.now().plusMillis(jwtService.getExpirationMs());
                    revokedTokenRepository.save(new RevokedToken(jti, exp));
                }
            } catch (Exception ignored) {
                // Token already invalid or expired; still clear cookie
            }
        }
        clearAuthCookie(response);
    }

    public UserSelfResponse getCurrentUser(String userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
        return userService.toSelfResponse(user);
    }

    private void setAuthCookie(HttpServletResponse response, String token) {
        ResponseCookie cookie = ResponseCookie.from(properties.getJwt().getCookieName(), token)
                .httpOnly(true)
                .secure(properties.getJwt().isCookieSecure())
                .path("/")
                .sameSite("Lax")
                .maxAge(Duration.ofMillis(jwtService.getExpirationMs()))
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private void clearAuthCookie(HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from(properties.getJwt().getCookieName(), "")
                .httpOnly(true)
                .secure(properties.getJwt().isCookieSecure())
                .path("/")
                .sameSite("Lax")
                .maxAge(0)
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }
}

