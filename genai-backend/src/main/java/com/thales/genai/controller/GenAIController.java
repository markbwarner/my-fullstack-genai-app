package com.thales.genai.controller;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import org.apache.http.HttpStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import java.util.Map;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;

import com.google.cloud.vertexai.VertexAI;
import com.google.cloud.vertexai.api.Content;
import com.google.cloud.vertexai.api.GenerateContentResponse;
import com.google.cloud.vertexai.api.Part;
import com.google.cloud.vertexai.generativeai.GenerativeModel;
import com.google.cloud.vertexai.generativeai.ResponseHandler;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.thales.genai.config.ApiKeyProvider;

import io.akeyless.client.ApiClient;
import io.akeyless.client.ApiException;
import io.akeyless.client.Configuration;
import io.akeyless.client.api.V2Api;
import io.akeyless.client.model.Configure;
import io.akeyless.client.model.ConfigureOutput;
import io.akeyless.client.model.GetSecretValue;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import jakarta.servlet.http.HttpServletRequest;

import java.io.IOException;
import java.io.InputStream;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.Properties;


// This annotation enables CORS for this controller, allowing requests from your React app's origin (http://localhost:3000)
// In a production environment, you would typically restrict this to your actual frontend domain.
// The logic for CORS and security are now in seperate classes under the package of config. 
//@CrossOrigin(origins = "*")
//@CrossOrigin(origins = "http://localhost:3000")
@RestController
public class GenAIController {

	// Properties object to hold configurations loaded from 'thales-config.properties'.
	private static Properties properties;

	private final ApiKeyProvider apiKeyProvider;

    @Autowired
    public GenAIController(ApiKeyProvider apiKeyProvider) {
        this.apiKeyProvider = apiKeyProvider;
    }
    
	// Static fields for Thales configuration
	private static String THALES_METADATA;
	private static String THALES_CRDPIP;
	private static String THALES_CRDPPORT;
	private static String THALES_KEYMGRHOST;
	private static String THALES_CRDPTKN;
	private static String THALES_POLICY_TYPE;
	private static boolean THALES_SHOW_METADATA;
	private static String THALES_REVEAL_USER;
	private static String THALES_POLICY_NAME;
	private static GCPContentProcessor gcpContentProcessor;
	private static ThalesProtectRevealHelper thalesProtectRevealHelper;

	static String userfromjwt = null;
	
	// Static initializer block to load properties file, API Key, JWT Public Key,
	// and all configurations
	static {
		try (InputStream input = GenAIController.class.getClassLoader()
				.getResourceAsStream("thales-config.properties")) {
			properties = new Properties();
			if (input == null) {
				System.err.println("ERROR: Unable to find thales-config.properties. Ensure it's in the classpath.");
				throw new RuntimeException("Unable to find thales-config.properties");
			}
			properties.load(input);
			System.out.println("Thales configuration properties loaded successfully.");

		} catch (Exception ex) {
			System.err.println("ERROR: Error loading properties file: " + ex.getMessage());
			throw new RuntimeException("Error loading properties file", ex);
		}

	
		THALES_CRDPIP = System.getenv("CRDPIP");
		THALES_CRDPPORT = System.getenv().getOrDefault("CRDPPORT", "8090");

		// Load API Key from environment variable API_KEY = System.getenv("API_KEY");
		if( 
				THALES_CRDPIP == null || THALES_CRDPPORT == null || THALES_CRDPIP.isEmpty()|| THALES_CRDPPORT.isEmpty()) {
			System.err.println(
					"WARNING: CRDP related environment variables are not set. Please verify CRDP is running.");
		} else {
			System.out.println("CRDP attributes loaded successfully.");
		}

		// Load Thales configuration from properties file
		THALES_METADATA = properties.getProperty("METADATA");

		THALES_KEYMGRHOST = properties.getProperty("KEYMGRHOST");
		THALES_CRDPTKN = properties.getProperty("CRDPTKN");
		THALES_POLICY_TYPE = properties.getProperty("POLICYTYPE");
		String showmetadataStr = properties.getProperty("SHOWMETADATA");
		THALES_SHOW_METADATA = showmetadataStr != null && showmetadataStr.equalsIgnoreCase("true");
		THALES_REVEAL_USER = properties.getProperty("REVEALUSER");
		THALES_POLICY_NAME = properties.getProperty("POLICYNAME");

		// Initialize static instances of Thales helper classes
		try {
			gcpContentProcessor = new GCPContentProcessor(properties);

		// use this if  you want to use CADP Centralized. 
		//	thalesProtectRevealHelper = new ThalesCADPProtectRevealHelper(THALES_KEYMGRHOST, THALES_CRDPTKN, null,
		//			THALES_POLICY_TYPE, THALES_SHOW_METADATA);
			
			thalesProtectRevealHelper = new ThalesRestProtectRevealHelper(THALES_CRDPIP, THALES_METADATA,
					THALES_POLICY_TYPE, THALES_SHOW_METADATA,THALES_CRDPPORT );
			
			thalesProtectRevealHelper.revealUser = THALES_REVEAL_USER;
			thalesProtectRevealHelper.policyType = THALES_POLICY_TYPE;
			thalesProtectRevealHelper.policyName = THALES_POLICY_NAME;
			System.out.println("Thales helper instances initialized successfully.");
		} catch (Exception e) {
			System.err.println("ERROR: Failed to initialize Thales helper instances: " + e.getMessage());
			throw new RuntimeException("Error initializing Thales helpers", e);
		}
	}

	/* not implemented yet. 
	 * @GetMapping("/api/health") public ResponseEntity<Map<String, String>>
	 * health() { return ResponseEntity.ok(Map.of("status", "UP")); }
	 */

	/**
	 * Handles POST requests to the /api/generate-text endpoint.
	 * This method makes a call to a GenAI model and integrates
	 * with Thales APIs for data protection.
	 *
	 * @param requestBody A Map containing the 'prompt' and 'userId' strings from the frontend.
	 * @return A ResponseEntity containing the generated text or an error message.
	 * @throws IOException
	 */
	@PostMapping("/api/generate-text")
    public ResponseEntity<Map<String, String>> generateText(
            // The @RequestHeader annotation tells Spring to extract the value
            // from the 'X-API-Key' header and inject it into the 'apiKey' variable.
            @RequestHeader("X-API-Key") String apiKey,
            @RequestBody Map<String, String> requestBody,
            HttpServletRequest request) throws IOException {

		boolean mydebug = apiKeyProvider.geDebug();
        // --- API Key Validation ---
        // First, check if the provided API key is valid.
        if (apiKey == null ) {
            // If the key is missing or incorrect, return a 401 Unauthorized response.
            return ResponseEntity.status(HttpStatus.SC_UNAUTHORIZED)
                    .body(Collections.singletonMap("error", "Invalid or missing API Key."));
        }
        
        String userId = null;
        
        String userEmail = (String) request.getAttribute("userEmail");
        
        if (userEmail == null) 
        {
        	if (mydebug) System.out.println("No user email found in JWT (using app userid).");
            userId = requestBody.get("userId");
        }
        else {
        	if (mydebug) System.out.println("Authenticated user email: " + userEmail);
            userId = userEmail;
        }


        
		String prompt = requestBody.get("prompt");
		// New: Get the userId from the request body.
		

		if (prompt == null || prompt.trim().isEmpty()) {
			Map<String, String> errorResponse = new HashMap<>();
			errorResponse.put("error", "Prompt cannot be empty.");
			return ResponseEntity.badRequest().body(errorResponse);
		}
		
		// New: Handle case where userId is not provided.
		if (userId == null || userId.trim().isEmpty()) {
			Map<String, String> errorResponse = new HashMap<>();
			errorResponse.put("error", "User ID cannot be empty.");
			return ResponseEntity.badRequest().body(errorResponse);
		}

		// --- Placeholder for your actual GenAI and Thales API logic ---

		// 1. Google Cloud Vertex AI API call (similar to ThalesGCPVertexaiPromptExample.java)
		// 2. Thales CipherTrust Application Protection (CAP) APIs for sensitive data detection and protection.
		// if the prompt contains sensitive data, call CADP before sending to Vertex AI,
		// or detect sensitive data in the AI's response and protect it before sending back to the frontend.

		String generatedResponse;

		// Retrieve various configuration properties from the loaded 'thales-config.properties' file.
		String metadata = properties.getProperty("METADATA");

		String keymanagerhost = properties.getProperty("KEYMGRHOST"); // Key Manager Host for Thales.
		String crdptkn = properties.getProperty("CRDPTKN"); // CDP Token.
		String policyType = properties.getProperty("POLICYTYPE"); // Thales policy type.
		String showmetadata = properties.getProperty("SHOWMETADATA"); // Flag to indicate whether to show metadata.
		// Old: String revealuser = properties.getProperty("REVEALUSER"); // User for reveal operations.
		System.out.println(" user " + userId);
		String projectId = apiKeyProvider.getProjectID();
		String location =  apiKeyProvider.getModelLocation();
		String modelName = apiKeyProvider.getModelName();
		
		// Convert showmetadata string to a boolean.
		boolean showmeta = showmetadata.equalsIgnoreCase("true");

		// Initialize GCPContentProcessor with loaded properties. This processor is responsible
		// for preparing the content before sending it to Thales ProtectReveal.
		GCPContentProcessor cp = new GCPContentProcessor(properties);

		// Set reveal user, policy type, and policy name on the ThalesProtectRevealHelper instance.
		thalesProtectRevealHelper.revealUser = userId; // New: Using the userId from the request body.
		thalesProtectRevealHelper.policyType = policyType;
		thalesProtectRevealHelper.policyName = properties.getProperty("POLICYNAME");
		if (mydebug) System.out.println("Original prompt: " + prompt); // Print the processed prompt.

		// 1. Get the processed prompt value. This line was already present in the original code.
		String newPrompt = cp.processText(projectId, prompt.toLowerCase(), thalesProtectRevealHelper);
		if (mydebug) System.out.println("Processed prompt: " + newPrompt); // Print the processed prompt.

		// Send the processed prompt to the Vertex AI Gemini model and get the response.
		//generatedResponse = textInput(projectId, location, modelName, newPrompt);
		generatedResponse = textInputWithPrependPrompt(projectId, location, modelName, newPrompt);
		if (mydebug) System.out.println("Model output: " + generatedResponse); // Print the model's response.

		//This is to force sensitive data comming back from LLM.  
		//CRDP will either mask it or reveal it depending on userid
		//Normally you would NOT call processText.  To simulate an fine tuned LLM we have to simulate what the fine tuned data format
		//would be so we have to call processText.  
		//If you are expecting sensitive data in the LLM that has NOT been protected then you would call processText. 
		//Modify the response map to include both the main response and forcing sensitive data to the output. 
		//generatedResponse = generatedResponse + " mbw@aol.com";
		//String newPromptchnge = cp.processText(projectId, generatedResponse.toLowerCase(), thalesProtectRevealHelper);
		//generatedResponse = cp.decryptLine(newPromptchnge, thalesProtectRevealHelper);

		Map<String, String> response = new HashMap<>();
		response.put("generatedText", generatedResponse); 
		response.put("newPrompt", newPrompt); // This is the content that was sent to the LLM.

		return ResponseEntity.ok(response);
	}
	

	  public static String textInputWithPrependPrompt(String projectId, String location, String modelName, String textPrompt)
	            throws IOException {
	        // Initialize client that will be used to send requests.
	        try (VertexAI vertexAI = new VertexAI(projectId, location)) {
	            // Create a GenerativeModel instance.
	            GenerativeModel model = new GenerativeModel(modelName, vertexAI);

	            // Define the instructions you want the model to follow.
	            String systemInstructions = "Do not try to interpret any values that look like Base64 or encoded data like those starting with RU5DbmJy- RU5DY2hhcg==-";

	            // Prepend the instructions to the user's prompt.
	            String combinedPrompt = systemInstructions + "\n\n" + textPrompt;

	            // Generate content using the combined prompt.
	            GenerateContentResponse response = model.generateContent(combinedPrompt);

	            // Extract the text content from the model's response.
	            String output = ResponseHandler.getText(response);
	            return output;
	        }
	    }
	  
	public static String textInputWithSystemPrompt(String projectId, String location, String modelName, String textPrompt)
            throws IOException {
        // Initialize client that will be used to send requests.
        try (VertexAI vertexAI = new VertexAI(projectId, location)) {
            // Create a GenerativeModel instance.
            GenerativeModel model = new GenerativeModel(modelName, vertexAI);

            // Define the system prompt content.
            Content systemPrompt = Content.newBuilder()
                    .setRole("system")
                    .addParts(Part.newBuilder().setText("Do not try to interpret any values that look like Base64 or encoded data like those starting with RU5DbmJy- RU5DY2hhcg==-"))
                    .build();

            // Define the user prompt content.
            Content userPrompt = Content.newBuilder()
                    .setRole("user")
                    .addParts(Part.newBuilder().setText(textPrompt))
                    .build();

            // Create a list of content objects, starting with the system prompt.
            List<Content> contents = Arrays.asList(systemPrompt, userPrompt);

            // Generate content using the list of contents.
            GenerateContentResponse response = model.generateContent(contents);

            // Extract the text content from the model's response.
            String output = ResponseHandler.getText(response);
            return output;
        }
    }

	/**
	 * Passes the provided text input to the Gemini model and returns the text-only response.
	 *
	 * @param projectId The Google Cloud project ID.
	 * @param location The Google Cloud region.
	 * @param modelName The name of the generative model (e.g., "gemini-pro").
	 * @param textPrompt The text prompt to send to the model.
	 * @return The text-only response from the Gemini model.
	 * @throws IOException if an I/O error occurs during API calls.
	 */
	public static String textInput(String projectId, String location, String modelName, String textPrompt)
			throws IOException {
		// Initialize client that will be used to send requests. This client only needs
		// to be created once, and can be reused for multiple requests.
		try (VertexAI vertexAI = new VertexAI(projectId, location)) {
			// Create a GenerativeModel instance with the specified model name and Vertex AI client.
			GenerativeModel model = new GenerativeModel(modelName, vertexAI);

			// Generate content using the provided text prompt.
			GenerateContentResponse response = model.generateContent(textPrompt);
			// Extract the text content from the model's response.
			String output = ResponseHandler.getText(response);
			return output;
		}
	}
}