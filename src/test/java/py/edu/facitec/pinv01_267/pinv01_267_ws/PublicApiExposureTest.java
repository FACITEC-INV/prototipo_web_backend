package py.edu.facitec.pinv01_267.pinv01_267_ws;

import static org.assertj.core.api.Assertions.assertThat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.*;
import org.springframework.test.context.ActiveProfiles;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import py.edu.facitec.pinv01_267.pinv01_267_ws.dto.UserDto;
import py.edu.facitec.pinv01_267.pinv01_267_ws.model.Device;
import py.edu.facitec.pinv01_267.pinv01_267_ws.repository.DeviceRepository;
import py.edu.facitec.pinv01_267.pinv01_267_ws.util.JwtUtil;
import py.edu.facitec.pinv01_267.pinv01_267_ws.util.TokenConstants;

@ActiveProfiles("contract")
@EnabledIfSystemProperty(named = "contract.integration", matches = "true")
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class PublicApiExposureTest {
  @Autowired TestRestTemplate http;
  @Autowired DeviceRepository devices;
  @Autowired JwtUtil jwt;
  @Value("${jwt.secret}") String secret;
  private final List<UUID> createdDevices = new ArrayList<>();

  @AfterEach void cleanup() { createdDevices.forEach(devices::deleteById); }

  private UUID device() {
    Device device = new Device();
    device.setRiverName("Refresh contract test");
    device.setLocation("test_" + UUID.randomUUID());
    device.setSyncIntervalMinutes(2);
    UUID id = devices.save(device).getId();
    createdDevices.add(id);
    return id;
  }

  private String userToken() {
    UserDto user = new UserDto();
    user.setUsername("contract_admin");
    user.setFullName("Contract Admin");
    user.setRole("ROOT");
    return jwt.generateToken(user);
  }

  private HttpHeaders headers(String token) {
    HttpHeaders headers = new HttpHeaders();
    headers.setContentType(MediaType.APPLICATION_JSON);
    if (token != null) headers.setBearerAuth(token);
    return headers;
  }

  private ResponseEntity<Map> refresh(String token, UUID id) {
    return http.postForEntity(TokenConstants.REFRESH_PATH,
        new HttpEntity<>(Map.of("deviceId", id.toString()), headers(token)), Map.class);
  }

  @Test void publicSwaggerContainsOnlyEnglishReadEndpoints() {
    var response = http.getForEntity("/api/api-docs", Map.class);
    assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK);
    Map<?, ?> paths = (Map<?, ?>) response.getBody().get("paths");
    assertThat(paths.keySet()).hasSize(2);
    assertThat(paths.containsKey("/api/devices/all")).isTrue();
    assertThat(paths.containsKey("/api/readings/averages")).isTrue();
    assertThat(paths.containsKey(TokenConstants.REFRESH_PATH)).isFalse();
    Map<?, ?> components = (Map<?, ?>) response.getBody().get("components");
    Map<?, ?> schemas = (Map<?, ?>) components.get("schemas");
    assertThat(schemas.containsKey("RefreshTokenRequestDto")).isFalse();
  }

  @Test void removedLegacyEndpointsReturn404() {
    var headers = headers(userToken());
    for (String path : List.of("/api/dispositivos/all", "/api/lecturas/promedios?year=2026&ubicacion=test",
        "/api/readings/promedios?year=2026&location=test", "/api/admin/dispositivos/all",
        "/api/admin/suscripciones/all")) {
      assertThat(http.exchange(path, HttpMethod.GET, new HttpEntity<>(headers), String.class).getStatusCode())
          .as(path).isEqualTo(HttpStatus.NOT_FOUND);
    }
    for (String path : List.of("/api/lecturas/add", "/api/suscripciones/save")) {
      assertThat(http.exchange(path, HttpMethod.POST, new HttpEntity<>(Map.of(), headers), String.class).getStatusCode())
          .as(path).isEqualTo(HttpStatus.NOT_FOUND);
    }
  }

  @Test void refreshRejectsAnonymousMalformedUserAndUnknownDeviceTokens() {
    UUID id = device();
    assertThat(refresh(null, id).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    assertThat(refresh("invalid", id).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    assertThat(refresh(userToken(), id).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    UUID unknown = UUID.randomUUID();
    assertThat(refresh(jwt.generateDeviceToken(unknown), unknown).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    String otherSignature = Jwts.builder().subject(id.toString()).claim("type", "DEVICE")
        .expiration(new Date(System.currentTimeMillis() + 60000))
        .signWith(Keys.hmacShaKeyFor(new byte[32])).compact();
    assertThat(refresh(otherSignature, id).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
  }

  @Test void refreshRequiresMatchingDeviceAndAllowsVerifiedExpiredCredential() {
    UUID id = device();
    assertThat(refresh(jwt.generateDeviceToken(id), UUID.randomUUID()).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    var valid = refresh(jwt.generateDeviceToken(id), id);
    assertThat(valid.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(valid.getBody().get("success")).isEqualTo(true);
    assertThat(valid.getBody().get("data")).isInstanceOf(String.class);
    String expired = Jwts.builder().subject(id.toString()).claim("type", "DEVICE")
        .issuedAt(new Date(System.currentTimeMillis() - 120000))
        .expiration(new Date(System.currentTimeMillis() - 60000))
        .signWith(Keys.hmacShaKeyFor(Decoders.BASE64.decode(secret))).compact();
    var renewed = refresh(expired, id);
    assertThat(renewed.getStatusCode()).isEqualTo(HttpStatus.OK);
    assertThat(renewed.getBody().get("success")).isEqualTo(true);
    assertThat(http.exchange("/api/sync/" + id, HttpMethod.GET,
        new HttpEntity<>(headers(expired)), String.class).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
  }
}
