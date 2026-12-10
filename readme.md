# Spring AI RAG Pipelines

A modular Spring Boot showcase demonstrating multiple **Retrieval-Augmented Generation (RAG)** architectures built with **Spring AI** and **Google Gemini**.

## Pipelines Roadmap

| # | Pipeline | Spring AI Components | Status |
| :--- | :--- | :--- | :--- |
| **01** | **Naive / Rule-Grounding RAG** *(Current)* | `SimpleVectorStore`, `QuestionAnswerAdvisor`, `GoogleGenAiEmbeddingModel` | **Implemented** |
| **02** | **Production Vector Store (PGVector)** | `spring-ai-starter-vector-store-pgvector`, `metadata filtering` | Planned |

---

## Architecture Overview (Pipeline 01: Rule-Grounding RAG)

1. **Vectorization & Disk Caching (`SimpleVectorStore`):**
   - On startup, the app checks for `rules-vector-store.json` in the working directory.
   - If absent, it embeds domain rules using Google's `gemini-embedding-001` model and persists the vector index locally to avoid redundant embedding API calls across restarts.
2. **Advisor Chain (`ChatClient`):**
   - `QuestionAnswerAdvisor` executes a cosine similarity search (`topK=3`, `similarityThreshold=0.25`) against the vector store and injects only the matching rules into the prompt.
   - A grounding system instruction ensures Gemini answers strictly from retrieved rules rather than falling back to generic knowledge.

---

## Prerequisites

- **Java 21+**
- **Maven 3.9+**
- **Google Gemini API Key** from [Google AI Studio](https://aistudio.google.com/api-keys)

## Cost & Usage Disclaimer

**Important:** Running this demo requires you to supply your own API keys/tokens. Any usage fees, token charges, or cloud infrastructure costs incurred while running or modifying this code are billed directly to your provider account and are solely your responsibility.


---

## Quick Start

### 1. Clone the Repository
```bash
git clone https://github.com/sankety/spring-ai-rag-pipelines.git
cd spring-ai-rag-pipelines
```

### 2. Configure API Key & Run
Run both commands in the same terminal session (or add GEMINI_API_KEY to your IDE's Run Configuration environment variables):
Linux / macOS / Git Bash:
```bash
export GEMINI_API_KEY="your-actual-api-key"
mvn spring-boot:run
```

For Windows PowerShell:
```powershell
$env:GEMINI_API_KEY="your-actual-api-key"
mvn spring-boot:run
```

### 3. Test the API
```bash
curl "http://localhost:8080/rag/simple-vector-store?prompt=tell%20me%20about%20loyalty%20points"
```

## License & Liability

This project is licensed under the **MIT License** — see the [LICENSE](LICENSE) file for details. 

This software is provided **"AS IS"**, without warranty of any kind. The author(s) shall not be held liable for any damages, claims, unexpected API/cloud charges, or other liabilities arising from the use of this software.