package ru.university.procurement.integration;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.cookie;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.cache.CacheManager;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.university.procurement.controller.AuthenticationController;
import ru.university.procurement.dto.LoginRequest;
import ru.university.procurement.jwt.JwtAuthFilter;
import ru.university.procurement.service.AuthService;
import ru.university.procurement.service.UserService;

@WebMvcTest(controllers = AuthenticationController.class, excludeFilters = @ComponentScan.Filter(
        type = FilterType.ASSIGNABLE_TYPE, classes = JwtAuthFilter.class))
@WithMockUser(username = "buyer", roles = "USER")
class AuthenticationControllerIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CacheManager cacheManager;

    @MockitoBean
    private AuthService auth;

    @MockitoBean
    private UserService users;

    @MockitoBean
    private PasswordEncoder passwordEncoder;

    @Test
    void loginPassesCredentialsAndReturnsSessionCookie() throws Exception {
        when(auth.login(any(LoginRequest.class), isNull(), isNull()))
                .thenReturn(ResponseEntity.ok().header("Set-Cookie", "access_token=test; HttpOnly").build());

        mockMvc.perform(post("/api/auth/login").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"username":"buyer","password":"test-password"}
                                """))
                .andExpect(status().isOk())
                .andExpect(cookie().httpOnly("access_token", true));
        verify(auth).login(argThat(request -> "buyer".equals(request.username())), isNull(), isNull());
    }

    @Test
    void refreshWithoutCookieReturnsNotFound() throws Exception {
        mockMvc.perform(post("/api/auth/refresh").with(csrf())).andExpect(status().isNotFound());
        verifyNoInteractions(auth);
    }
}
