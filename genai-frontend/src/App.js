import React, { useState } from 'react';
import coolLaptopLock from './assets/thales-genai-protect.PNG'; // Path removed as I don't have the asset

// A simple gradient fallback since the image asset isn't available
const backgroundStyle = {
  background: 'linear-gradient(135deg, #0f172a 0%, #1e293b 50%, #334155 100%)',
};

const App = () => {
  const [userId, setUserId] = useState('');
  const [apiKey, setApiKey] = useState('');
  const [prompt, setPrompt] = useState('');
  const [botResponse, setBotResponse] = useState('');
  const [newPrompt, setNewPrompt] = useState('');
  
  // NEW: Add LLM output simulator states
  const [llmouputsimulator, setLlmouputsimulator] = useState('');
  const [protectedLlmouputsimulator, setProtectedLlmouputsimulator] = useState('');

  const [isLoading, setIsLoading] = useState(false);
  const [error, setError] = useState(null);

  const handleSubmit = async (e) => {
    e.preventDefault();

    if (!prompt.trim() || !userId.trim() || !apiKey.trim()) {
      setError('Prompt, User ID, and API Key cannot be empty.');
      return;
    }

    setIsLoading(true);
    setBotResponse('');
    setNewPrompt('');
    setError(null);

    try {
      const jwtToken = localStorage.getItem("jwtToken");
      const headers = {
        'Content-Type': 'application/json',
        'X-API-Key': apiKey,
      };
      if (jwtToken) headers['Authorization'] = `Bearer ${jwtToken}`;

      // NEW: Include llmouputsimulator in the payload
		const res = await fetch('http://localhost:8085/api/generate-text', {
        method: 'POST',
        headers,
        body: JSON.stringify({ prompt, userId, llmouputsimulator }),
      });

      if (!res.ok) {
        let errorMessage = `HTTP error! status: ${res.status}`;
        try {
          const errorData = await res.json();
          errorMessage = errorData.error || errorMessage;
        } catch (_) {}
        throw new Error(errorMessage);
      }

      const data = await res.json();
      setBotResponse(data.generatedText || 'No text was generated.');
      setNewPrompt(data.newPrompt || '');
      
      // NEW: Capture backend-protected value
      setProtectedLlmouputsimulator(data.protectedllmouputsimulator || '');
    } catch (err) {
      setError(err.message);
      console.error("There was an error making the request:", err);
    } finally {
      setIsLoading(false);
    }
  };

  return (
    <div
      className="relative min-h-screen text-white flex flex-col items-center justify-center font-sans overflow-hidden bg-animate"
      style={{
        backgroundImage: `url(${coolLaptopLock})`,
        backgroundSize: 'cover',
        backgroundPosition: 'center',
      }}
    >
      <div className="absolute inset-0 bg-black opacity-60"></div>

      <div className="relative w-full max-w-2xl bg-gray-800/80 rounded-lg shadow-2xl p-6 sm:p-8 mt-10 z-10 backdrop-blur-sm transition-transform duration-700 hover:scale-[1.02]">
        <h1 className="text-3xl sm:text-4xl font-bold text-center text-teal-400 mb-6">
          GenAI Prompt Interface
        </h1>

        <form onSubmit={handleSubmit} className="space-y-4">
          
          {/* Existing side-by-side User ID and API Key */}
          <div className="flex flex-col sm:flex-row sm:space-x-4 space-y-4 sm:space-y-0 mb-6">
            <div className="sm:w-1/2">
              <label htmlFor="user-id-input" className="block text-lg font-semibold text-gray-200 mb-2">
                User ID:
              </label>
              <input
                id="user-id-input"
                type="text"
                className="w-full p-3 border border-gray-600 rounded-md bg-gray-700 text-white placeholder-gray-400 focus:outline-none focus:ring-2 focus:ring-teal-500 transition-colors"
                placeholder="e.g., yourname123"
                value={userId}
                onChange={(e) => setUserId(e.target.value)}
                disabled={isLoading}
              />
            </div>

            <div className="sm:w-1/2">
              <label htmlFor="api-key-input" className="block text-lg font-semibold text-gray-200 mb-2">
                API Key:
              </label>
              <input
                id="api-key-input"
                type="password"
                className="w-full p-3 border border-gray-600 rounded-md bg-gray-700 text-white placeholder-gray-400 focus:outline-none focus:ring-2 focus:ring-teal-500 transition-colors"
                placeholder="Enter your API key"
                value={apiKey}
                onChange={(e) => setApiKey(e.target.value)}
                disabled={isLoading}
              />
            </div>
          </div>

          {/* NEW: Side-by-side LLM simulator inputs */}
          <div className="flex flex-col sm:flex-row sm:space-x-4 space-y-4 sm:space-y-0 mb-6">
            <div className="sm:w-1/2">
              <label htmlFor="llm-input" className="block text-lg font-semibold text-gray-200 mb-2">
                Enter LLM sensitive output:
              </label>
              <input
                id="llm-input"
                type="text"
                className="w-full p-3 border border-gray-600 rounded-md bg-gray-700 text-white placeholder-gray-400 focus:outline-none focus:ring-2 focus:ring-teal-500 transition-colors"
                placeholder="Enter text to protect"
                value={llmouputsimulator}
                onChange={(e) => setLlmouputsimulator(e.target.value)}
                disabled={isLoading}
              />
            </div>

            <div className="sm:w-1/2">
              <label htmlFor="protected-llm-input" className="block text-lg font-semibold text-gray-200 mb-2">
                Protected LLM sensitive output:
              </label>
              <input
                id="protected-llm-input"
                type="text"
                className="w-full p-3 border border-gray-600 rounded-md bg-gray-700 text-teal-300 placeholder-gray-400 focus:outline-none focus:ring-2 focus:ring-teal-500 transition-colors"
                placeholder="Protected output will appear here"
                value={protectedLlmouputsimulator}
                readOnly
              />
            </div>
          </div>

          {/* Existing prompt input */}
          <textarea
            className="w-full p-3 border border-gray-600 rounded-md bg-gray-700 text-white placeholder-gray-400 focus:outline-none focus:ring-2 focus:ring-teal-500 transition-colors"
            rows="4"
            value={prompt}
            onChange={(e) => setPrompt(e.target.value)}
            placeholder="Enter your prompt here..."
            disabled={isLoading}
          ></textarea>

          <button
            type="submit"
            className={`w-full py-3 rounded-md font-semibold text-lg transition-all duration-300 ${
              isLoading
                ? 'bg-gray-600 text-gray-400 cursor-not-allowed'
                : 'bg-teal-500 hover:bg-teal-600 text-white'
            }`}
            disabled={isLoading}
          >
            {isLoading ? 'Processing...' : 'Submit Prompt'}
          </button>
        </form>

        {/* Results section */}
        <div className="mt-8 space-y-6">
          {error && (
            <div className="bg-red-500 text-white p-4 rounded-md shadow-inner">
              <p>{error}</p>
            </div>
          )}

          {newPrompt && (
            <div className="bg-gray-700 p-4 rounded-md shadow-inner">
              <h3 className="font-semibold text-xl text-yellow-300 mb-2">Processed Prompt</h3>
              <p className="text-gray-200 whitespace-pre-wrap">{newPrompt}</p>
            </div>
          )}

          {botResponse && (
            <div className="bg-gray-700 p-4 rounded-md shadow-inner">
              <h3 className="font-semibold text-xl text-teal-300 mb-2">AI Response</h3>
              <p className="text-gray-200 whitespace-pre-wrap">{botResponse}</p>
            </div>
          )}
        </div>
      </div>
    </div>
  );
};

export default App;
