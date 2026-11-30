package saifi.net.orderflow.customer.security;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

class JwtAuthConverterTest {

    private final JwtAuthConverter converter = new JwtAuthConverter();

    @Test
    @DisplayName("Should extract ADMIN and USER realm roles into GrantedAuthorities")
    void shouldExtractRealmRoles() {
        Jwt jwt = new Jwt(
                "mock-token-value",
                Instant.now(),
                Instant.now().plusSeconds(3600),
                Map.of("alg", "RS256"),
                Map.of(
                        "preferred_username", "admin_saifi",
                        "realm_access", Map.of("roles", List.of("ADMIN", "USER", "offline_access")),
                        "scope", "openid profile email"
                )
        );

        AbstractAuthenticationToken authToken = converter.convert(jwt);
        assertThat(authToken).isNotNull();
        assertThat(authToken.getName()).isEqualTo("admin_saifi");

        Set<String> authorities = authToken.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());

        assertThat(authorities).contains("ADMIN", "USER");
    }

    @Test
    @DisplayName("Should handle JWT with empty realm_access gracefully")
    void shouldHandleEmptyRealmAccess() {
        Jwt jwt = new Jwt(
                "mock-token-value",
                Instant.now(),
                Instant.now().plusSeconds(3600),
                Map.of("alg", "RS256"),
                Map.of(
                        "preferred_username", "anonymous_user",
                        "scope", "read"
                )
        );

        AbstractAuthenticationToken authToken = converter.convert(jwt);
        assertThat(authToken).isNotNull();
        assertThat(authToken.getName()).isEqualTo("anonymous_user");

        Set<String> authorities = authToken.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());

        // Contains default scope authority
        assertThat(authorities).contains("SCOPE_read");
    }
}
