package foodbridge.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class JwtTokenProviderTest {

    private JwtTokenProvider jwtTokenProvider;

    @BeforeEach
    void setUp() {
        JwtProperties props = mock(JwtProperties.class);
        when(props.getSecret()).thenReturn("my-very-secret-key-that-is-at-least-32-characters-long-for-hs256");
        when(props.getExpirationMs()).thenReturn(86400000L);
        jwtTokenProvider = new JwtTokenProvider(props);
    }

    @Test
    void shouldGenerateValidToken() {
        UUID userId = UUID.randomUUID();
        String email = "test@foodbridge.com";

        String token = jwtTokenProvider.generateToken(userId, email);

        assertThat(token).isNotNull();
        assertThat(jwtTokenProvider.validateToken(token)).isTrue();
        assertThat(jwtTokenProvider.getUserIdFromToken(token)).isEqualTo(userId);
        assertThat(jwtTokenProvider.getEmailFromToken(token)).isEqualTo(email);
    }

    @Test
    void shouldRejectInvalidToken() {
        assertThat(jwtTokenProvider.validateToken("invalid.token.here")).isFalse();
    }

    @Test
    void shouldRejectEmptyToken() {
        assertThat(jwtTokenProvider.validateToken("")).isFalse();
    }
}
