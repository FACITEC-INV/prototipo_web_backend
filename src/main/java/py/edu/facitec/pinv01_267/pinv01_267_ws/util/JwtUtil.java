package py.edu.facitec.pinv01_267.pinv01_267_ws.util;

import java.util.Date;
import java.util.UUID;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.UserDto;

@Component
public class JwtUtil {
    @Value("${jwt.secret}")
    private String secret;

    @Value("${jwt.expiration}")
    private long expirationMs;

    @Value("${jwt.device-expiration}")
    private long deviceExpirationMs;

    public String generateToken(UserDto userDto) {
        return Jwts.builder()
                .subject(userDto.getUsername())
                .claim("fullName", userDto.getFullName())
                .claim("role", userDto.getRole())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + expirationMs))
                .signWith(getSecretKey())
                .compact();
    }

    public String generateDeviceToken(UUID dispositivoId) {
        if (dispositivoId == null) {
            throw new IllegalArgumentException("El id del dispositivo es obligatorio");
        }
        return Jwts.builder()
                .subject(dispositivoId.toString())
                .claim(TokenConstants.TYPE_CLAIM, TokenConstants.DEVICE_TYPE)
                // El jti evita que dos emisiones dentro del mismo segundo sean idénticas.
                .id(UUID.randomUUID().toString())
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + deviceExpirationMs))
                .signWith(getSecretKey())
                .compact();
    }

    public String extractUsername(String token) {
        return parseClaims(token).getSubject();
    }

    public boolean validateToken(String token, UserDetails userDetails) {
        return extractUsername(token).equals(userDetails.getUsername()) && !isTokenExpired(token);
    }

    public Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(getSecretKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    /**
     * Lee los claims verificando la firma, pero tolerando que el token esté vencido.
     * Se usa para renovar credenciales a partir de un JWT vencido.
     */
    public Claims parseClaimsAllowingExpiration(String token) {
        try {
            return parseClaims(token);
        } catch (ExpiredJwtException e) {
            return e.getClaims();
        }
    }

    public boolean isDeviceToken(String token) {
        try {
            return isDeviceClaims(parseClaimsAllowingExpiration(token));
        } catch (JwtException | IllegalArgumentException e) {
            return false;
        }
    }

    public UUID extractDeviceId(String token) {
        Claims claims = parseClaimsAllowingExpiration(token);
        if (!isDeviceClaims(claims)) {
            throw new MalformedJwtException("El token no es de dispositivo");
        }
        return UUID.fromString(claims.getSubject());
    }

    /**
     * Valida firma, expiración y tipo de dispositivo. Lanza ExpiredJwtException
     * cuando el token venció pero su firma es válida.
     */
    public void validateDeviceToken(String token) {
        Claims claims = parseClaims(token);
        if (!isDeviceClaims(claims)) {
            throw new MalformedJwtException("El token no es de dispositivo");
        }
        UUID.fromString(claims.getSubject());
    }

    private boolean isDeviceClaims(Claims claims) {
        return TokenConstants.DEVICE_TYPE.equals(claims.get(TokenConstants.TYPE_CLAIM, String.class));
    }

    private boolean isTokenExpired(String token) {
        Date expirationDate = parseClaims(token).getExpiration();
        return expirationDate.before(new Date());
    }

    private SecretKey getSecretKey() {
        byte[] keyBytes = Decoders.BASE64.decode(secret);
        return Keys.hmacShaKeyFor(keyBytes);
    }
}
