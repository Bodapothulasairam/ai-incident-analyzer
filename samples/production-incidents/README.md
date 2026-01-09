# Sample Production Incident Data

This directory contains sample production incident data for testing the AI Incident Analyzer.

## Files

### sample-logs.json
A JSON file containing sample production logs demonstrating:
- Multiple services (user-service, payment-service, api-gateway, notification-service)
- Error propagation chain (database timeout → payment failure → user service error)
- Memory leak pattern (OutOfMemoryError)
- Correlation IDs and trace IDs for distributed tracing
- Stack traces for error analysis

### sample-topology.json
A service topology definition for an e-commerce microservices architecture:
- 8 services (API gateway, user, payment, order, notification services, plus database, cache, and message queue)
- 10 dependency relationships showing service interactions
- Timeout configurations and criticality flags

## Usage

1. **Upload Logs**: Use the "Upload Logs" section in the UI to upload `sample-logs.json`
2. **Import Topology**: Use the "Service Topology" section to import `sample-topology.json` or manually enter the topology
3. **Analyze**: The system will automatically correlate logs into incidents and perform AI analysis

## Expected Analysis Results

When analyzing the sample logs, the system should detect:

1. **Root Cause**: `payment-service` - Database connection timeout leading to cascading failures
2. **Error Propagation Chain**: 
   - payment-service (database timeout)
   → payment-service (payment processing failure)
   → user-service (service unavailable)
   → api-gateway (503 error)

3. **Failure Patterns**:
   - Database connection timeout
   - Connection pool exhaustion
   - Memory leak (OutOfMemoryError)
   - Cascading failure

4. **Severity**: CRITICAL (multiple errors, memory leak, service crash)

5. **Recommendations**: 
   - Increase database connection pool size
   - Add connection retry logic
   - Implement circuit breakers
   - Fix memory leak in payment-service
   - Add monitoring and alerting

## Customization

You can modify these files to test different scenarios:
- Different error types
- Different service architectures
- Different failure patterns
- Different correlation patterns
