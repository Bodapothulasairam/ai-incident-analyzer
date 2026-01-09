# Project Structure

```
ai-incident-analyzer/
├── backend/                    # Spring Boot Backend
│   ├── src/
│   │   ├── main/
│   │   │   ├── java/com/incidentanalyzer/
│   │   │   │   ├── IncidentAnalyzerApplication.java
│   │   │   │   ├── controller/        # REST Controllers
│   │   │   │   ├── service/           # Business Logic
│   │   │   │   ├── model/             # Entity Models
│   │   │   │   ├── repository/       # Data Access
│   │   │   │   ├── config/           # Configuration
│   │   │   │   └── ai/               # AI Integration
│   │   │   └── resources/
│   │   │       ├── application.yml
│   │   │       └── application-test.yml
│   │   └── test/                     # Unit Tests
│   └── pom.xml
│
├── frontend/                   # React Frontend
│   ├── src/
│   │   ├── components/         # React Components
│   │   │   ├── LogUpload.tsx
│   │   │   ├── ServiceTopologyInput.tsx
│   │   │   ├── IncidentDashboard.tsx
│   │   │   └── IncidentDetail.tsx
│   │   ├── services/           # API Services
│   │   │   └── api.ts
│   │   ├── types/              # TypeScript Types
│   │   │   └── index.ts
│   │   ├── App.tsx
│   │   └── index.tsx
│   ├── public/
│   ├── package.json
│   └── tsconfig.json
│
├── docker/                     # Docker Configuration
│   ├── docker-compose.yml      # Full stack orchestration
│   ├── Dockerfile.backend      # Backend container
│   └── Dockerfile.frontend     # Frontend container
│
├── samples/                    # Sample Data
│   └── production-incidents/
│       ├── sample-logs.json
│       ├── sample-topology.json
│       └── README.md
│
├── README.md                   # Main documentation
├── SETUP_GUIDE.md             # Setup instructions
├── .gitignore                 # Git ignore rules
└── PROJECT_STRUCTURE.md        # This file
```

## Key Components

### Backend
- **Controllers**: REST API endpoints for logs, incidents, and topology
- **Services**: Business logic for log ingestion, correlation, and AI analysis
- **Models**: JPA entities for logs, incidents, and service topology
- **AI Integration**: OpenAI GPT-4 and embeddings integration

### Frontend
- **Components**: React components for UI
- **Services**: API client for backend communication
- **Types**: TypeScript type definitions

### Docker
- **docker-compose.yml**: Orchestrates PostgreSQL, Kafka, backend, and frontend
- **Dockerfiles**: Container definitions for services

### Samples
- Production-like log data for testing
- Service topology examples
- Documentation for sample data
