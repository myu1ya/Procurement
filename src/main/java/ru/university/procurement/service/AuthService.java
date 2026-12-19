package ru.university.procurement.service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import ru.university.procurement.dto.LoginRequest;
import ru.university.procurement.dto.LoginResponse;
import ru.university.procurement.dto.UserLoggedDto;
import ru.university.procurement.jwt.JwtTokenProviderImpl;
import ru.university.procurement.mapper.UserMapper;
import ru.university.procurement.model.Role;
import ru.university.procurement.model.Token;
import ru.university.procurement.model.User;
import ru.university.procurement.repository.TokenRepository;
import ru.university.procurement.repository.UserRepository;
import ru.university.procurement.util.CookieUtil;

@Service
@RequiredArgsConstructor
@Slf4j
public class AuthService {
        @Value("${app.jwt.access_token.duration.minute}")
        private long accessTokenDurationMinute;
        @Value("${app.jwt.access_token.duration.second}")
        private long accessTokenDurationSecond;
        @Value("${app.jwt.refresh_token.duration.day}")
        private long refreshTokenDurationDay;
        @Value("${app.jwt.refresh_token.duration.second}")
        private long refreshTokenDurationSecond;
        private final UserRepository userRepository;
        private final TokenRepository tokenRepository;
        private final JwtTokenProviderImpl tokenProvider;
        private final CookieUtil cookieUtil;
        private final AuthenticationManager authenticationManager;

        @Transactional
        public ResponseEntity<LoginResponse> login(LoginRequest loginRequest, String accessToken, String refreshToken) {
                String username = loginRequest.username();
                log.info("Попытка входа в систему для пользователя: {}", username);
                log.trace("Входящие cookies при входе: accessTokenPresent={}, refreshTokenPresent={}",
                                accessToken != null, refreshToken != null);

                Authentication authentication;
                try {
                        authentication = authenticationManager.authenticate(
                                        new UsernamePasswordAuthenticationToken(username, loginRequest.password()));
                } catch (AuthenticationException e) {
                        log.warn("Неудачная попытка входа для пользователя '{}': {}",
                                        username, e.getClass().getSimpleName());
                        throw e;
                }

                User user = userRepository.findByUserName(username).orElseThrow(() -> {
                        log.error("Пользователь '{}' прошёл аутентификацию, но не найден в БД", username);
                        return new RuntimeException("User not found");
                });

                boolean accessTokenValid = tokenProvider.validateToken(accessToken);
                boolean refreshTokenValid = tokenProvider.validateToken(refreshToken);
                log.debug("Статус токенов пользователя '{}': accessValid={}, refreshValid={}",
                                username, accessTokenValid, refreshTokenValid);

                HttpHeaders responseHeaders = new HttpHeaders();
                Token newAccessToken;
                Token newRefreshToken;

                revokeAllTokenOfUser(user);
                Set<String> roleNames = user.getRoles().stream()
                                .map(Role::getAuthority)
                                .collect(Collectors.toSet());
                if (!accessTokenValid && !refreshTokenValid) {
                        newAccessToken = tokenProvider.generateAccessToken(
                                        Map.of("roles", roleNames), // Передаем коллекцию ролей вместо одной роли
                                        accessTokenDurationMinute,
                                        ChronoUnit.MINUTES,
                                        user);

                        newRefreshToken = tokenProvider.generateRefreshToken(
                                        refreshTokenDurationDay,
                                        ChronoUnit.DAYS,
                                        user);

                        newAccessToken.setUser(user);
                        newRefreshToken.setUser(user);
                        tokenRepository.saveAll(List.of(newAccessToken, newRefreshToken));
                        addAccessTokenCookie(responseHeaders, newAccessToken);
                        addRefreshTokenCookie(responseHeaders, newRefreshToken);
                }

                if (!accessTokenValid && refreshTokenValid) {
                        newAccessToken = tokenProvider.generateAccessToken(
                                        Map.of("roles", roleNames),
                                        accessTokenDurationMinute,
                                        ChronoUnit.MINUTES,
                                        user);

                        addAccessTokenCookie(responseHeaders, newAccessToken);
                }

                if (accessTokenValid && refreshTokenValid) {
                        newAccessToken = tokenProvider.generateAccessToken(
                                        Map.of("roles", roleNames),
                                        accessTokenDurationMinute,
                                        ChronoUnit.MINUTES,
                                        user);

                        newRefreshToken = tokenProvider.generateRefreshToken(
                                        refreshTokenDurationDay,
                                        ChronoUnit.DAYS,
                                        user);

                        newAccessToken.setUser(user);
                        newRefreshToken.setUser(user);
                        tokenRepository.saveAll(List.of(newAccessToken, newRefreshToken));

                        addAccessTokenCookie(responseHeaders, newAccessToken);
                        addRefreshTokenCookie(responseHeaders, newRefreshToken);
                }

                SecurityContextHolder.getContext()
                                .setAuthentication(authentication);

                String displayRoles = roleNames.toString();
                LoginResponse loginResponse = new LoginResponse(true, displayRoles);
                log.info("Пользователь '{}' успешно вошёл в систему с ролями: {}", username, displayRoles);
                return ResponseEntity.ok()
                                .headers(responseHeaders).body(loginResponse);
        }

        @Transactional
        public ResponseEntity<LoginResponse> refresh(String refreshToken) {
                log.debug("Запрос на обновление access-токена");
                log.trace("Refresh-cookie присутствует: {}", refreshToken != null);
                boolean refreshTokenValid = tokenProvider.validateToken(refreshToken);

                if (!refreshTokenValid) {
                        log.warn("Обновление отклонено: refresh-токен недействителен или просрочен");
                        throw new RuntimeException("Refresh token is invalid");
                }

                String username = tokenProvider.getUsernameFromToken(refreshToken);
                User user = userRepository.findByUserName(username).orElseThrow(() -> {
                        log.error("Пользователь '{}' из валидного refresh-токена не найден в БД", username);
                        return new RuntimeException("User not found");
                });

                Set<String> roleNames = user.getRoles().stream()
                                .map(Role::getAuthority)
                                .collect(Collectors.toSet());

                Token newAccessToken = tokenProvider.generateAccessToken(
                                Map.of("roles", roleNames),
                                accessTokenDurationMinute,
                                ChronoUnit.MINUTES,
                                user);

                HttpHeaders responseHeaders = new HttpHeaders();
                addAccessTokenCookie(responseHeaders, newAccessToken);

                String displayRoles = roleNames.toString();
                LoginResponse loginResponse = new LoginResponse(true, displayRoles);

                log.info("Access-токен успешно обновлён для пользователя: {}", username);
                return ResponseEntity.ok().headers(responseHeaders).body(loginResponse);
        }

        @Transactional
        public ResponseEntity<LoginResponse> logout(String accessToken, String refreshToken) {
                log.debug("Запрос на выход из системы");
                log.trace("Входящие cookies при выходе: accessTokenPresent={}, refreshTokenPresent={}",
                                accessToken != null, refreshToken != null);
                SecurityContextHolder.clearContext();

                String username;
                try {
                        username = tokenProvider.getUsernameFromToken(accessToken);
                } catch (RuntimeException e) {
                        log.error("Не удалось определить пользователя при выходе: {}",
                                        e.getClass().getSimpleName());
                        throw e;
                }
                User user = userRepository.findByUserName(username).orElseThrow(() -> {
                        log.error("Пользователь '{}' не найден в БД при выходе", username);
                        return new RuntimeException("User not found");
                });

                revokeAllTokenOfUser(user);

                HttpHeaders responseHeaders = new HttpHeaders();

                responseHeaders.add(HttpHeaders.SET_COOKIE,
                                cookieUtil.deleteAccessTokenCookie().toString());
                responseHeaders.add(HttpHeaders.SET_COOKIE,
                                cookieUtil.deleteRefreshTokenCookie().toString());
                log.trace("Заголовки удаления cookies добавлены для пользователя '{}'", username);

                LoginResponse loginResponse = new LoginResponse(false, "Logged out successfully");

                log.info("Пользователь '{}' успешно вышел из системы", username);
                return ResponseEntity.ok().headers(responseHeaders).body(loginResponse);
        }

        @Transactional
        public UserLoggedDto getUserLoggedInfo() {
                Authentication authentication = SecurityContextHolder.getContext()
                                .getAuthentication();
                if (authentication instanceof AnonymousAuthenticationToken)
                        throw new RuntimeException("No user authenticated");

                String username = authentication.getName();

                User user = userRepository.findByUserName(username).orElseThrow(
                                () -> new RuntimeException("User not found"));

                return UserMapper.userToUserLoggedDto(user);
        }

        private void addAccessTokenCookie(HttpHeaders httpHeaders, Token token) {
                httpHeaders.add(HttpHeaders.SET_COOKIE,
                                cookieUtil.createAccessTokenCookie(token.getValue(), accessTokenDurationSecond)
                                                .toString());
        }

        private void addRefreshTokenCookie(HttpHeaders httpHeaders, Token token) {
                httpHeaders.add(HttpHeaders.SET_COOKIE,
                                cookieUtil.createRefreshTokenCookie(token.getValue(), refreshTokenDurationSecond)
                                                .toString());
        }

        private void revokeAllTokenOfUser(User user) {
                Set<Token> tokens = user.getTokens();

                tokens.forEach(token -> {
                        if (token.getExpiryDate().isBefore(LocalDateTime.now()))
                                tokenRepository.delete(token);
                        else if (!token.isDisabled()) {
                                token.setDisabled(true);
                                tokenRepository.save(token);
                        }
                });
        }
}
