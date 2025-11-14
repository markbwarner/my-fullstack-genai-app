package com.thales.genai.controller;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;
import org.apache.http.HttpStatus;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;

import java.util.Map;
import java.util.Optional;
import java.util.ArrayList;
import java.util.Arrays;

import java.util.Collections;
import java.util.HashMap;
import java.util.List;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.cloud.vertexai.VertexAI;
import com.google.cloud.vertexai.api.Content;
import com.google.cloud.vertexai.api.GenerateContentResponse;
import com.google.cloud.vertexai.api.Part;
import com.google.cloud.vertexai.generativeai.GenerativeModel;
import com.google.cloud.vertexai.generativeai.ResponseHandler;

import com.thales.genai.config.ApiKeyProvider;
import com.thales.genai.db.VectorDbHelper;

import jakarta.servlet.http.HttpServletRequest;

import java.io.IOException;
import java.io.InputStream;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.spec.X509EncodedKeySpec;
import java.util.Properties;

import com.thales.genai.service.WeatherInternalService;
import com.thales.genai.dto.AccountInfo;
import com.thales.genai.dto.WeatherResponse; // Make sure to import this
import com.thales.genai.model.VectorResult;
import com.google.genai.types.EmbedContentConfig;
import com.google.genai.types.GenerateContentConfig;

// This annotation enables CORS for this controller, allowing requests from your React app's origin (http://localhost:3000)
// In a production environment, you would typically restrict this to your actual frontend domain.
// The logic for CORS and security are now in seperate classes under the package of config. 
//@CrossOrigin(origins = "*")
//@CrossOrigin(origins = "http://localhost:3000")
@RestController
public class GenAIController {

	// Properties object to hold configurations loaded from
	// 'thales-config.properties'.
	private static Properties properties;

	private final ApiKeyProvider apiKeyProvider;

	private final WeatherInternalService weatherInternalService;

	private final RestTemplate restTemplate; // You may already have this

	private static String SUPPORTCASECOMMENTS = " I really like this product but quality is not good. I opened support case 54324 please contact me at 781-444-3424 ";

	private static String FAVORITEPRODUCT = " CAMPING GEAR ";

//	@Autowired
//	public GenAIController(ApiKeyProvider apiKeyProvider) {
//		this.apiKeyProvider = apiKeyProvider;
//	}
	@Autowired
	public GenAIController(ApiKeyProvider apiKeyProvider, WeatherInternalService weatherInternalService,
			RestTemplate restTemplate // Injecting the RestTemplate bean directly
	) {
		this.apiKeyProvider = apiKeyProvider;
		this.weatherInternalService = weatherInternalService;
		this.restTemplate = restTemplate;
		// Optionally, print a confirmation that the RestTemplate is available
		System.out.println("GenaiController initialized successfully. RestTemplate available.");
	}

	/**
	 * Example endpoint to verify the controller is working.
	 */
	@GetMapping("/status")
	public ResponseEntity<String> getStatus() {
		return ResponseEntity.ok("GenaiController is operational.");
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
		if (THALES_CRDPIP == null || THALES_CRDPPORT == null || THALES_CRDPIP.isEmpty() || THALES_CRDPPORT.isEmpty()) {
			System.err
					.println("WARNING: CRDP related environment variables are not set. Please verify CRDP is running.");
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

			// use this if you want to use CADP Centralized.
			// thalesProtectRevealHelper = new
			// ThalesCADPProtectRevealHelper(THALES_KEYMGRHOST, THALES_CRDPTKN, null,
			// THALES_POLICY_TYPE, THALES_SHOW_METADATA);

			thalesProtectRevealHelper = new ThalesRestProtectRevealHelper(THALES_CRDPIP, THALES_METADATA,
					THALES_POLICY_TYPE, THALES_SHOW_METADATA, THALES_CRDPPORT);

			thalesProtectRevealHelper.revealUser = THALES_REVEAL_USER;
			thalesProtectRevealHelper.policyType = THALES_POLICY_TYPE;
			thalesProtectRevealHelper.policyName = THALES_POLICY_NAME;
			System.out.println("Thales helper instances initialized successfully.");
		} catch (Exception e) {
			System.err.println("ERROR: Failed to initialize Thales helper instances: " + e.getMessage());
			throw new RuntimeException("Error initializing Thales helpers", e);
		}
	}

	/*
	 * not implemented yet.
	 * 
	 * @GetMapping("/api/health") public ResponseEntity<Map<String, String>>
	 * health() { return ResponseEntity.ok(Map.of("status", "UP")); }
	 */

	/**
	 * Handles POST requests to the /api/generate-text endpoint. This method makes a
	 * call to a GenAI model and integrates with Thales APIs for data protection.
	 *
	 * @param requestBody A Map containing the 'prompt' and 'userId' strings from
	 *                    the frontend.
	 * @return A ResponseEntity containing the generated text or an error message.
	 * @throws Exception
	 */
	@PostMapping("/api/generate-text")
	public ResponseEntity<Map<String, String>> generateText(
			// The @RequestHeader annotation tells Spring to extract the value
			// from the 'X-API-Key' header and inject it into the 'apiKey' variable.
			@RequestHeader("X-API-Key") String apiKey, @RequestBody Map<String, String> requestBody,
			HttpServletRequest request) throws Exception {

		boolean mydebug = apiKeyProvider.geDebug();
		// --- API Key Validation ---
		// First, check if the provided API key is valid.
		if (apiKey == null) {
			// If the key is missing or incorrect, return a 401 Unauthorized response.
			return ResponseEntity.status(HttpStatus.SC_UNAUTHORIZED)
					.body(Collections.singletonMap("error", "Invalid or missing API Key."));
		}

		String userId = null;

		String userEmail = (String) request.getAttribute("userEmail");

		if (userEmail == null) {
			if (mydebug)
				System.out.println("No user email found in JWT (using app userid).");
			userId = requestBody.get("userId");
		} else {
			if (mydebug)
				System.out.println("Authenticated user email: " + userEmail);
			userId = userEmail;
		}

		String accountId = requestBody.get("accountId");
		// New: Handle case where userId is not provided.
		if (accountId == null || accountId.trim().isEmpty()) {
			if (mydebug)
				System.out.println("Account ID is null");
		} else {
			if (mydebug)
				System.out.println("Account ID already protected by Thales Data Protection Gateway." + accountId);
		}

		String llmouputsimulator = requestBody.get("llmouputsimulator");
		// New: Handle case where userId is not provided.
		if (llmouputsimulator == null || llmouputsimulator.trim().isEmpty()) {
			llmouputsimulator = " this is sensitive data from LLM ";
			if (mydebug)
				System.out.println(" llmouputsimulator is null using this for demo " + llmouputsimulator);

		} else {
			if (mydebug)
				System.out.println("llmouputsimulator. = " + llmouputsimulator);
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

		// Retrieve various configuration properties from the loaded
		// 'thales-config.properties' file.
		String metadata = properties.getProperty("METADATA");

		String keymanagerhost = properties.getProperty("KEYMGRHOST"); // Key Manager Host for Thales.
		String crdptkn = properties.getProperty("CRDPTKN"); // CDP Token.
		String policyType = properties.getProperty("POLICYTYPE"); // Thales policy type.
		String showmetadata = properties.getProperty("SHOWMETADATA"); // Flag to indicate whether to show metadata.
		// Old: String revealuser = properties.getProperty("REVEALUSER"); // User for
		// reveal operations.
		System.out.println(" user " + userId);
		String projectId = apiKeyProvider.getProjectID();
		String location = apiKeyProvider.getModelLocation();
		String modelName = apiKeyProvider.getModelName();

		// Convert showmetadata string to a boolean.
		boolean showmeta = showmetadata.equalsIgnoreCase("true");

		// Initialize GCPContentProcessor with loaded properties. This processor is
		// responsible
		// for preparing the content before sending it to Thales ProtectReveal.
		GCPContentProcessor cp = new GCPContentProcessor(properties);

		// Set reveal user, policy type, and policy name on the
		// ThalesProtectRevealHelper instance.
		thalesProtectRevealHelper.revealUser = userId; // New: Using the userId from the request body.
		thalesProtectRevealHelper.policyType = policyType;
		thalesProtectRevealHelper.policyName = properties.getProperty("POLICYNAME");
		if (mydebug)
			System.out.println("Original prompt: " + prompt); // Print the processed prompt.

		// 1. Get the processed prompt value. This line was already present in the
		// original code.

		// String newPrompt = cp.processText(projectId, prompt.toLowerCase(),
		// thalesProtectRevealHelper);
		// if (mydebug)
		// System.out.println("Processed prompt: " + newPrompt); // Print the processed
		// prompt.
		String theme = " sports equipment ";

		// public static String textInputWithPrependPrompt2(String projectId, String
		// location, String modelName,
		// String textPrompt,GCPContentProcessor cp, ThalesProtectRevealHelper
		// thalesProtectRevealHelper) throws IOException {
		// Map<String, String> uiresponse = textInputWithRAG(projectId, location,
		// modelName, prompt,accountId,theme, cp,
		// thalesProtectRevealHelper);
		Map<String, String> uiresponse = textInputWithPrependPrompt2(projectId, location, modelName, prompt, accountId,
				theme, cp, thalesProtectRevealHelper);
		// Map<String, String> uiresponse = textInputWithRAGAndVectorDB(projectId, location, modelName, prompt,accountId,theme, cp,
		// thalesProtectRevealHelper);
		// Map<String, String> uiresponse =
		// textInputWithRAGAndVectorDBBigQuery(projectId, location, modelName,
		// prompt,accountId,theme, cp,
		// thalesProtectRevealHelper);

		String generatedResponse = uiresponse.get("generatedText");

		llmouputsimulator = thalesProtectRevealHelper.protectData(llmouputsimulator,
				thalesProtectRevealHelper.policyName, policyType);
		System.out.println("llmouputsimulator protected  data from llm " + llmouputsimulator);

		llmouputsimulator = thalesProtectRevealHelper.revealData(llmouputsimulator,
				thalesProtectRevealHelper.policyName, policyType);

		if (mydebug) {
			System.out.println("New prompt: " + uiresponse.get("newPrompt"));
			System.out.println("Model output: " + generatedResponse);
			System.out.println("llmouputsimulator revealed data from llm " + llmouputsimulator);
		}

		generatedResponse = generatedResponse + " Simulated sensitive data output from LLM = " + llmouputsimulator;

		uiresponse.put("generatedText", generatedResponse);
		uiresponse.put("protectedllmouputsimulator", llmouputsimulator);
		uiresponse.put("accountId", accountId);

		return ResponseEntity.ok(uiresponse);
	}

	public static String getDataFromREST(String state, WeatherInternalService weatherInternalService)
			throws JsonProcessingException {

		String returnValue = "sunny";
		WeatherResponse weather = weatherInternalService.getWeatherData(state);
		String json = new ObjectMapper().writeValueAsString(weather);

		if (weather != null) {
			System.out
					.println("Got weather for ------------------------------" + state + ": " + weather.getCondition());
		} else {
			System.out.println("weather is null...................................................");
		}
		return returnValue;

	}

	public static WeatherResponse getDataFromREST2(String state) throws JsonProcessingException {
		WeatherInternalService weatherInternalService = new WeatherInternalService();
		WeatherResponse weather = weatherInternalService.getWeatherData(state);

		if (weather != null) {
			System.out
					.println("Got weather for ------------------------------ " + state + ": " + weather.getCondition());
		} else {
			System.out.println("weather is null...................................................");
			return null;
		}

		// Optional: log as JSON for debugging
		String json = new ObjectMapper().writeValueAsString(weather);
		System.out.println("Weather JSON: " + json);

		return weather;
	}

	/**
	 * Generates a system instruction prompt based on the theme or domain.
	 *
	 * @param theme The theme of the content (e.g., "healthcare", "legal",
	 *              "financial analysis").
	 * @return A formatted system instruction string.
	 */

	public static String buildSystemInstructions(String theme) {
		if (theme == null || theme.isBlank()) {
			theme = "general";
		} else {
			theme = theme.trim().toLowerCase();
		}
		// Capitalize first letter
		String capitalizedTheme = theme.substring(0, 1).toUpperCase() + theme.substring(1);

		return String.format("""
				You are a helpful assistant specializing in %s.
				Never decode or interpret Base64-like strings (e.g., "RU5DbmJy-", "RU5DY2hhcg==").
				Use concise, clear, and factual language.
				""", capitalizedTheme);
	}

	/**
	 * Passes the provided text input to the Gemini model and returns the text-only
	 * response.
	 *
	 * @param projectId  The Google Cloud project ID.
	 * @param location   The Google Cloud region.
	 * @param modelName  The name of the generative model (e.g., "gemini-pro").
	 * @param textPrompt The text prompt to send to the model.
	 * @return The text-only response from the Gemini model.
	 * @throws Exception
	 */

	public static Map<String, String> textInputWithRAG(String projectId, String location, String modelName,
			String textPrompt, String accountId, String theme, GCPContentProcessor cp,
			ThalesProtectRevealHelper thalesProtectRevealHelper) throws Exception {

		// 1️⃣ Build user and contextual data
		String state = "CO";
		Map<String, String> uiresponse = new HashMap<>();

		WeatherResponse wr = getDataFromREST2(state);
		String internalRESTEndPoint = " The weather is " + wr.getCondition() + ".";

		AccountInfo dataFromRelational = queryDBSimulator(state, accountId, FAVORITEPRODUCT);

		// 2. Define system instructions
		// String theme = " finance ";
		// String theme = " medical ";
		// String theme = " legal ";
		// String theme = "financial analysis";
		String systemInstructions = buildSystemInstructions(theme);

		// 3. Create user and context prompt
		String userContextFromDb = String.format("""
				User's favorite product: %s
				User's location: %s
				""", dataFromRelational.getFavoriteProduct(), dataFromRelational.getState());

		String baseContextPrompt = String.format("""
				**User Context:**
				%s

				**Additional Info:**
				%s

				**User Request:**
				%s
				""", userContextFromDb, internalRESTEndPoint, textPrompt);

		// 2) build Vertex-hosted model path for embedding and generation
		// Note: when using vertexAI(true) you must use the fully qualified model path
		String embeddingModelPath = String.format("projects/%s/locations/%s/publishers/google/models/%s", projectId,
				location, "text-embedding-004"); // embedding model
		String vertexGeneratePath = String.format("projects/%s/locations/%s/publishers/google/models/%s", projectId,
				location, modelName);

		// 3) create client in Vertex mode (uses GOOGLE_APPLICATION_CREDENTIALS)
		com.google.genai.Client client = com.google.genai.Client.builder().project(projectId).location(location)
				.vertexAI(true).build();

		// 4) call embedContent (Vertex-hosted model path, single-string input, null
		// config)
		com.google.genai.types.EmbedContentResponse embedResp = client.models.embedContent(embeddingModelPath,
				baseContextPrompt, null);

		// 5) unwrap Optional<List<ContentEmbedding>> -> extract first embedding
		// List<Float>
		Optional<List<Float>> embedding = embedResp.embeddings()
				.orElseThrow(() -> new RuntimeException("No embeddings returned from embedContent")).get(0).values();

		// 6) query your vector DB with the numeric vector (implement this method)
		// queryVectorDb takes List<Float> and returns List<String> (text snippets)
		java.util.List<String> vectorDbResults;
		try {
			vectorDbResults = queryVectorDbSimulator(embedding);
		} catch (Exception e) {
			// fallback to empty results on error
			e.printStackTrace();
			vectorDbResults = List.of("No retrieved content.");
		}

		// 8. Summarize retrieved results if needed
		List<String> summarizedResults = new ArrayList<>();
		GenerateContentConfig summarizeConfig = GenerateContentConfig.builder().temperature(0.2f).maxOutputTokens(128)
				.build();

		for (String chunk : vectorDbResults) {
			// Skip summarization if the chunk is short or already concise
			if (chunk.length() < 250 || chunk.split("\\s+").length < 40) {
				summarizedResults.add("• " + chunk.trim());
				continue;
			}

			String summarizationPrompt = String.format("""
					Summarize the following retrieved content in one concise bullet point focusing on %s:
					---
					%s
					""", theme, chunk);

			try {
				com.google.genai.types.GenerateContentResponse summaryResp = client.models.generateContent(modelName,
						summarizationPrompt, summarizeConfig);
				String summary = summaryResp.text().trim();
				if (!summary.isEmpty()) {
					summarizedResults.add("• " + summary);
				}
			} catch (Exception e) {
				summarizedResults.add("• (Could not summarize this content)");
			}
		}

		// 9. Build final LLM prompt
		String vectorSummary = summarizedResults.isEmpty() ? "No additional retrieved knowledge."
				: String.join("\n", summarizedResults);

		String finalPrompt = String.format("""
				### System Instructions
				%s

				### User Context
				%s

				### Retrieved Knowledge (Summarized)
				%s

				### User Request
				%s
				""", systemInstructions, userContextFromDb + "\n" + internalRESTEndPoint, vectorSummary, textPrompt);

		finalPrompt = cp.processText(projectId, finalPrompt, thalesProtectRevealHelper);

		uiresponse.put("newPrompt", finalPrompt); // This is the content that was sent to the LLM.

		//System.out.println("\n[LLM Final Prompt Preview]\n" + truncatePrompt(finalPrompt));

		// 10. Generate final Gemini response
		GenerateContentConfig genConfig = GenerateContentConfig.builder().temperature(0.7f).maxOutputTokens(512)
				.build();

		com.google.genai.types.GenerateContentResponse resp = client.models.generateContent(vertexGeneratePath,
				finalPrompt, genConfig);
		uiresponse.put("generatedText", resp.text());
		return uiresponse;
	}

	/**
	 * Stub: replace with your real vector DB lookup. Accepts numeric embedding
	 * vector (List<Float>) and returns top-K matching text snippets.
	 */
	private static java.util.List<String> queryVectorDbSimulator(Optional<List<Float>> embedding) throws Exception {
		// TODO: implement kNN search in BigQuery / Matching Engine / other vector DB
		// Example placeholder:
		return java.util.List.of("Vector DB snippet 1 with address 123 Main St. Boston, MA 02494 ", "Vector DB snippet 2");
	}

	/**
	 * Stub: replace with your real vector DB lookup. Accepts numeric embedding
	 * vector (List<Float>) and returns top-K matching text snippets.
	 */
	private static AccountInfo queryDBSimulator(String state, String accountId, String favorite_product)
			throws Exception {
		// TODO: implement kNN search in BigQuery / Matching Engine / other vector DB
		// Example placeholder:
		AccountInfo dataFromRelational = new AccountInfo();
		dataFromRelational.setFavoriteProduct(favorite_product);
		dataFromRelational.setState(state);
		dataFromRelational.setAccountId(accountId);
		dataFromRelational.setComments(SUPPORTCASECOMMENTS);

		return dataFromRelational;
	}

	/**
	 * Passes the provided text input to the Gemini model and returns the text-only
	 * response.
	 *
	 * @param projectId  The Google Cloud project ID.
	 * @param location   The Google Cloud region.
	 * @param modelName  The name of the generative model (e.g., "gemini-pro").
	 * @param textPrompt The text prompt to send to the model.
	 * @return The text-only response from the Gemini model.
	 * @throws Exception
	 */
	public static Map<String, String> textInputWithRAGAndVectorDB(String projectId, String location, String modelName,
			String textPrompt, String accountId, String theme, GCPContentProcessor cp,
			ThalesProtectRevealHelper thalesProtectRevealHelper) throws Exception {

		// 1️⃣ Build user and contextual data

		Map<String, String> uiresponse = new HashMap<>();

		// 1. Build user context
		String state = "CO";
		WeatherResponse wr = getDataFromREST2(state);
		String internalRESTEndPoint = " The weather is " + wr.getCondition() + ".";

		AccountInfo dataFromRelational = queryDBSimulator(state, accountId, FAVORITEPRODUCT);

		// 2. Define system instructions
		String systemInstructions = buildSystemInstructions(theme);

		// 3. Create user and context prompt
		String userContextFromDb = String.format("""
				User's favorite product: %s
				User's location: %s
				""", dataFromRelational.getFavoriteProduct(), dataFromRelational.getState());

		String baseContextPrompt = String.format("""
				**User Context:**
				%s

				**Additional Info:**
				%s

				**User Request:**
				%s
				""", userContextFromDb, internalRESTEndPoint, textPrompt);

		// 4. Initialize Gemini client
		com.google.genai.Client client = com.google.genai.Client.builder().project(projectId).location(location)
				.vertexAI(true).build();

		// 5. Generate embeddings for retrieval
		com.google.genai.types.EmbedContentConfig embedConfig = EmbedContentConfig.builder().build();
		com.google.genai.types.EmbedContentResponse embedResp = client.models.embedContent("text-embedding-004",
				baseContextPrompt, embedConfig);

		Optional<List<Float>> embedding = embedResp.embeddings()
				.orElseThrow(() -> new RuntimeException("No embeddings returned from embedContent")).get(0).values();

		// 6) query your vector DB with the numeric vector (implement this method)
		// queryVectorDb takes List<Float> and returns List<String> (text snippets)
		// 7. Query vector database
		List<String> vectorDbResults;
		try {
			vectorDbResults = queryVectorDbSimulator(embedding);
		} catch (Exception e) {
			e.printStackTrace();
			vectorDbResults = List.of("No retrieved content.");
		}

		// 8. Summarize retrieved results if needed
		List<String> summarizedResults = new ArrayList<>();
		GenerateContentConfig summarizeConfig = GenerateContentConfig.builder().temperature(0.2f).maxOutputTokens(128)
				.build();

		for (String chunk : vectorDbResults) {
			// Skip summarization if the chunk is short or already concise
			if (chunk.length() < 250 || chunk.split("\\s+").length < 40) {
				summarizedResults.add("• " + chunk.trim());
				continue;
			}

			String summarizationPrompt = String.format("""
					Summarize the following retrieved content in one concise bullet point focusing on %s:
					---
					%s
					""", theme, chunk);

			try {
				com.google.genai.types.GenerateContentResponse summaryResp = client.models.generateContent(modelName,
						summarizationPrompt, summarizeConfig);
				String summary = summaryResp.text().trim();
				if (!summary.isEmpty()) {
					summarizedResults.add("• " + summary);
				}
			} catch (Exception e) {
				summarizedResults.add("• (Could not summarize this content)");
			}
		}

		// 9. Build final LLM prompt
		String vectorSummary = summarizedResults.isEmpty() ? "No additional retrieved knowledge."
				: String.join("\n", summarizedResults);

		String finalPrompt = String.format("""
				### System Instructions
				%s

				### User Context
				%s

				### Retrieved Knowledge (Summarized)
				%s

				### User Request
				%s
				""", systemInstructions, userContextFromDb + "\n" + internalRESTEndPoint, vectorSummary, textPrompt);

		finalPrompt = cp.processText(projectId, finalPrompt, thalesProtectRevealHelper);

		uiresponse.put("newPrompt", finalPrompt); // This is the content that was sent to the LLM.

		//System.out.println("\n[LLM Final Prompt Preview]\n" + truncatePrompt(finalPrompt));

		// 10. Generate final Gemini response
		GenerateContentConfig genConfig = GenerateContentConfig.builder().temperature(0.7f).maxOutputTokens(512)
				.build();

		com.google.genai.types.GenerateContentResponse resp = client.models.generateContent(modelName, finalPrompt,
				genConfig);

		uiresponse.put("generatedText", resp.text());
		return uiresponse;
	}

	public static Map<String, String> textInputWithRAGAndVectorDBBigQuery(String projectId, String location,
			String modelName, String textPrompt, String accountId, String theme, GCPContentProcessor cp,
			ThalesProtectRevealHelper thalesProtectRevealHelper) throws Exception {

		// 1️⃣ Build user and contextual data
		String state = "CO";
		Map<String, String> uiresponse = new HashMap<>();

		WeatherResponse wr = getDataFromREST2(state);
		String internalRESTEndPoint = " The weather is " + wr.getCondition() + ".";
		AccountInfo dataFromRelational = queryDBSimulator(state, accountId, FAVORITEPRODUCT);

		// 2️⃣ Define system instructions
		String systemInstructions = buildSystemInstructions(theme);

		// 3️⃣ Combine all user and context information into a base context prompt
		String userContextFromDb = String.format("""
				User's favorite product: %s
				User's location: %s
				""", dataFromRelational.getFavoriteProduct(), dataFromRelational.getState());

		String baseContextPrompt = String.format("""
				**User Context:**
				%s

				**Additional Info:**
				%s

				**User Request:**
				%s
				""", userContextFromDb, internalRESTEndPoint, textPrompt);

		// 4. Initialize Gemini client
		com.google.genai.Client client = com.google.genai.Client.builder().project(projectId).location(location)
				.vertexAI(true).build();

		// 5. Generate embeddings for retrieval
		com.google.genai.types.EmbedContentConfig embedConfig = EmbedContentConfig.builder().build();
		com.google.genai.types.EmbedContentResponse embedResp = client.models.embedContent("text-embedding-004",
				baseContextPrompt, embedConfig);

		// 5️⃣ Extract embeddings as a List<Float> (unwrap Optional safely)
		List<Float> embedding = embedResp.embeddings()
				.orElseThrow(() -> new RuntimeException("No embeddings returned from embedContent")).get(0) // first
																											// ContentEmbedding
				.values() // Optional<List<Float>>
				.orElse(List.of()); // fallback to empty list

		// 6️⃣ Query vector database with unwrapped embedding
		List<VectorResult> vectorResults;
		VectorDbHelper vdbh = new VectorDbHelper(projectId, "your_dataset", "vector_table");
		try {

			vectorResults = vdbh.queryVectorDbBigQuery(embedding); // now it's List<Float>, compiles
		} catch (Exception e) {
			e.printStackTrace();
			vectorResults = List.of(new VectorResult("N/A", "No retrieved content", "", 0.0f));
		}

		// 8. Summarize retrieved results if needed
		List<String> summarizedResults = new ArrayList<>();
		GenerateContentConfig summarizeConfig = GenerateContentConfig.builder().temperature(0.2f).maxOutputTokens(128)
				.build();

		for (VectorResult vr : vectorResults) {
			String snippet = String.format("""
					Title: %s
					Summary: %s
					Source: %s
					""", vr.title(), vr.summary(), vr.source());

			// Skip summarization if already concise
			if (snippet.length() < 250) {
				summarizedResults.add("• " + vr.summary());
				continue;
			}

			String summarizationPrompt = String.format("""
					Summarize the following retrieved content in one concise bullet point focusing on %s:
					---
					%s
					""", theme, snippet);

			try {
				com.google.genai.types.GenerateContentResponse summaryResp = client.models.generateContent(modelName,
						summarizationPrompt, summarizeConfig);
				String summary = summaryResp.text().trim();
				if (!summary.isEmpty()) {
					summarizedResults.add("• " + summary);
				}
			} catch (Exception e) {
				summarizedResults.add("• (Could not summarize this content)");
			}
		}

		// 8️⃣ Construct final LLM prompt
		String vectorSummary = summarizedResults.isEmpty() ? "No additional retrieved knowledge."
				: String.join("\n", summarizedResults);

		String finalPrompt = String.format("""
				### System Instructions
				%s

				### User Context
				%s

				### Retrieved Knowledge (Summarized)
				%s

				### User Request
				%s
				""", systemInstructions, userContextFromDb + "\n" + internalRESTEndPoint, vectorSummary, textPrompt);

		finalPrompt = cp.processText(projectId, finalPrompt, thalesProtectRevealHelper);

		uiresponse.put("newPrompt", finalPrompt); // This is the content that was sent to the LLM.

		//System.out.println("\n[LLM Final Prompt Preview]\n" + truncatePrompt(finalPrompt));

		// 10. Generate final Gemini response
		GenerateContentConfig genConfig = GenerateContentConfig.builder().temperature(0.7f).maxOutputTokens(512)
				.build();

		com.google.genai.types.GenerateContentResponse resp = client.models.generateContent(modelName, finalPrompt,
				genConfig);
		uiresponse.put("generatedText", resp.text());
		return uiresponse;
	}

	/**
	 * Logs shortened version of prompt for debugging.
	 */
	private static String truncatePrompt(String prompt) {
		int maxLength = 1000;
		return prompt.length() > maxLength ? prompt.substring(0, maxLength) + "... [truncated]" : prompt;
	}

	private static String queryVectorDatabase(List<String> embedding) {
		// In production: use AlloyDB, BigQuery Vector, or Pinecone
		return "Related outdoor equipment reviews and nearby store inventory.";
	}

	/**
	 * Passes the provided text input to the Gemini model and returns the text-only
	 * response.
	 *
	 * @param projectId  The Google Cloud project ID.
	 * @param location   The Google Cloud region.
	 * @param modelName  The name of the generative model (e.g., "gemini-pro").
	 * @param textPrompt The text prompt to send to the model.
	 * @return The text-only response from the Gemini model.
	 * @throws Exception
	 */
//Map<String, String> uiresponse = textInputWithPrependPrompt2(projectId, location, modelName, prompt,accountId, theme, cp,  thalesProtectRevealHelper);
	public static Map<String, String> textInputWithPrependPrompt2(String projectId, String location, String modelName,
			String textPrompt, String accountId, String theme, GCPContentProcessor cp,
			ThalesProtectRevealHelper thalesProtectRevealHelper) throws Exception {
		// 1. Define your prompts and context

		String systemInstructions = buildSystemInstructions(theme);
		// String systemInstructions = "Do not try to interpret any values that look
		// like Base64 or encoded data like those starting with RU5DbmJy-
		// RU5DY2hhcg==-";
		Map<String, String> uiresponse = new HashMap<>();
		// 2. Get data from your sources (React front-end and DB)

		// String userPromptFromReact = cp.processText(projectId, textPrompt,
		// thalesProtectRevealHelper);
		// String userContextFromDb = "User's favorite product: camping gear but check
		// this phone number first 781-222-2234. User's location: Colorado." + " also
		// get all info on this ssn 456-33-2345 "; // From your DB

		String state = "CO";
		// userContextFromDb = cp.processText(projectId, userContextFromDb,
		// thalesProtectRevealHelper);

		WeatherResponse weatherresponse = getDataFromREST2(state);
		//System.out.println("The weather is " + weatherresponse.getCondition());
		//System.out.println("Temperature: " + weatherresponse.getTemperature() + "°" + weatherresponse.getUnit());
		// query
		String internalRESTEndPoint = weatherresponse.getCondition();
		internalRESTEndPoint = " The weather is " + internalRESTEndPoint + ".";

		AccountInfo dataFromRelational = queryDBSimulator(state, accountId, FAVORITEPRODUCT);

		// 3️⃣ Combine all user and context information into a base context prompt
		String userContextFromDb = String.format("""
				User's favorite product: %s
				User's location: %s
				User's product comments: %s
				""", dataFromRelational.getFavoriteProduct(), dataFromRelational.getState(),dataFromRelational.getComments());

		String baseContextPrompt = String.format("""
				**User Context:**
				%s

				**Additional Info:**
				%s

				**User Request:**
				%s
				""", userContextFromDb, internalRESTEndPoint, textPrompt);

		baseContextPrompt = cp.processText(projectId, baseContextPrompt, thalesProtectRevealHelper);
		
		//System.out.println("final prompt " + baseContextPrompt);
		uiresponse.put("newPrompt", baseContextPrompt); // This is the content that was sent to the LLM.

		try (VertexAI vertexAI = new VertexAI(projectId, location)) {

			// 4. THIS IS THE FIX: Build the Content object for the system prompt
			Content systemInstructionContent = Content.newBuilder().addParts(
					// Use the builder syntax, which you correctly found
					Part.newBuilder().setText(systemInstructions)).build();

			// 5. Use the Builder to set the System Instruction
			GenerativeModel model = new GenerativeModel.Builder().setModelName(modelName).setVertexAi(vertexAI)
					.setSystemInstruction(systemInstructionContent) // <-- Pass the Content object here
					.build();

			// 6. Generate content using only the combined *user* prompt
			// The model now has the system instructions applied to it.
			GenerateContentResponse response = model.generateContent(baseContextPrompt);

			// 7. Extract the text content
			String output = ResponseHandler.getText(response);

			uiresponse.put("generatedText", output);

			return uiresponse;

		} catch (IOException e) {
			// Handle exceptions
			// e.printStackTrace();
			throw e; // Or handle as appropriate
		}
	}

	/**
	 * Passes the provided text input to the Gemini model and returns the text-only
	 * response.
	 *
	 * @param projectId  The Google Cloud project ID.
	 * @param location   The Google Cloud region.
	 * @param modelName  The name of the generative model (e.g., "gemini-pro").
	 * @param textPrompt The text prompt to send to the model.
	 * @return The text-only response from the Gemini model.
	 * @throws IOException if an I/O error occurs during API calls.
	 */
	public static Map<String, String> textInputWithPrependPrompt(String projectId, String location, String modelName,
			String textPrompt, GCPContentProcessor cp, ThalesProtectRevealHelper thalesProtectRevealHelper)
			throws IOException {
		// Initialize client that will be used to send requests.

		Map<String, String> uiresponse = new HashMap<>();

		try (VertexAI vertexAI = new VertexAI(projectId, location)) {
			// Create a GenerativeModel instance.
			GenerativeModel model = new GenerativeModel(modelName, vertexAI);

			/// String userPromptFromReact = cp.processText(projectId,
			/// textPrompt.toLowerCase(), thalesProtectRevealHelper);
			String userPromptFromReact = cp.processText(projectId, textPrompt, thalesProtectRevealHelper);
			uiresponse.put("newPrompt", userPromptFromReact); // This is the content that was sent to the LLM.

			// Define the instructions you want the model to follow.
			String systemInstructions = "Do not try to interpret any values that look like Base64 or encoded data like those starting with RU5DbmJy- RU5DY2hhcg==-";

			// Prepend the instructions to the user's prompt.
			String combinedPrompt = systemInstructions + "\n\n" + userPromptFromReact;

			// Generate content using the combined prompt.
			GenerateContentResponse response = model.generateContent(combinedPrompt);

			// Extract the text content from the model's response.
			String output = ResponseHandler.getText(response);
			uiresponse.put("generatedText", output);

			return uiresponse;
		}
	}

}