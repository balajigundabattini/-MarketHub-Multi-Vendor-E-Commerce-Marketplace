
package com.markethub.identity.application;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class GoogleTokenVerifier {

        private static final String GOOGLE_JWK_SET_URI = "https://www.googleapis.com/oauth2/v3/certs";

        private static final String GOOGLE_ISSUER = "https://accounts.google.com";

        private final JwtDecoder jwtDecoder;
        private final String clientId;

        public GoogleTokenVerifier(
                        @Value("${app.google.client-id:}") String clientId) {

                this.clientId = clientId;

                System.out.println(
                                "Google Client ID configured: "
                                                + (clientId != null && !clientId.isBlank()));

                NimbusJwtDecoder decoder = NimbusJwtDecoder
                                .withJwkSetUri(GOOGLE_JWK_SET_URI)
                                .build();

                decoder.setJwtValidator(
                                JwtValidators.createDefaultWithIssuer(GOOGLE_ISSUER));

                this.jwtDecoder = decoder;
        }

        public GoogleUser verify(String idToken) {

                if (idToken == null || idToken.isBlank()) {
                        throw new IllegalArgumentException("Google ID token is required");
                }

                if (clientId == null || clientId.isBlank()) {
                        throw new IllegalStateException(
                                        "Google OAuth client ID is not configured");
                }

                try {
                        Jwt jwt = jwtDecoder.decode(idToken);

                        List<String> audiences = jwt.getAudience();

                        if (audiences == null || !audiences.contains(clientId)) {
                                throw new IllegalArgumentException(
                                                "Google token audience is invalid");
                        }

                        String subject = jwt.getSubject();
                        String email = jwt.getClaimAsString("email");
                        String name = jwt.getClaimAsString("name");
                        Boolean emailVerified = jwt.getClaimAsBoolean("email_verified");

                        if (subject == null || subject.isBlank()) {
                                throw new IllegalArgumentException(
                                                "Google user ID is missing");
                        }

                        if (email == null || email.isBlank()) {
                                throw new IllegalArgumentException(
                                                "Google email is missing");
                        }

                        if (!Boolean.TRUE.equals(emailVerified)) {
                                throw new IllegalArgumentException(
                                                "Google email is not verified");
                        }

                        return new GoogleUser(subject, email, name);

                } catch (JwtException | IllegalArgumentException ex) {
                        throw new ResponseStatusException(
                                        HttpStatus.BAD_REQUEST,
                                        "Invalid Google ID token");
                }
        }

        public record GoogleUser(
                        String subject,
                        String email,
                        String name) {
        }
}
