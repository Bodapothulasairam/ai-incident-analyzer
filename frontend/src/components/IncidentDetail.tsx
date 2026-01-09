import React, { useEffect, useState } from 'react';
import {
  Card,
  Button,
  Typography,
  Tag,
  Descriptions,
  Collapse,
  Timeline,
  message,
  Spin,
} from 'antd';
import { ArrowLeftOutlined } from '@ant-design/icons';
import { Incident } from '../types';
import { incidentApi } from '../services/api';
import { LineChart, Line, XAxis, YAxis, CartesianGrid, Tooltip, Legend, ResponsiveContainer } from 'recharts';

const { Title, Paragraph } = Typography;
const { Panel } = Collapse;

interface IncidentDetailProps {
  incident: Incident;
  onBack: () => void;
  onRefresh: () => void;
}

const IncidentDetail: React.FC<IncidentDetailProps> = ({ incident, onBack, onRefresh }) => {
  const [loading, setLoading] = useState(false);
  const [fullIncident, setFullIncident] = useState<Incident>(incident);

  useEffect(() => {
    if (incident.id) {
      fetchFullIncident();
    }
  }, [incident.id]);

  const fetchFullIncident = async () => {
    if (!incident.id) return;
    setLoading(true);
    try {
      const data = await incidentApi.getIncident(incident.id);
      setFullIncident(data);
    } catch (error: any) {
      message.error(`Failed to fetch incident details: ${error.message || 'Unknown error'}`);
    } finally {
      setLoading(false);
    }
  };

  const getStatusColor = (status: string) => {
    switch (status) {
      case 'RESOLVED': return 'green';
      case 'ANALYZING': return 'blue';
      case 'DETECTED': return 'orange';
      case 'FALSE_POSITIVE': return 'default';
      default: return 'default';
    }
  };

  const getSeverityColor = (severity: string) => {
    switch (severity) {
      case 'CRITICAL': return 'red';
      case 'HIGH': return 'orange';
      case 'MEDIUM': return 'yellow';
      case 'LOW': return 'blue';
      default: return 'default';
    }
  };

  let errorPropagationChain: any[] = [];
  try {
    if (fullIncident.errorPropagationChain) {
      errorPropagationChain = JSON.parse(fullIncident.errorPropagationChain);
    }
  } catch (e) {
    // Ignore parse errors
  }

  let failurePatterns: any[] = [];
  try {
    if (fullIncident.failurePatterns) {
      failurePatterns = JSON.parse(fullIncident.failurePatterns);
    }
  } catch (e) {
    // Ignore parse errors
  }

  let runbookSteps: any[] = [];
  try {
    if (fullIncident.runbookSteps) {
      runbookSteps = JSON.parse(fullIncident.runbookSteps);
    }
  } catch (e) {
    // Ignore parse errors
  }

  let affectedServices: string[] = [];
  try {
    if (fullIncident.affectedServices) {
      affectedServices = JSON.parse(fullIncident.affectedServices);
    }
  } catch (e) {
    // Ignore parse errors
  }

  return (
    <div>
      <Button icon={<ArrowLeftOutlined />} onClick={onBack} style={{ marginBottom: 16 }}>
        Back to List
      </Button>

      <Spin spinning={loading}>
        <Card>
          <Title level={2}>Incident Details</Title>
          
          <Descriptions bordered column={2} style={{ marginBottom: 24 }}>
            <Descriptions.Item label="Incident ID">
              <code>{fullIncident.incidentId}</code>
            </Descriptions.Item>
            <Descriptions.Item label="Status">
              <Tag color={getStatusColor(fullIncident.status)}>{fullIncident.status}</Tag>
            </Descriptions.Item>
            <Descriptions.Item label="Severity">
              <Tag color={getSeverityColor(fullIncident.severity)}>{fullIncident.severity}</Tag>
            </Descriptions.Item>
            <Descriptions.Item label="Root Cause Service">
              {fullIncident.rootCauseService || 'N/A'}
            </Descriptions.Item>
            <Descriptions.Item label="Start Time">
              {new Date(fullIncident.startTime).toLocaleString()}
            </Descriptions.Item>
            <Descriptions.Item label="End Time">
              {fullIncident.endTime ? new Date(fullIncident.endTime).toLocaleString() : 'N/A'}
            </Descriptions.Item>
            <Descriptions.Item label="Log Count">
              {fullIncident.logCount || 0}
            </Descriptions.Item>
            <Descriptions.Item label="Affected Services">
              {affectedServices.length > 0 ? affectedServices.join(', ') : 'N/A'}
            </Descriptions.Item>
          </Descriptions>

          <Collapse defaultActiveKey={['1']} style={{ marginBottom: 16 }}>
            <Panel header="Executive Summary" key="1">
              <Paragraph>
                {fullIncident.executiveSummary || 'Analysis in progress...'}
              </Paragraph>
            </Panel>

            <Panel header="Root Cause Analysis" key="2">
              <Paragraph style={{ whiteSpace: 'pre-wrap' }}>
                {fullIncident.rootCauseAnalysis || 'Analysis in progress...'}
              </Paragraph>
            </Panel>

            <Panel header="Error Propagation Chain" key="3">
              {errorPropagationChain.length > 0 ? (
                <Timeline>
                  {errorPropagationChain.map((entry: any, index: number) => (
                    <Timeline.Item key={index} color="red">
                      <strong>{entry.service}</strong> - {entry.timestamp}
                      <br />
                      <small>{entry.error}: {entry.message}</small>
                    </Timeline.Item>
                  ))}
                </Timeline>
              ) : (
                <Paragraph>No propagation chain data available</Paragraph>
              )}
            </Panel>

            <Panel header="Failure Patterns" key="4">
              {failurePatterns.length > 0 ? (
                <ul>
                  {failurePatterns.map((pattern: any, index: number) => (
                    <li key={index}>
                      <strong>{pattern.pattern || 'Pattern'}:</strong> {pattern.description}
                    </li>
                  ))}
                </ul>
              ) : (
                <Paragraph>No failure patterns detected</Paragraph>
              )}
            </Panel>

            <Panel header="Recommendations" key="5">
              <Paragraph style={{ whiteSpace: 'pre-wrap' }}>
                {fullIncident.recommendations || 'No recommendations available'}
              </Paragraph>
            </Panel>

            <Panel header="Runbook Steps" key="6">
              {runbookSteps.length > 0 ? (
                <ol>
                  {runbookSteps.map((step: any, index: number) => (
                    <li key={index}>
                      <strong>Step {step.step || index + 1}:</strong> {step.action}
                      {step.expected && (
                        <div style={{ marginLeft: 20, color: '#666' }}>
                          Expected: {step.expected}
                        </div>
                      )}
                    </li>
                  ))}
                </ol>
              ) : (
                <Paragraph>No runbook steps available</Paragraph>
              )}
            </Panel>
          </Collapse>
        </Card>
      </Spin>
    </div>
  );
};

export default IncidentDetail;
