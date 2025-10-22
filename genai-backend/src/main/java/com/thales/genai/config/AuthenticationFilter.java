package com.thales.genai.config;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import io.jsonwebtoken.Claims;
import java.io.IOException;

@Component
public class AuthenticationFilter extends OncePerRequestFilter {

	private final ApiKeyProvider apiKeyProvider;
	private final JwtUtils jwtUtils;

	public AuthenticationFilter(ApiKeyProvider apiKeyProvider, JwtUtils jwtUtils) {
		this.apiKeyProvider = apiKeyProvider;
		this.jwtUtils = jwtUtils;
	}

	@Override
	protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
			throws ServletException, IOException {

		// ✅ Allow CORS preflight requests to pass through
		if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
			response.setStatus(HttpServletResponse.SC_OK);
			return;
		}

		String providedApiKey = request.getHeader("X-API-Key");
		String expectedApiKey = apiKeyProvider.getApiKey();
		boolean apiKeyValid = false; 
		String jwtHeader = request.getHeader("Authorization");

        // Normalize nulls → empty strings for safe comparison
        providedApiKey = providedApiKey == null ? "" : providedApiKey.trim();
        expectedApiKey = expectedApiKey == null ? "" : expectedApiKey.trim();

        boolean mydebug = apiKeyProvider.geDebug();
        
        if (mydebug) System.out.println("Provided X-API-Key: [" + providedApiKey + "]");
        if (mydebug) System.out.println("Expected API key from provider: [" + expectedApiKey + "]");

        // Validate presence and equality
        if (providedApiKey.isEmpty() || expectedApiKey.isEmpty() || !providedApiKey.equals(expectedApiKey)) {
            System.out.println("❌ Invalid or missing API key — rejecting request");
            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
            response.setContentType("application/json");
            response.setCharacterEncoding("UTF-8");
            response.getWriter().write("{\"error\": \"Invalid or missing API Key.\"}");
            response.getWriter().flush();
            return; // Stop filter chain
        }
        apiKeyValid = true;
		boolean jwtValid = false;
		String userEmail = null;

		if (jwtHeader != null && jwtHeader.startsWith("Bearer ")) {
			Claims claims = jwtUtils.verifyJwt(jwtHeader.substring(7));
			if (claims != null) {
				jwtValid = true;
				userEmail = claims.get("email", String.class);
				// Attach user email for controllers
				request.setAttribute("userEmail", userEmail);
			}
		}

		if (mydebug) System.out.println("apiKeyValid=" + apiKeyValid + " jwtValid=" + jwtValid);

		if (apiKeyValid || jwtValid) {
			filterChain.doFilter(request, response);
		} else {
			// Set status and JSON body
			response.setStatus(HttpServletResponse.SC_FORBIDDEN);
			response.setContentType("application/json");
			response.setCharacterEncoding("UTF-8");
			response.getWriter().write("{\"error\":\"Invalid API Key or JWT\"}");
			response.getWriter().flush();
		}
	}

	@Override
	protected boolean shouldNotFilter(HttpServletRequest request) {
		String path = request.getRequestURI();
		return path.startsWith("/public") || path.equals("/api/health");
	}
}
