package kz.kbtu.roombook.auth;

import kz.kbtu.roombook.config.RsaKeyProperties;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Clock;

@Service
public class TokenService {

    private final JwtEncoder encoder;
    private final RsaKeyProperties props;
    private final Clock clock;

    public TokenService(JwtEncoder encoder, RsaKeyProperties props, Clock clock) {
        this.encoder = encoder;
        this.props = props;
        this.clock = clock;
    }

    public TokenResponse issue(Authentication auth) {
        var now = clock.instant();
        var claims = JwtClaimsSet.builder()
                .issuer(props.issuer())
                .subject(auth.getName())
                .issuedAt(now)
                .expiresAt(now.plus(props.ttl()))
                .claim("roles", auth.getAuthorities().stream().map(GrantedAuthority::getAuthority).filter(a -> a.startsWith("ROLE_")).toList())
                .build();
        var token = encoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();
        return new TokenResponse(token, "Bearer", props.ttl().toSeconds());
    }
}
