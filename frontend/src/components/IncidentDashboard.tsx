import React, { useEffect, useState } from 'react';
import { Card, Table, Tag, Button, Space, message, Select, Typography, Spin } from 'antd';
import { ReloadOutlined } from '@ant-design/icons';
import { incidentApi } from '../services/api';
import { Incident } from '../types';
import IncidentDetail from './IncidentDetail';

const { Title } = Typography;
const { Option } = Select;

const IncidentDashboard: React.FC = () => {
  const [incidents, setIncidents] = useState<Incident[]>([]);
  const [loading, setLoading] = useState(false);
  const [selectedIncident, setSelectedIncident] = useState<Incident | null>(null);
  const [statusFilter, setStatusFilter] = useState<string>('');
  const [severityFilter, setSeverityFilter] = useState<string>('');

  const fetchIncidents = async () => {
    setLoading(true);
    try {
      const data = await incidentApi.listIncidents(
        statusFilter || undefined,
        severityFilter || undefined
      );
      setIncidents(data);
    } catch (error: any) {
      message.error(`Failed to fetch incidents: ${error.message || 'Unknown error'}`);
    } finally {
      setLoading(false);
    }
  };

  useEffect(() => {
    fetchIncidents();
  }, [statusFilter, severityFilter]);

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

  const columns = [
    {
      title: 'Incident ID',
      dataIndex: 'incidentId',
      key: 'incidentId',
      render: (text: string) => <code>{text.substring(0, 8)}...</code>,
    },
    {
      title: 'Start Time',
      dataIndex: 'startTime',
      key: 'startTime',
      render: (text: string) => new Date(text).toLocaleString(),
    },
    {
      title: 'Status',
      dataIndex: 'status',
      key: 'status',
      render: (status: string) => (
        <Tag color={getStatusColor(status)}>{status}</Tag>
      ),
    },
    {
      title: 'Severity',
      dataIndex: 'severity',
      key: 'severity',
      render: (severity: string) => (
        <Tag color={getSeverityColor(severity)}>{severity}</Tag>
      ),
    },
    {
      title: 'Root Cause Service',
      dataIndex: 'rootCauseService',
      key: 'rootCauseService',
    },
    {
      title: 'Log Count',
      dataIndex: 'logCount',
      key: 'logCount',
    },
    {
      title: 'Action',
      key: 'action',
      render: (_: any, record: Incident) => (
        <Button onClick={() => setSelectedIncident(record)}>View Details</Button>
      ),
    },
  ];

  if (selectedIncident) {
    return (
      <IncidentDetail
        incident={selectedIncident}
        onBack={() => setSelectedIncident(null)}
        onRefresh={fetchIncidents}
      />
    );
  }

  return (
    <div>
      <Card>
        <Space style={{ marginBottom: 16, width: '100%', justifyContent: 'space-between' }}>
          <Title level={2}>Incidents</Title>
          <Space>
            <Select
              placeholder="Filter by Status"
              allowClear
              style={{ width: 150 }}
              value={statusFilter || undefined}
              onChange={setStatusFilter}
            >
              <Option value="DETECTED">Detected</Option>
              <Option value="ANALYZING">Analyzing</Option>
              <Option value="RESOLVED">Resolved</Option>
              <Option value="FALSE_POSITIVE">False Positive</Option>
            </Select>
            <Select
              placeholder="Filter by Severity"
              allowClear
              style={{ width: 150 }}
              value={severityFilter || undefined}
              onChange={setSeverityFilter}
            >
              <Option value="CRITICAL">Critical</Option>
              <Option value="HIGH">High</Option>
              <Option value="MEDIUM">Medium</Option>
              <Option value="LOW">Low</Option>
            </Select>
            <Button icon={<ReloadOutlined />} onClick={fetchIncidents}>
              Refresh
            </Button>
          </Space>
        </Space>

        <Spin spinning={loading}>
          <Table
            dataSource={incidents}
            columns={columns}
            rowKey="id"
            pagination={{ pageSize: 10 }}
          />
        </Spin>
      </Card>
    </div>
  );
};

export default IncidentDashboard;
