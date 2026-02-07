# Coding Buddy Chatbot

An AI-powered coding assistant that helps developers understand, write, and improve code. Built with Angular frontend and Spring Boot backend, supporting multiple LLM providers (OpenAI, Claude, Gemini).

## Features

### Core Features
- **Explain Code**: Get detailed explanations of code snippets
- **Generate Examples**: Generate practical code examples for concepts
- **Review Code**: Get code reviews with improvement suggestions

### Advanced Features
- **Multi-language Support**: Auto-detection for JavaScript, TypeScript, Python, Java, C++, Go, Rust, and more
- **Error Explanation**: Understand and fix error messages
- **Code Optimization**: Get performance improvement suggestions
- **Complexity Analysis**: Time & space complexity analysis (Big O notation)

### Backend Capabilities
- **Prompt Templates**: Specialized prompts for each operation
- **Conversation Memory**: Context-aware responses with chat history
- **Rate Limiting**: Protection against abuse
- **Streaming**: Real-time response streaming (SSE)
- **Cost Control**: Token usage tracking

## Architecture

```
┌─────────────────────┐     ┌─────────────────────┐     ┌─────────────────┐
│   Angular 19 UI     │────▶│   Spring Boot 3.2   │────▶│   LLM API       │
│   (Material Design) │◀────│   (WebFlux)         │◀────│ OpenAI/Claude/  │
│   Port: 4200        │     │   Port: 8080        │     │ Gemini          │
└─────────────────────┘     └─────────────────────┘     └─────────────────┘
```

## Prerequisites

- **Java 17** or higher
- **Node.js 18** or higher
- **Angular CLI 19**
- **Maven 3.8+**
- API key for at least one LLM provider

## Quick Start

### 1. Clone the Repository

```bash
git clone <repository-url>
cd CodingBuddyChatbot
```

### 2. Backend Setup

```bash
cd backend

# Set your API key (choose one or more)
# Windows PowerShell:
$env:OPENAI_API_KEY="your-openai-key"
$env:ANTHROPIC_API_KEY="your-anthropic-key"
$env:GEMINI_API_KEY="your-gemini-key"

# Windows CMD:
set OPENAI_API_KEY=your-openai-key

# Linux/Mac:
export OPENAI_API_KEY=your-openai-key

# Run the backend
mvn spring-boot:run
```

The backend will start on `http://localhost:8080`

### 3. Frontend Setup

```bash
cd frontend

# Install dependencies
npm install

# Start the development server
ng serve
```

The frontend will be available at `http://localhost:4200`

## Configuration

### Backend Configuration (application.yml)

```yaml
llm:
  provider: openai  # Options: openai, claude, gemini
  openai:
    api-key: ${OPENAI_API_KEY}
    model: gpt-4o
  claude:
    api-key: ${ANTHROPIC_API_KEY}
    model: claude-sonnet-4-20250514
  gemini:
    api-key: ${GEMINI_API_KEY}
    model: gemini-pro

rate-limit:
  enabled: true
  requests-per-minute: 20
  tokens-per-day: 100000
  max-concurrent-requests: 5
```

### Environment Variables

| Variable | Description | Required |
|----------|-------------|----------|
| `OPENAI_API_KEY` | OpenAI API key | Yes (if using OpenAI) |
| `ANTHROPIC_API_KEY` | Anthropic API key | Yes (if using Claude) |
| `GEMINI_API_KEY` | Google Gemini API key | Yes (if using Gemini) |

## API Endpoints

### Chat Operations

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/chat/explain` | Explain code snippet |
| POST | `/api/chat/generate` | Generate code examples |
| POST | `/api/chat/review` | Review code snippet |
| POST | `/api/chat/optimize` | Optimize code |
| POST | `/api/chat/complexity` | Analyze complexity |
| POST | `/api/chat/explain-error` | Explain error message |
| POST | `/api/chat/message` | General chat message |
| POST | `/api/chat/stream` | SSE streaming endpoint |

### Provider Management

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/chat/provider` | Get active provider |
| POST | `/api/chat/provider` | Switch provider |

### Session Management

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/chat/history/{sessionId}` | Get conversation history |
| DELETE | `/api/chat/history/{sessionId}` | Clear conversation |
| GET | `/api/chat/usage/{sessionId}` | Get token usage |
| GET | `/api/chat/stats` | Get session statistics |

### Rate Limiting

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/chat/rate-limit/stats` | Get rate limit stats |
| GET | `/api/chat/rate-limit/tokens/{clientId}` | Get remaining tokens |

### Health Check

| Method | Endpoint | Description |
|--------|----------|-------------|
| GET | `/api/chat/health` | Health check |

## Example Requests

### Explain Code

```bash
curl -X POST http://localhost:8080/api/chat/explain \
  -H "Content-Type: application/json" \
  -d '{
    "code": "const sum = (a, b) => a + b;",
    "language": "javascript"
  }'
```

### Generate Examples

```bash
curl -X POST http://localhost:8080/api/chat/generate \
  -H "Content-Type: application/json" \
  -d '{
    "code": "Array.prototype.map",
    "language": "javascript"
  }'
```

### Code Review

```bash
curl -X POST http://localhost:8080/api/chat/review \
  -H "Content-Type: application/json" \
  -d '{
    "code": "function foo(x) { return x * 2 }",
    "language": "javascript"
  }'
```

### Complexity Analysis

```bash
curl -X POST http://localhost:8080/api/chat/complexity \
  -H "Content-Type: application/json" \
  -d '{
    "code": "for(i=0;i<n;i++){for(j=0;j<n;j++){sum+=arr[i][j]}}",
    "language": "javascript"
  }'
```

### Explain Error

```bash
curl -X POST http://localhost:8080/api/chat/explain-error \
  -H "Content-Type: application/json" \
  -d '{
    "code": "const x = undefined; x.map()",
    "language": "javascript",
    "errorMessage": "TypeError: Cannot read property map of undefined"
  }'
```

## Project Structure

```
CodingBuddyChatbot/
├── frontend/                       # Angular 19 application
│   ├── src/
│   │   ├── app/
│   │   │   ├── core/              # Services, models
│   │   │   │   ├── models/
│   │   │   │   │   └── chat.models.ts
│   │   │   │   └── services/
│   │   │   │       ├── chat.service.ts
│   │   │   │       └── streaming.service.ts
│   │   │   └── features/
│   │   │       └── chat/          # Chat components
│   │   │           ├── chat.component.ts
│   │   │           ├── chat.component.html
│   │   │           └── components/
│   │   │               └── message-item/
│   │   └── environments/
│   ├── package.json
│   └── angular.json
├── backend/                        # Spring Boot 3.2 application
│   ├── src/main/java/com/codingbuddy/
│   │   ├── CodingBuddyApplication.java
│   │   ├── controller/
│   │   │   └── ChatController.java
│   │   ├── service/
│   │   │   ├── ChatService.java
│   │   │   ├── LlmService.java
│   │   │   ├── ConversationService.java
│   │   │   ├── PromptTemplateService.java
│   │   │   └── RateLimitService.java
│   │   ├── service/llm/
│   │   │   ├── LlmProvider.java
│   │   │   ├── OpenAiProvider.java
│   │   │   ├── ClaudeProvider.java
│   │   │   └── GeminiProvider.java
│   │   ├── model/
│   │   │   ├── ChatRequest.java
│   │   │   ├── ChatResponse.java
│   │   │   ├── Message.java
│   │   │   └── Conversation.java
│   │   ├── config/
│   │   │   ├── LlmConfig.java
│   │   │   ├── WebConfig.java
│   │   │   └── RateLimitConfig.java
│   │   └── filter/
│   │       └── RateLimitFilter.java
│   ├── src/main/resources/
│   │   ├── application.yml
│   │   └── prompts/               # Prompt templates
│   │       ├── explain-code.txt
│   │       ├── generate-example.txt
│   │       ├── review-code.txt
│   │       ├── optimize-code.txt
│   │       ├── complexity-analysis.txt
│   │       └── explain-error.txt
│   └── pom.xml
├── README.md
└── .gitignore
```

## Development

### Running Tests

**Backend:**
```bash
cd backend
mvn test
```

**Frontend:**
```bash
cd frontend
ng test
```

### Building for Production

**Backend:**
```bash
cd backend
mvn clean package -DskipTests
java -jar target/coding-buddy-0.0.1-SNAPSHOT.jar
```

**Frontend:**
```bash
cd frontend
ng build --configuration=production
```

## Supported Languages

The chatbot supports syntax highlighting and language-specific analysis for:

- JavaScript / TypeScript
- Python
- Java
- C / C++
- C#
- Go
- Rust
- PHP
- Ruby
- Swift
- Kotlin

## Troubleshooting

### Backend won't start
- Ensure Java 17+ is installed: `java -version`
- Check if port 8080 is available
- Verify API key is set correctly

### Frontend won't start
- Ensure Node.js 18+ is installed: `node -v`
- Check if port 4200 is available
- Run `npm install` to ensure dependencies are installed

### API Key Issues
- OpenAI: Get key from https://platform.openai.com/api-keys
- Claude: Get key from https://console.anthropic.com/
- Gemini: Get key from https://makersuite.google.com/app/apikey

### Rate Limit Exceeded
- Wait a minute before making more requests
- Configure higher limits in application.yml if needed

## Contributing

1. Fork the repository
2. Create a feature branch
3. Make your changes
4. Submit a pull request

## License

MIT License
