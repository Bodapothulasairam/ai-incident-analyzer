import React, { useState } from 'react';
import { Card, Form, Input, Button, Table, Space, message, Modal } from 'antd';
import { PlusOutlined, DeleteOutlined } from '@ant-design/icons';
import { topologyApi } from '../services/api';
import { Service, Dependency } from '../types';

const ServiceTopologyInput: React.FC = () => {
  const [form] = Form.useForm();
  const [services, setServices] = useState<Service[]>([]);
  const [dependencies, setDependencies] = useState<Dependency[]>([]);
  const [loading, setLoading] = useState(false);
  const [serviceModalVisible, setServiceModalVisible] = useState(false);
  const [dependencyModalVisible, setDependencyModalVisible] = useState(false);
  const [serviceForm] = Form.useForm();
  const [dependencyForm] = Form.useForm();

  const handleAddService = (values: any) => {
    setServices([...services, values]);
    setServiceModalVisible(false);
    serviceForm.resetFields();
  };

  const handleAddDependency = (values: any) => {
    setDependencies([...dependencies, values]);
    setDependencyModalVisible(false);
    dependencyForm.resetFields();
  };

  const handleSubmit = async (values: any) => {
    if (services.length === 0) {
      message.warning('Please add at least one service');
      return;
    }

    setLoading(true);
    try {
      await topologyApi.createTopology(
        values.name,
        values.description,
        services,
        dependencies
      );
      message.success('Service topology created successfully!');
      form.resetFields();
      setServices([]);
      setDependencies([]);
    } catch (error: any) {
      message.error(`Failed to create topology: ${error.message || 'Unknown error'}`);
    } finally {
      setLoading(false);
    }
  };

  const serviceColumns = [
    { title: 'Name', dataIndex: 'name', key: 'name' },
    { title: 'Type', dataIndex: 'type', key: 'type' },
    { title: 'Environment', dataIndex: 'environment', key: 'environment' },
    { title: 'Version', dataIndex: 'version', key: 'version' },
    {
      title: 'Action',
      key: 'action',
      render: (_: any, record: Service, index: number) => (
        <Button
          icon={<DeleteOutlined />}
          danger
          onClick={() => setServices(services.filter((_, i) => i !== index))}
        />
      ),
    },
  ];

  const dependencyColumns = [
    { title: 'From', dataIndex: 'from', key: 'from' },
    { title: 'To', dataIndex: 'to', key: 'to' },
    { title: 'Type', dataIndex: 'type', key: 'type' },
    { title: 'Timeout (ms)', dataIndex: 'timeoutMs', key: 'timeoutMs' },
    { title: 'Critical', dataIndex: 'critical', key: 'critical', render: (val: boolean) => val ? 'Yes' : 'No' },
    {
      title: 'Action',
      key: 'action',
      render: (_: any, record: Dependency, index: number) => (
        <Button
          icon={<DeleteOutlined />}
          danger
          onClick={() => setDependencies(dependencies.filter((_, i) => i !== index))}
        />
      ),
    },
  ];

  return (
    <Card title="Service Topology">
      <Form form={form} onFinish={handleSubmit} layout="vertical">
        <Form.Item
          name="name"
          label="Topology Name"
          rules={[{ required: true, message: 'Please enter topology name' }]}
        >
          <Input placeholder="e.g., Production Microservices" />
        </Form.Item>
        <Form.Item name="description" label="Description">
          <Input.TextArea rows={3} placeholder="Describe your service topology" />
        </Form.Item>

        <div style={{ marginBottom: 16 }}>
          <Space>
            <Button
              type="dashed"
              icon={<PlusOutlined />}
              onClick={() => setServiceModalVisible(true)}
            >
              Add Service
            </Button>
            <Button
              type="dashed"
              icon={<PlusOutlined />}
              onClick={() => setDependencyModalVisible(true)}
            >
              Add Dependency
            </Button>
          </Space>
        </div>

        {services.length > 0 && (
          <Table
            dataSource={services}
            columns={serviceColumns}
            rowKey={(record, index) => index?.toString() || ''}
            pagination={false}
            style={{ marginBottom: 16 }}
          />
        )}

        {dependencies.length > 0 && (
          <Table
            dataSource={dependencies}
            columns={dependencyColumns}
            rowKey={(record, index) => index?.toString() || ''}
            pagination={false}
            style={{ marginBottom: 16 }}
          />
        )}

        <Form.Item>
          <Button type="primary" htmlType="submit" loading={loading}>
            Save Topology
          </Button>
        </Form.Item>
      </Form>

      <Modal
        title="Add Service"
        open={serviceModalVisible}
        onOk={() => serviceForm.submit()}
        onCancel={() => {
          setServiceModalVisible(false);
          serviceForm.resetFields();
        }}
      >
        <Form form={serviceForm} onFinish={handleAddService} layout="vertical">
          <Form.Item
            name="name"
            label="Service Name"
            rules={[{ required: true }]}
          >
            <Input />
          </Form.Item>
          <Form.Item
            name="type"
            label="Type"
            rules={[{ required: true }]}
          >
            <Input placeholder="API, DATABASE, CACHE, etc." />
          </Form.Item>
          <Form.Item name="environment" label="Environment">
            <Input />
          </Form.Item>
          <Form.Item name="version" label="Version">
            <Input />
          </Form.Item>
        </Form>
      </Modal>

      <Modal
        title="Add Dependency"
        open={dependencyModalVisible}
        onOk={() => dependencyForm.submit()}
        onCancel={() => {
          setDependencyModalVisible(false);
          dependencyForm.resetFields();
        }}
      >
        <Form form={dependencyForm} onFinish={handleAddDependency} layout="vertical">
          <Form.Item
            name="from"
            label="From Service"
            rules={[{ required: true }]}
          >
            <Input />
          </Form.Item>
          <Form.Item
            name="to"
            label="To Service"
            rules={[{ required: true }]}
          >
            <Input />
          </Form.Item>
          <Form.Item
            name="type"
            label="Type"
            rules={[{ required: true }]}
          >
            <Input placeholder="HTTP, GRPC, DATABASE, etc." />
          </Form.Item>
          <Form.Item name="timeoutMs" label="Timeout (ms)">
            <Input type="number" />
          </Form.Item>
          <Form.Item name="critical" valuePropName="checked">
            <Input type="checkbox" /> Critical
          </Form.Item>
        </Form>
      </Modal>
    </Card>
  );
};

export default ServiceTopologyInput;
