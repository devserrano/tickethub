package com.tickethub.service.impl;

import com.tickethub.dto.request.ForgotPasswordRequest;
import com.tickethub.dto.request.ResetPasswordRequest;
import com.tickethub.config.AppProperties;
import com.tickethub.email.EmailMessage;
import com.tickethub.email.EmailService;
import com.tickethub.entity.TokenRecuperacion;
import com.tickethub.entity.User;
import com.tickethub.exception.InvalidFieldException;
import com.tickethub.repository.TokenRecuperacionRepository;
import com.tickethub.repository.UserRepository;
import com.tickethub.service.PasswordResetService;
import com.tickethub.util.Times;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

// enlace de un solo uso, dura 30 min
@Service
@RequiredArgsConstructor
public class PasswordResetServiceImpl implements PasswordResetService {

    private static final int TOKEN_MINUTES = 30;
    private static final String INVALID_LINK = "El enlace venció o ya se usó. Pide uno nuevo.";

    private final SecureRandom random = new SecureRandom();

    private final UserRepository userRepository;
    private final TokenRecuperacionRepository tokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;
    private final AppProperties properties;

    @Override
    @Transactional
    public void requestReset(ForgotPasswordRequest request) {
        userRepository.findByEmail(request.email()).filter(user -> !user.isBloqueado()).ifPresent(this::sendLink);
    }

    private void sendLink(User user) {
        Instant now = Times.now();
        tokenRepository.markAllUsed(user.getId(), now);

        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        TokenRecuperacion entity = new TokenRecuperacion();
        entity.setIdUsuario(user.getId());
        entity.setTokenHash(sha256(token));
        entity.setCreadoEn(now);
        entity.setVenceEn(now.plus(TOKEN_MINUTES, ChronoUnit.MINUTES));
        tokenRepository.save(entity);

        String link = properties.frontendPublicUrl() + "/restablecer.html?token=" + token;
        emailService.queue(new EmailMessage(user.getEmail(), "Restablece tu contraseña de TicketHub", "password-reset",
                Map.of("nombre", user.getNombres(), "enlace", link, "minutos", TOKEN_MINUTES)));
    }

    @Override
    @Transactional
    public void reset(ResetPasswordRequest request) {
        Instant now = Times.now();
        TokenRecuperacion token = tokenRepository.findByTokenHash(sha256(request.token()))
                .filter(t -> t.isVigente(now))
                .orElseThrow(() -> new InvalidFieldException("token", INVALID_LINK));
        User user = userRepository.findById(token.getIdUsuario())
                .filter(u -> !u.isBloqueado())
                .orElseThrow(() -> new InvalidFieldException("token", INVALID_LINK));

        user.setPassHash(passwordEncoder.encode(request.newPassword()));
        tokenRepository.markAllUsed(user.getId(), now);
    }

    private static String sha256(String text) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }
}
