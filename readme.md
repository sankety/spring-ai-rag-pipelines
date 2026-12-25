# Spring AI RAG Pipelines

A modular Spring Boot showcase demonstrating **Retrieval-Augmented Generation (RAG)** with **Spring AI**, **Google Gemini**, and **Ollama**.

## Pipelines Roadmap

| # | Pipeline | Spring AI Components | Status |
| :--- | :--- | :--- | :--- |
| **01** | **Naive / Rule-Grounding RAG** *(Current)* | `SimpleVectorStore`, `QuestionAnswerAdvisor`, Gemini or Ollama | **Implemented** |
| **02** | **Production Vector Store (PGVector)** | `spring-ai-starter-vector-store-pgvector`, `metadata filtering` | **Implemented** |
| **03** | **Tool-Augmented Material Pricing** | `pg_trgm`, `JdbcClient`, Spring AI `@Tool` calling | **Implemented** |

---

## Architecture Overview (Pipeline 01: Rule-Grounding RAG)

1. **Vectorization & Disk Caching (`SimpleVectorStore`):**
   - On startup, the app checks for the active profile's vector cache in the working directory.
   - If absent, it embeds domain rules using the active profile's embedding model and persists the vector index locally to avoid redundant embedding calls across restarts. Gemini and Ollama use separate cache files because their embeddings are not interchangeable.
2. **Advisor Chain (`ChatClient`):**
   - `QuestionAnswerAdvisor` executes a cosine similarity search (`topK=3`, `similarityThreshold=0.5`) against the vector store and injects only the matching rules into the prompt.
   - The active profile's chat model answers using retrieved rules.

---

## Prerequisites

- **Java 21+**
- **Maven 3.9+**
- For the `gemini` profile: a **Google Gemini API Key** from [Google AI Studio](https://aistudio.google.com/api-keys)
- For the `ollama` profile: [Ollama](https://ollama.com/) installed and running locally
- For Pipeline 02: Docker with the Docker Compose plugin

## Cost & Usage Disclaimer

**Important:** Running this demo requires you to supply your own API keys/tokens. Any usage fees, token charges, or cloud infrastructure costs incurred while running or modifying this code are billed directly to your provider account and are solely your responsibility.


---

## Quick Start

### 1. Clone the Repository
```bash
git clone https://github.com/sankety/spring-ai-rag-pipelines.git
cd spring-ai-rag-pipelines
```

### 2. Choose a model profile

Gemini is the default profile. Configure the API key and run both commands in the same terminal session (or add `GEMINI_API_KEY` to your IDE's run configuration environment variables):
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

To use Ollama instead, ensure the Ollama server is running and pull the configured chat and embedding models:
```bash
ollama pull llama3.2:3b
ollama pull nomic-embed-text
mvn spring-boot:run -Dspring-boot.run.profiles=ollama
```

The Ollama profile does not require a Gemini API key. It uses `ollama-rules-vector-store.json`, separate from the Gemini cache at `gemini-rules-vector-store.json`.

### 3. Test the API
```bash
curl "http://localhost:8080/rag/simple-vector-store?prompt=tell%20me%20about%20loyalty%20points"
```

### 4. Run Pipeline 02 with PGVector (optional)

Start the local PostgreSQL + `pgvector` service from the repository root:
```bash
docker compose -f src/main/resources/docker-compose.yml up -d
```

Keep the provider profile active along with `pgvector`. For Gemini, set `GEMINI_API_KEY` as shown above, then run:
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=gemini,pgvector
```

For Ollama, ensure its server and configured models are available, then run:
```bash
mvn spring-boot:run -Dspring-boot.run.profiles=ollama,pgvector -Dspring-boot.run.jvmArguments="-Duser.timezone=Asia/Kolkata"
```

The PGVector profile creates and seeds a provider-specific table; standard-tier documents are returned by default, and category can be added as an optional filter:
```bash
curl "http://localhost:8080/rag/pgvector?prompt=do%20loyalty%20points%20expire&tier=standard&category=loyalty"
curl "http://localhost:8080/rag/pgvector?prompt=do%20loyalty%20points%20expire&tier=platinum&category=loyalty"
```

Gemini uses 3072-dimensional embeddings with exact search (`index-type: NONE`), because PGVector's HNSW index supports at most 2000 dimensions. Ollama uses 768 dimensions with HNSW. The default profile selects the simple vector store and has no datasource settings, so Pipeline 01 does not require PostgreSQL. Local database settings can be overridden with `PGVECTOR_DB_URL`, `PGVECTOR_DB_USERNAME`, and `PGVECTOR_DB_PASSWORD`.

Stop the local service when it is no longer needed:
```bash
docker compose -f src/main/resources/docker-compose.yml down
```

### 5. Run Pipeline 03 material pricing tools (optional)

Pipeline 03 uses the same PostgreSQL service and provider profile combinations. The application initializes the `pg_trgm`
extension and `materials` table, then seeds the catalog once when the table is empty.

```bash
curl "http://localhost:8080/rag/tools/estimate?prompt=What%20is%20the%20price%20of%20Steel%20Pin"
curl "http://localhost:8080/rag/tools/estimate?prompt=Estimate%2050%20steel%20pins%20and%203%20rubber%20belts"
curl "http://localhost:8080/rag/tools/estimate?prompt=Price%20for%20ruber%20v%20belt"
```

## License & Liability

This project is licensed under the **MIT License** — see the [LICENSE](LICENSE) file for details. 

This software is provided **"AS IS"**, without warranty of any kind. The author(s) shall not be held liable for any damages, claims, unexpected API/cloud charges, or other liabilities arising from the use of this software.