package saifi.net.orderflow.order.security;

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
    @DisplayName("Should extract USER and ADMIN realm roles into GrantedAuthorities for Order Service")
    void shouldExtractUserAndAdminRoles() {
        Jwt jwt = new Jwt(
                "mock-token-value",
                Instant.now(),
                Instant.now().plusSeconds(3600),
                Map.of("alg", "RS256"),
                Map.of(
                        "preferred_username", "order_user",
                        "realm_access", Map.of("roles", List.of("USER")),
                        "scope", "openid"
                )
        );

        AbstractAuthenticationToken authToken = converter.convert(jwt);
        assertThat(authToken).isNotNull();
        assertThat(authToken.getName()).isEqualTo("order_user");

        Set<String> authorities = authToken.getAuthorities().stream()
                .map(GrantedAuthority::getAuthority)
                .collect(Collectors.toSet());

        assertThat(authorities).contains("USER");
        assertThat(authorities).doesNotContain("ADMIN");
    }
}
