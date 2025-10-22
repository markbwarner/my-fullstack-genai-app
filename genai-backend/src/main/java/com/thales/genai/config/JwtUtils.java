package com.thales.genai.config;


import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import java.security.PublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.security.KeyFactory;
import java.util.Base64;
import org.springframework.stereotype.Component;

@Component
public class JwtUtils {

    private final ApiKeyProvider apiKeyProvider;

    public JwtUtils(ApiKeyProvider apiKeyProvider) {
        this.apiKeyProvider = apiKeyProvider;
    }

	/**
	 * Verifies the provided JWT using the loaded public key.
	 *
	 * @param jwtToken The JWT string to verify.
	 * @return true if the JWT is valid, false otherwise.
	 */
    public Claims verifyJwt(String jwtToken) {
        if (apiKeyProvider.getJwtPublicKey() == null) {
            System.err.println("❌ JWT Public Key not configured. Cannot verify JWT.");
            return null;
        }

        try {
            // Parse and verify the JWT signature once
            Jws<Claims> jws = Jwts.parser()
                    .verifyWith(apiKeyProvider.getJwtPublicKey())
                    .build()
                    .parseSignedClaims(jwtToken);

            // If we reach here, the signature is valid
            Claims claims = jws.getPayload();
            // Optionally log some details for debugging:
            // System.out.println("✅ JWT verified for subject: " + claims.getSubject());

            return claims;

        } catch (JwtException e) {
            // This includes signature invalid, expired, malformed, etc.
            System.err.println("❌ JWT verification failed: " + e.getMessage());
            return null;

        } catch (Exception e) {
            System.err.println("⚠️ Unexpected error during JWT verification: " + e.getMessage());
            return null;
        }
    }

	
	/*
	 * public Claims parseJwt(String jwtToken) { try { String publicKeyStr =
	 * apiKeyProvider.getJwtPublicKey() .replace("-----BEGIN PUBLIC KEY-----", "")
	 * .replace("-----END PUBLIC KEY-----", "") .replaceAll("\\s+", "");
	 * 
	 * byte[] keyBytes = Base64.getDecoder().decode(publicKeyStr);
	 * X509EncodedKeySpec spec = new X509EncodedKeySpec(keyBytes); PublicKey
	 * publicKey = KeyFactory.getInstance("RSA").generatePublic(spec);
	 * 
	 * // Parse and validate JWT return Jwts.parser() .verifyWith(publicKey)
	 * .build() .parseSignedClaims(jwtToken) .getPayload();
	 * 
	 * } catch (JwtException e) { System.err.println("JWT verification failed: " +
	 * e.getMessage()); return null; } catch (Exception e) {
	 * System.err.println("Unexpected error verifying JWT: " + e.getMessage());
	 * return null; } }
	 */

	/**
	 * Parses a PEM-encoded public key string into a PublicKey object.
	 *
	 * @param pemString The PEM-encoded public key string (including BEGIN/END
	 *                  headers).
	 * @return The PublicKey object.
	 * @throws Exception if parsing fails.
	 */
	private static PublicKey parsePublicKeyFromPem(String pemString) throws Exception {
		// String publicKeyPEM = pemString.replace("-----BEGIN PUBLIC KEY-----", "")
		// .replace("-----END PUBLIC KEY-----", "").replaceAll("\\s", ""); // Remove all
		// whitespace, including
		// newlines

		byte[] decoded = Base64.getDecoder().decode(pemString);
		X509EncodedKeySpec spec = new X509EncodedKeySpec(decoded);
		KeyFactory kf = KeyFactory.getInstance("RSA"); // Assuming RSA keys as per your JWT provider
		return kf.generatePublic(spec);
	}
}
