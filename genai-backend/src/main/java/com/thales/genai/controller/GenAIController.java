package com.thales.genai.controller;

import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.ResponseEntity;
import java.util.Map;
import java.util.HashMap;
import com.google.cloud.vertexai.VertexAI;
import com.google.cloud.vertexai.api.GenerateContentResponse;
import com.google.cloud.vertexai.generativeai.GenerativeModel;
import com.google.cloud.vertexai.generativeai.ResponseHandler;
import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

// This annotation enables CORS for this controller, allowing requests from your React app's origin (http://localhost:3000)
// In a production environment, you would typically restrict this to your actual frontend domain.
@CrossOrigin(origins = "http://localhost:3000")
@RestController
public class GenAIController {

	// Properties object to hold configurations loaded from 'thales-config.properties'.
		private static Properties properties;

		// Static initializer block to load properties file when the class is loaded.
		static {
			try (InputStream input = GenAIController.class.getClassLoader()
					.getResourceAsStream("thales-config.properties")) {
				properties = new Properties();
				if (input == null) {
					// Throws a RuntimeException if the properties file is not found.
					throw new RuntimeException("Unable to find udfConfig.properties");
				}
				// Loads properties from the input stream.
				properties.load(input);

			} catch (Exception ex) {
				// Throws a RuntimeException if there's an error loading the properties file.
				throw new RuntimeException("Error loading properties file", ex);
			}
		}

		
    /**
     * Handles POST requests to the /api/generate-text endpoint.
     * This method simulates a call to a GenAI model and could integrate
     * with Thales APIs for data protection.
     *
     * @param requestBody A Map containing the 'prompt' string from the frontend.
     * @return A ResponseEntity containing the generated text or an error message.
     * @throws IOException 
     */
    @PostMapping("/api/generate-text")
    public ResponseEntity<Map<String, String>> generateText(@RequestBody Map<String, String> requestBody) throws IOException {
        String prompt = requestBody.get("prompt");

        if (prompt == null || prompt.trim().isEmpty()) {
            Map<String, String> errorResponse = new HashMap<>();
            errorResponse.put("error", "Prompt cannot be empty.");
            return ResponseEntity.badRequest().body(errorResponse);
        }

        // --- Placeholder for your actual GenAI and Thales API logic ---
        // In a real application, you would integrate:
        // 1. Google Cloud Vertex AI API call (similar to ThalesGCPVertexaiPromptExample.java)
        // 2. Thales CipherTrust Application Protection (CAP) APIs for sensitive data detection and protection.
        //    For example, if the prompt contains sensitive data, you might tokenize it before sending to Vertex AI,
        //    or detect sensitive data in the AI's response and protect it before sending back to the frontend.

        String generatedResponse;
        
    	// Retrieve various configuration properties from the loaded 'thales-config.properties' file.
		String metadata = properties.getProperty("METADATA");

		String keymanagerhost = properties.getProperty("KEYMGRHOST"); // Key Manager Host for Thales.
		String crdptkn = properties.getProperty("CRDPTKN"); // CDP Token.
		String policyType = properties.getProperty("POLICYTYPE"); // Thales policy type.
		String showmetadata = properties.getProperty("SHOWMETADATA"); // Flag to indicate whether to show metadata.
		String revealuser = properties.getProperty("REVEALUSER"); // User for reveal operations.
		System.out.println(" user  " + revealuser);
		//String projectId = properties.getProperty("PROJECTID");
		//String location = properties.getProperty("LOCATION");
		//String modelName = properties.getProperty("MODELNAME");
		//String crdpip = properties.getProperty("CRDPIP"); // 
		
		
		  String projectId = System.getenv("PROJECTID"); 
		  String location =  System.getenv("LOCATION"); 
		  String modelName = System.getenv("MODELNAME");
		  String crdpip = System.getenv("CRDPIP");
		 
		// Convert showmetadata string to a boolean.
		boolean showmeta = showmetadata.equalsIgnoreCase("true");

		// Initialize GCPContentProcessor with loaded properties. This processor is likely responsible
		// for preparing the content before sending it to Thales ProtectReveal.
		GCPContentProcessor cp = new GCPContentProcessor(properties);
	
		// Initialize ThalesProtectRevealHelper. Two options are commented out, showing different
		// implementations (CADP vs. REST). The REST implementation is currently active.
		// ThalesProtectRevealHelper tprh = new ThalesCADPProtectRevealHelper(keymanagerhost, crdptkn, null, policyType,
		// 				showmeta);
		
		// Using ThalesRestProtectRevealHelper for content protection and revelation.
		ThalesProtectRevealHelper tprh = new ThalesRestProtectRevealHelper(crdpip, metadata, policyType,
					showmeta);
			
		// Set reveal user, policy type, and policy name on the ThalesProtectRevealHelper instance.
		tprh.revealUser = revealuser;
		tprh.policyType = policyType;
		tprh.policyName = properties.getProperty("POLICYNAME");
		System.out.println("Original prompt: " + prompt); // Print the processed prompt
		String newPrompt = cp.processText(projectId,prompt.toLowerCase(), tprh);
		System.out.println("Processed prompt: " + newPrompt); // Print the processed prompt.
		
		// Send the processed prompt to the Vertex AI Gemini model and get the response.
		generatedResponse = textInput(projectId, location, modelName, newPrompt);
		System.out.println("Model output: " + generatedResponse); // Print the model's response.
		
 
        Map<String, String> response = new HashMap<>();
        response.put("generatedText", generatedResponse);
        return ResponseEntity.ok(response);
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
