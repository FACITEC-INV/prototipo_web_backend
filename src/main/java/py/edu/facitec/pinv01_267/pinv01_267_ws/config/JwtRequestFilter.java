package py.edu.facitec.pinv01_267.pinv01_267_ws.config;

import java.io.IOException;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import io.jsonwebtoken.ExpiredJwtException;
import io.micrometer.common.lang.NonNull;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import py.edu.facitec.pinv01_267.pinv01_267_ws.services.UserDetailsServiceImpl;
import py.edu.facitec.pinv01_267.pinv01_267_ws.util.JwtUtil;
import py.edu.facitec.pinv01_267.pinv01_267_ws.util.TokenConstants;

@Component
public class JwtRequestFilter extends OncePerRequestFilter {
    @Autowired
    private JwtUtil jwtUtil;
    @Autowired
    private UserDetailsServiceImpl userDetailsService;

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain chain
        ) throws ServletException, IOException {

        final String authHeader = request.getHeader("Authorization");
        String jwt = (authHeader != null && authHeader.startsWith("Bearer "))
            ? authHeader.substring(7)
            : null;

        if (jwt != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            try {
                if (jwtUtil.isDeviceToken(jwt)) {
                    authenticateDevice(jwt, request);
                } else if (isDeviceTransaction(request)) {
                    request.setAttribute(TokenConstants.AUTH_ERROR_ATTRIBUTE, TokenConstants.TOKEN_INVALID);
                } else {
                    authenticateUser(jwt, request);
                }
            } catch (ExpiredJwtException e) {
                request.setAttribute(TokenConstants.AUTH_ERROR_ATTRIBUTE, TokenConstants.TOKEN_EXPIRED);
            } catch (Exception e) {
                request.setAttribute(TokenConstants.AUTH_ERROR_ATTRIBUTE, TokenConstants.TOKEN_INVALID);
            }
        }

        chain.doFilter(request, response);
    }

    private void authenticateDevice(String jwt, HttpServletRequest request) {
        // Renewal verifies signature and DEVICE type but accepts the previous expiry.
        // All other device operations still require an unexpired token.
        if (!isRefreshRequest(request)) {
            jwtUtil.validateDeviceToken(jwt);
        }
        UUID deviceId = jwtUtil.extractDeviceId(jwt);
        UsernamePasswordAuthenticationToken authToken = new UsernamePasswordAuthenticationToken(
                deviceId.toString(),
                null,
                List.of(new SimpleGrantedAuthority(TokenConstants.ROLE_DEVICE)));
        authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
        SecurityContextHolder.getContext().setAuthentication(authToken);
    }

    private void authenticateUser(String jwt, HttpServletRequest request) {
        String username = jwtUtil.extractUsername(jwt);
        UserDetails userDetails = userDetailsService.loadUserByUsername(username);
        if (jwtUtil.validateToken(jwt, userDetails)) {
            UsernamePasswordAuthenticationToken authToken =
                    new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
            authToken.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
            SecurityContextHolder.getContext().setAuthentication(authToken);
        }
    }

    private boolean isDeviceTransaction(HttpServletRequest request) {
        String path = localPath(request);
        String method = request.getMethod();
        return ("GET".equals(method) && path.startsWith("/api/sync/"))
            || ("POST".equals(method) && ("/api/sync/status".equals(path)
                || "/api/readings/add".equals(path)
                || TokenConstants.REFRESH_PATH.equals(path)));
    }

    private boolean isRefreshRequest(HttpServletRequest request) {
        return "POST".equals(request.getMethod()) && TokenConstants.REFRESH_PATH.equals(localPath(request));
    }

    private String localPath(HttpServletRequest request) {
        String contextPath = request.getContextPath();
        String uri = request.getRequestURI();
        return uri.startsWith(contextPath) ? uri.substring(contextPath.length()) : uri;
    }
}
