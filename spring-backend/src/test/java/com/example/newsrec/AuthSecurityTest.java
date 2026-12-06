package com.example.newsrec;

import com.example.newsrec.auth.AuthDtos.LoginRequest;
import com.example.newsrec.auth.AuthDtos.RegisterRequest;
import com.example.newsrec.auth.AuthService;
import com.example.newsrec.common.ApiException;
import com.example.newsrec.config.AppProperties;
import com.example.newsrec.security.JwtService;
import com.example.newsrec.security.RevokedToken;
import com.example.newsrec.security.RevokedTokenRepository;
import com.example.newsrec.user.User;
import com.example.newsrec.user.UserRepository;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.autoconfigure.exclude=org.springframework.boot.autoconfigure.mongo.MongoAutoConfiguration,"
                + "org.springframework.boot.autoconfigure.data.mongo.MongoDataAutoConfiguration,"
                + "org.springframework.boot.autoconfigure.data.mongo.MongoRepositoriesAutoConfiguration"
})
@AutoConfigureMockMvc
class AuthSecurityTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    @Autowired
    private AppProperties appProperties;

    @Autowired
    private AuthService authService;

    @MockitoBean
    private UserRepository userRepository;

    @MockitoBean
    private RevokedTokenRepository revokedTokenRepository;

    @MockitoBean
    private com.example.newsrec.follow.FollowRepository followRepository;

    @MockitoBean
    private com.example.newsrec.post.PostRepository postRepository;

    @MockitoBean
    private com.example.newsrec.like.LikeRepository likeRepository;

    @MockitoBean
    private com.example.newsrec.comment.CommentRepository commentRepository;

    @MockitoBean
    private com.example.newsrec.bookmark.BookmarkRepository bookmarkRepository;

    @MockitoBean
    private com.example.newsrec.notification.NotificationRepository notificationRepository;

    @MockitoBean
    private com.example.newsrec.privacy.ReadingInteractionRepository readingInteractionRepository;

    @MockitoBean
    private MongoTemplate mongoTemplate;

    private User sampleUser;

    @BeforeEach
    void setup() {
        sampleUser = new User();
        sampleUser.setId("user-1");
        sampleUser.setName("Alice Reader");
        sampleUser.setUsername("alice");
        sampleUser.setEmail("alice@example.com");
        sampleUser.setPasswordHash(passwordEncoder.encode("SecretPass123!"));
        sampleUser.setStatus("ACTIVE");
    }

    @Test
    void unauthenticatedRequestsToProtectedEndpointsReturn401() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(get("/api/bookmarks"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/posts")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"caption\":\"Hello\"}"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void registerHashesPasswordAndSetsHttpOnlyCookie() {
        when(userRepository.existsByEmailIgnoreCase("alice@example.com")).thenReturn(false);
        when(userRepository.existsByUsernameIgnoreCase("alice")).thenReturn(false);
        when(userRepository.save(any(User.class))).thenAnswer(inv -> {
            User u = inv.getArgument(0);
            u.setId("user-1");
            return u;
        });

        MockHttpServletResponse response = new MockHttpServletResponse();
        var authResp = authService.register(
                new RegisterRequest("Alice Reader", "alice", "ALICE@example.com", "SecretPass123!"),
                response
        );

        assertThat(authResp.user().email()).isEqualTo("alice@example.com");
        String setCookie = response.getHeader("Set-Cookie");
        assertThat(setCookie).contains("newsrec_token=").contains("HttpOnly");
        verify(userRepository).save(argThat(u ->
                !u.getPasswordHash().equals("SecretPass123!") && passwordEncoder.matches("SecretPass123!", u.getPasswordHash())
        ));
    }

    @Test
    void duplicateRegistrationReturnsConflict() {
        when(userRepository.existsByEmailIgnoreCase("alice@example.com")).thenReturn(true);
        assertThatThrownBy(() -> authService.register(
                new RegisterRequest("Alice", "alice", "alice@example.com", "SecretPass123!"),
                new MockHttpServletResponse()
        )).isInstanceOf(ApiException.class)
          .hasMessageContaining("email already exists");
    }

    @Test
    void wrongPasswordReturnsGenericUnauthorizedMessage() {
        when(userRepository.findByEmailIgnoreCase("alice@example.com")).thenReturn(Optional.of(sampleUser));
        assertThatThrownBy(() -> authService.login(
                new LoginRequest("alice@example.com", "WrongPassword!"),
                new MockHttpServletResponse()
        )).isInstanceOf(ApiException.class)
          .hasMessage("Invalid credentials");
    }

    @Test
    void logoutRevokesJwtAndSubsequentRequestIsRejected() throws Exception {
        String token = jwtService.generateToken("user-1", "alice");
        Claims claims = jwtService.parseClaims(token);

        when(revokedTokenRepository.existsByJti(claims.getId())).thenReturn(false);
        when(userRepository.findById("user-1")).thenReturn(Optional.of(sampleUser));

        mockMvc.perform(get("/api/auth/me")
                        .cookie(new Cookie(appProperties.getJwt().getCookieName(), token)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.username").value("alice"));

        MockHttpServletRequest logoutReq = new MockHttpServletRequest();
        logoutReq.setCookies(new Cookie(appProperties.getJwt().getCookieName(), token));
        MockHttpServletResponse logoutRes = new MockHttpServletResponse();
        authService.logout(logoutReq, logoutRes);
        verify(revokedTokenRepository).save(any(RevokedToken.class));

        when(revokedTokenRepository.existsByJti(claims.getId())).thenReturn(true);
        mockMvc.perform(get("/api/auth/me")
                        .cookie(new Cookie(appProperties.getJwt().getCookieName(), token)))
                .andExpect(status().isUnauthorized());
    }
}
