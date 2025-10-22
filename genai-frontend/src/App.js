import React, { useState } from 'react';
import coolLaptopLock from './assets/thales-genai-protect.PNG'; // adjust path if needed


const App = () => {
  const [userId, setUserId] = useState('');
  const [prompt, setPrompt] = useState('');
  const [botResponse, setBotResponse] = useState('');
  const [newPrompt, setNewPrompt] = useState('');
  const [isLoading, setIsLoading] = useState(false);
  const [error, setError] = useState(null);

  const handleSubmit = async (e) => {
    e.preventDefault();

    if (!prompt.trim() || !userId.trim()) {
      setError('Prompt and User ID cannot be empty.');
      return;
    }

    setIsLoading(true);
    setBotResponse('');
    setNewPrompt('');
    setError(null);

    try {
      const apiKey = process.env.REACT_APP_API_KEY;
      if (!apiKey || apiKey === "undefined") { throw new Error("API key is not defined. Please check your .env.local file.");
	  }
	  
	  if (process.env.NODE_ENV === 'development') {
        console.log("API key at runtime:", JSON.stringify(process.env.REACT_APP_API_KEY));
	  }


      const jwtToken = localStorage.getItem("jwtToken");
      const headers = {
        'Content-Type': 'application/json',
        'X-API-Key': apiKey,
      };
      if (jwtToken) headers['Authorization'] = `Bearer ${jwtToken}`;

      const res = await fetch('http://yourbackendserver:8085/api/generate-text', {
        method: 'POST',
        headers,
        body: JSON.stringify({ prompt, userId }),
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
      {/* Overlay for readability */}
      <div className="absolute inset-0 bg-black opacity-60"></div>

      <div className="relative w-full max-w-2xl bg-gray-800/80 rounded-lg shadow-2xl p-6 sm:p-8 mt-10 z-10 backdrop-blur-sm transition-transform duration-700 hover:scale-[1.02]">
        <h1 className="text-3xl sm:text-4xl font-bold text-center text-teal-400 mb-6">
          GenAI Prompt Interface
        </h1>

        <form onSubmit={handleSubmit} className="space-y-4">
          <div className="mb-6">
            <label htmlFor="user-id-input" className="block text-lg font-semibold text-gray-200 mb-2">
              Enter your User ID:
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
