# AI Production Incident Analyzer & Root Cause Assistant

A production-grade AI system that analyzes application logs and incidents to detect root causes and suggest fixes. Built for on-call engineers at scale.

## 🏗️ System Architecture

```
┌─────────────────────────────────────────────────────────────────┐
│                         Frontend (React)                         │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐          │
│  │ Log Upload   │  │ Topology     │  │ Dashboard    │          │
│  │              │  │ Input        │  │ & Timeline   │          │
│  └──────────────┘  └──────────────┘  └──────────────┘          │
└─────────────────────────────────────────────────────────────────┘
                              │
                              │ HTTP/REST
                              ▼
┌─────────────────────────────────────────────────────────────────┐
│                    Backend (Spring Boot)                        │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐          │
│  │ Log          │  │ Correlation  │  │ AI Service   │          │
│  │ Ingestion    │  │ Engine       │  │ Integration  │          │
│  └──────────────┘  └──────────────┘  └──────────────┘          │
│                              │                                   │
│                              ▼                                   │
│  ┌──────────────────────────────────────────────────┐           │
│  │         Event Queue (Kafka/In-Memory)            │           │
│  └──────────────────────────────────────────────────┘           │
└─────────────────────────────────────────────────────────────────┘
                              │
                    ┌─────────┴─────────┐
                    ▼                   ▼
        ┌──────────────────┐  ┌──────────────────┐
        │   PostgreSQL     │  │   OpenAI API     │
        │   (Incidents,    │  │   (GPT-4,        │
        │    Logs,         │  │    Embeddings)   │
        │    Topology)     │  │                  │
        └──────────────────┘  └──────────────────┘
```

## 🚀 Quick Start

### Prerequisites
- Java 17+
- Node.js 18+
- Docker & Docker Compose
- OpenAI API key

### Environment Setup

1. **Set OpenAI API Key**
   ```bash
   export OPENAI_API_KEY=your-api-key-here
   ```

2. **Start Infrastructure Services**
   ```bash
   cd docker
   docker-compose up -d postgres kafka zookeeper
   ```

3. **Run Backend**
   ```bash
   cd backend
   mvn spring-boot:run
   ```

4. **Run Frontend**
   ```bash
   cd frontend
   npm install
   npm start
   ```

5. **Access Application**
   - Frontend: http://localhost:3000
   - Backend API: http://localhost:8080
   - API Docs: http://localhost:8080/swagger-ui.html

## 📊 Features

- **Log Upload**: Support for JSON and text log formats
- **Service Topology**: Input microservices dependency graph
- **AI-Powered Analysis**: Automatic root cause detection and incident correlation
- **Executive Summaries**: High-level incident overviews
- **Runbook Generation**: Automated remediation steps
- **Error Propagation Chain**: Visual timeline of service failures

## 📝 Documentation

See [SETUP_GUIDE.md](SETUP_GUIDE.md) for detailed setup instructions.

## 🧪 Sample Data

See `samples/production-incidents/` for sample logs and topology data to test the system.

## 🛠️ Tech Stack

### Frontend
- React 18 + TypeScript
- Ant Design for professional dashboard UI
- Recharts for visualization

### Backend
- Java 17
- Spring Boot 3.x
- PostgreSQL
- Kafka (optional)

### AI Layer
- OpenAI GPT-4 for reasoning
- OpenAI Embeddings API for log clustering

## 📄 License

MIT License
