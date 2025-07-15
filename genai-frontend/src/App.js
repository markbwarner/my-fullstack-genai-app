import React, { useState } from 'react';

// Main App component for the GenAI User Interface
const App = () => {
  // State to hold the user's input prompt
  const [prompt, setPrompt] = useState('');
  // State to hold the AI's generated response
  const [response, setResponse] = useState('');
  // State to manage the loading status during API calls
  const [isLoading, setIsLoading] = useState(false);
  // State to handle any errors that occur during the process
  const [error, setError] = useState(null);
  // State to show a message box instead of alert()
  const [messageBox, setMessageBox] = useState({ show: false, text: '', type: '' });

  /**
   * Displays a message box to the user.
   * @param {string} text - The message to display.
   * @param {'success' | 'error' | 'info'} type - The type of message (for styling).
   */
  const showMessageBox = (text, type) => {
    setMessageBox({ show: true, text, type });
    // Automatically hide the message after a few seconds
    setTimeout(() => setMessageBox({ show: false, text: '', type: '' }), 5000);
  };

  /**
   * Handles the submission of the user's prompt.
   * This function now calls the Spring Boot backend.
   */
  const handleSubmit = async () => {
    // Clear previous response and error messages
    setResponse('');
    setError(null);
    setMessageBox({ show: false, text: '', type: '' });

    if (!prompt.trim()) {
      showMessageBox('Please enter a prompt before submitting.', 'info');
      return;
    }

    setIsLoading(true); // Set loading state to true
    try {
      // Define the API URL for your Spring Boot backend endpoint
      // During development, Spring Boot typically runs on port 8080.
      const apiUrl = 'http://localhost:8080/api/generate-text';

      // Prepare the payload to send to the backend
      const payload = { prompt: prompt };

      // Make the fetch call to your Spring Boot backend
      const apiResponse = await fetch(apiUrl, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify(payload)
      });

      // Check if the API response was successful
      if (!apiResponse.ok) {
        const errorData = await apiResponse.json();
        throw new Error(`Backend error: ${errorData.error || apiResponse.statusText}`);
      }

      const result = await apiResponse.json();

      // Check for valid response structure and extract the generated text
      if (result.generatedText) {
        setResponse(result.generatedText); // Update the response state
        showMessageBox('Response generated successfully!', 'success');
      } else {
        // Handle cases where the response structure is unexpected or content is missing
        throw new Error('Unexpected backend response structure or missing content.');
      }
    } catch (err) {
      console.error('Error communicating with backend:', err);
      setError(err.message); // Set the error message
      showMessageBox(`Error: ${err.message}`, 'error');
    } finally {
      setIsLoading(false); // Reset loading state
    }
  };

  return (
    <div className="min-h-screen bg-gradient-to-br from-blue-50 to-indigo-100 flex items-center justify-center p-4 font-inter">
      <div className="bg-white rounded-xl shadow-2xl p-8 md:p-10 w-full max-w-3xl border border-blue-200">
        <h1 className="text-4xl font-extrabold text-center text-indigo-800 mb-8">
          Thales GenAI Prompt Interface
        </h1>

        {/* Message Box for notifications */}
        {messageBox.show && (
          <div className={`p-4 mb-6 rounded-lg text-white text-center font-medium
            ${messageBox.type === 'success' ? 'bg-green-500' :
               messageBox.type === 'error' ? 'bg-red-500' :
               'bg-blue-500'}`}>
            {messageBox.text}
          </div>
        )}

        {/* Prompt Input Section */}
        <div className="mb-6">
          <label htmlFor="prompt-input" className="block text-lg font-semibold text-gray-700 mb-2">
            Enter your prompt:
          </label>
          <textarea
            id="prompt-input"
            className="w-full p-4 border border-gray-300 rounded-lg shadow-sm focus:ring-2 focus:ring-indigo-500 focus:border-transparent transition duration-200 ease-in-out resize-y min-h-[120px] text-gray-800"
            placeholder="e.g., 'Explain quantum computing in simple terms.'"
            value={prompt}
            onChange={(e) => setPrompt(e.target.value)}
            rows="5"
          ></textarea>
        </div>

        {/* Action Button */}
        <div className="flex justify-center mb-8">
          <button
            onClick={handleSubmit}
            className={`px-8 py-4 bg-indigo-600 text-white font-bold text-lg rounded-full shadow-lg hover:bg-indigo-700 focus:outline-none focus:ring-4 focus:ring-indigo-300 transition duration-300 ease-in-out transform hover:scale-105
              ${isLoading ? 'opacity-70 cursor-not-allowed' : ''}`}
            disabled={isLoading}
          >
            {isLoading ? (
              <span className="flex items-center">
                <svg className="animate-spin -ml-1 mr-3 h-5 w-5 text-white" xmlns="http://www.w3.org/2000/svg" fill="none" viewBox="0 0 24 24">
                  <circle className="opacity-25" cx="12" cy="12" r="10" stroke="currentColor" strokeWidth="4"></circle>
                  <path className="opacity-75" fill="currentColor" d="M4 12a8 8 0 018-8V0C5.373 0 0 5.373 0 12h4zm2 5.291A7.962 7.962 0 014 12H0c0 3.042 1.135 5.824 3 7.938l3-2.647z"></path>
                </svg>
                Generating...
              </span>
            ) : (
              'Generate Response'
            )}
          </button>
        </div>

        {/* Response Display Section */}
        {response && (
          <div className="bg-blue-50 p-6 rounded-lg border border-blue-200 shadow-inner">
            <h2 className="text-xl font-semibold text-blue-800 mb-4">
              AI Response:
            </h2>
            <p className="text-gray-800 leading-relaxed whitespace-pre-wrap">
              {response}
            </p>
          </div>
        )}

        {/* Error Display Section */}
        {error && (
          <div className="bg-red-100 p-4 rounded-lg border border-red-300 text-red-800 mt-6">
            <p className="font-semibold">Error:</p>
            <p>{error}</p>
          </div>
        )}
      </div>
    </div>
  );
};

export default App;
