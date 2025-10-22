package com.thales.genai.config;

import org.springframework.stereotype.Component;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

import io.akeyless.client.ApiClient;
import io.akeyless.client.ApiException;
import io.akeyless.client.Configuration;
import io.akeyless.client.api.V2Api;
import io.akeyless.client.model.Configure;
import io.akeyless.client.model.ConfigureOutput;
import io.akeyless.client.model.GetSecretValue;

import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;

@Component
public class ApiKeyProvider {

	private static String CSM_ACCESSID;
	private static String CSM_ACCESSKEY;
	private static String CSM_SECRET;
	private static String CSM_URL;

	// Static fields for Vertex AI configuration
	private static String VERTEXAI_LOCATION;
	private static String VERTEXAI_MODEL_NAME;
	private static String PROJECT_ID;
	
    private static String apiKey = null;
    private static PublicKey jwtPublicKey = null;
    private static boolean mydebug = false;

    public ApiKeyProvider() throws ApiException {

		VERTEXAI_LOCATION = System.getenv("VERTEXAI_LOCATION");
		VERTEXAI_MODEL_NAME = System.getenv("VERTEXAI_MODEL_NAME");
		PROJECT_ID = System.getenv("PROJECTID");

		mydebug = "true".equalsIgnoreCase(System.getenv().getOrDefault("MYDEBUG", "false"));
		// Load CSM info from environment variables
		CSM_ACCESSID = System.getenv("CSM_ACCESSID");
		CSM_ACCESSKEY = System.getenv("CSM_ACCESSKEY");
		CSM_SECRET = System.getenv("CSM_SECRET");
		CSM_URL = System.getenv("CSM_URL");
		
		if (CSM_ACCESSID == null || CSM_ACCESSKEY == null || CSM_SECRET == null || CSM_URL == null
				|| VERTEXAI_LOCATION == null || VERTEXAI_MODEL_NAME == null || PROJECT_ID == null
				 || CSM_ACCESSID.isEmpty() || CSM_ACCESSKEY.isEmpty() || CSM_SECRET.isEmpty()
				|| CSM_URL.isEmpty() || VERTEXAI_LOCATION.isEmpty() || VERTEXAI_MODEL_NAME.isEmpty()
				|| PROJECT_ID.isEmpty() ) {
			System.err.println(
					"WARNING: CSM related environment variables are not set. API key authentication will not work.");
		} else {
			System.out.println("API_KEY loaded successfully.");
		}

		
	    Configure configureBody = new Configure();
	    configureBody.accessId(CSM_ACCESSID).accessKey(CSM_ACCESSKEY);

	    ConfigureOutput out;
	    ApiClient defaultClient = Configuration.getDefaultApiClient();
	    defaultClient.setBasePath(CSM_URL);
	    V2Api apiInstance = new V2Api(defaultClient);

	    out = apiInstance.configure(configureBody);
	    String token = out.getToken();

	    GetSecretValue body = new GetSecretValue();
	    List<String> names = new ArrayList<String>();
	    names.add(CSM_SECRET);
	    names.add(VERTEXAI_LOCATION); // Assuming these are secrets, otherwise load from env
	    names.add(VERTEXAI_MODEL_NAME); // Assuming these are secrets
	    names.add(PROJECT_ID); // Assuming these are secrets

	    body.setToken(token);
	    body.setNames(names);
	    
	    Map<String, Object> result = apiInstance.getSecretValue(body);
	    Gson gson = new Gson();

	    for (Map.Entry<String, Object> entry : result.entrySet()) {
	        String secretKey = entry.getKey();
	        Object secretValueObject = entry.getValue();

	        if (secretValueObject instanceof String) {
	            String stringValue = (String) secretValueObject;

	            if (secretKey.equals(CSM_SECRET)) {
	                try {
	                    JsonObject jsonObject = gson.fromJson(stringValue, JsonObject.class);
	                    if (jsonObject.entrySet().iterator().hasNext()) {
	                        Map.Entry<String, com.google.gson.JsonElement> secretEntry = jsonObject.entrySet().iterator().next();
	                        String extractedKey = secretEntry.getKey();
	                        String extractedValue = secretEntry.getValue().getAsString();
	                        this.apiKey = extractedKey;
	                        this.jwtPublicKey = parsePublicKeyFromPem(extractedValue);
	                        System.out.println("CSM secrets loaded and parsed successfully.");
	                    }
	                } catch (Exception e) {
	                    System.err.println("Error parsing JSON for secret '" + secretKey + "': " + e.getMessage());
	                }
	            } else if (secretKey.equals(VERTEXAI_LOCATION)) {
	                VERTEXAI_LOCATION = stringValue;
	                System.out.println("Vertex AI location loaded successfully.");
	            } else if (secretKey.equals(VERTEXAI_MODEL_NAME)) {
	                VERTEXAI_MODEL_NAME = stringValue;
	                System.out.println("Vertex AI model name loaded successfully.");
	            } else if (secretKey.equals(PROJECT_ID)) {
	                PROJECT_ID = stringValue;
	                System.out.println("Project ID loaded successfully.");
	            }

	        } else {
	            System.out.println("The Secret Path is: " + secretKey + " | Value (non-string/non-JSON): " + secretValueObject);
	        }
	    }

        if (apiKey == null) {
            throw new IllegalStateException("API Key  not configured.");
        }
        
  //      if (apiKey == null || jwtPublicKey == null) {
  //          throw new IllegalStateException("API Key or JWT public key not configured.");
  //      }
    }
    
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

	public String getModelLocation() {
		return VERTEXAI_LOCATION;
	}
	
	public String getModelName() {
		return VERTEXAI_MODEL_NAME;
	}
	
	public String getProjectID() {
		return PROJECT_ID;
	}
    public String getApiKey() {
        return apiKey;
    }

    public boolean geDebug() {
        return mydebug;
    }
    
    public PublicKey getJwtPublicKey() {
        return jwtPublicKey;
    }

    // Optional: Wipe sensitive values if object is destroyed
    @Override
    protected void finalize() throws Throwable {
        super.finalize();
        // overwrite references
    }
}
