import axios from 'axios';
import { LogEntry, Incident, ServiceTopology, Service, Dependency } from '../types';

const API_BASE_URL = process.env.REACT_APP_API_URL || 'http://localhost:8080/api';

const api = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
});

export const logApi = {
  uploadLogs: async (file: File, format: string = 'text'): Promise<LogEntry[]> => {
    const formData = new FormData();
    formData.append('file', file);
    formData.append('format', format);
    const response = await api.post<LogEntry[]>('/logs/upload', formData, {
      headers: { 'Content-Type': 'multipart/form-data' },
    });
    return response.data;
  },

  ingestLogs: async (logsText: string, format: string = 'text'): Promise<LogEntry[]> => {
    const response = await api.post<LogEntry[]>(`/logs/ingest?format=${format}`, logsText, {
      headers: { 'Content-Type': 'text/plain' },
    });
    return response.data;
  },
};

export const incidentApi = {
  listIncidents: async (status?: string, severity?: string): Promise<Incident[]> => {
    const params = new URLSearchParams();
    if (status) params.append('status', status);
    if (severity) params.append('severity', severity);
    const response = await api.get<Incident[]>(`/incidents?${params.toString()}`);
    return response.data;
  },

  getActiveIncidents: async (): Promise<Incident[]> => {
    const response = await api.get<Incident[]>('/incidents/active');
    return response.data;
  },

  getIncident: async (id: number): Promise<Incident> => {
    const response = await api.get<Incident>(`/incidents/${id}`);
    return response.data;
  },

  getIncidentByUuid: async (incidentId: string): Promise<Incident> => {
    const response = await api.get<Incident>(`/incidents/incident-id/${incidentId}`);
    return response.data;
  },

  triggerAnalysis: async (id: number): Promise<void> => {
    await api.post(`/incidents/${id}/analyze`);
  },
};

export const topologyApi = {
  createTopology: async (
    name: string,
    description: string,
    services: Service[],
    dependencies: Dependency[]
  ): Promise<ServiceTopology> => {
    const response = await api.post<ServiceTopology>('/topology', {
      name,
      description,
      services,
      dependencies,
    });
    return response.data;
  },

  listTopologies: async (): Promise<ServiceTopology[]> => {
    const response = await api.get<ServiceTopology[]>('/topology');
    return response.data;
  },

  getTopology: async (id: number): Promise<ServiceTopology> => {
    const response = await api.get<ServiceTopology>(`/topology/${id}`);
    return response.data;
  },

  getTopologyByName: async (name: string): Promise<ServiceTopology> => {
    const response = await api.get<ServiceTopology>(`/topology/name/${name}`);
    return response.data;
  },
};

export default api;
