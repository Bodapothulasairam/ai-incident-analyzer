# Setup Guide

## Prerequisites

1. **Java 17+**
   ```bash
   java -version
   ```

2. **Node.js 18+**
   ```bash
   node -version
   ```

3. **Docker & Docker Compose**
   ```bash
   docker --version
   docker-compose --version
   ```

4. **OpenAI API Key**
   - Sign up at https://platform.openai.com
   - Create an API key
   - Set it as an environment variable: `export OPENAI_API_KEY=your-key`

## Step-by-Step Setup

### 1. Start Infrastructure Services

```bash
cd docker
docker-compose up -d postgres kafka zookeeper
```

Wait for services to be healthy (check with `docker-compose ps`).

### 2. Configure Backend

The backend will use the default PostgreSQL connection. If you need to customize, edit:
`backend/src/main/resources/application.yml`

### 3. Run Backend

```bash
cd backend
mvn clean install
mvn spring-boot:run
```

The backend will start on http://localhost:8080

### 4. Run Frontend

In a new terminal:

```bash
cd frontend
npm install
npm start
```

The frontend will start on http://localhost:3000

### 5. Test the System

1. Navigate to http://localhost:3000
2. Go to "Upload Logs" section
3. Upload the sample logs from `samples/production-incidents/sample-logs.json`
4. Go to "Service Topology" and add the topology from `samples/production-incidents/sample-topology.json`
5. Check "Incident Dashboard" to see the analysis results

## Troubleshooting

### Backend won't start
- Check if PostgreSQL is running: `docker ps`
- Check if port 8080 is available
- Verify OPENAI_API_KEY is set

### Frontend won't start
- Run `npm install` again
- Check if port 3000 is available
- Clear node_modules and reinstall: `rm -rf node_modules && npm install`

### Database connection errors
- Ensure PostgreSQL container is running: `docker-compose ps`
- Check database credentials in `application.yml`
- Verify PostgreSQL is accessible: `docker exec -it incident-analyzer-db psql -U postgres`

### OpenAI API errors
- Verify your API key is valid
- Check your OpenAI account has credits
- Review API rate limits

## Development Mode

For development, you can run services individually:

```bash
# Terminal 1: Infrastructure
docker-compose up postgres kafka zookeeper

# Terminal 2: Backend
cd backend && mvn spring-boot:run

# Terminal 3: Frontend
cd frontend && npm start
```

## Production Deployment

For production deployment, use Docker Compose:

```bash
cd docker
OPENAI_API_KEY=your-key docker-compose up -d
```
