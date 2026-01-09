export interface LogEntry {
  id?: number;
  timestamp: string;
  serviceName: string;
  logLevel: string;
  message: string;
  stackTrace?: string;
  errorType?: string;
  correlationId?: string;
  traceId?: string;
  spanId?: string;
  metadata?: string;
  incidentId?: number;
}

export interface Incident {
  id?: number;
  incidentId: string;
  startTime: string;
  endTime?: string;
  status: 'DETECTED' | 'ANALYZING' | 'RESOLVED' | 'FALSE_POSITIVE';
  rootCauseService?: string;
  severity: 'CRITICAL' | 'HIGH' | 'MEDIUM' | 'LOW';
  executiveSummary?: string;
  rootCauseAnalysis?: string;
  errorPropagationChain?: string;
  failurePatterns?: string;
  recommendations?: string;
  runbookSteps?: string;
  affectedServices?: string;
  logCount?: number;
  createdAt?: string;
  updatedAt?: string;
}

export interface ServiceTopology {
  id?: number;
  topologyId: string;
  name: string;
  description?: string;
  services: string; // JSON string
  dependencies: string; // JSON string
  createdAt?: string;
  updatedAt?: string;
}

export interface Service {
  name: string;
  type: string;
  environment?: string;
  version?: string;
}

export interface Dependency {
  from: string;
  to: string;
  type: string;
  timeoutMs?: number;
  critical?: boolean;
}
