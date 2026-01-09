import React, { useState } from 'react';
import { Upload, Button, message, Card, Select, Space } from 'antd';
import { UploadOutlined } from '@ant-design/icons';
import { logApi } from '../services/api';
import type { UploadFile } from 'antd/es/upload/interface';

const { Option } = Select;

const LogUpload: React.FC = () => {
  const [loading, setLoading] = useState(false);
  const [fileList, setFileList] = useState<UploadFile[]>([]);
  const [format, setFormat] = useState<string>('text');

  const handleUpload = async () => {
    if (fileList.length === 0) {
      message.warning('Please select a file to upload');
      return;
    }

    const file = fileList[0].originFileObj;
    if (!file) return;

    setLoading(true);
    try {
      await logApi.uploadLogs(file, format);
      message.success('Logs uploaded successfully!');
      setFileList([]);
    } catch (error: any) {
      message.error(`Upload failed: ${error.message || 'Unknown error'}`);
    } finally {
      setLoading(false);
    }
  };

  const props = {
    fileList,
    beforeUpload: (file: File) => {
      setFileList([file]);
      return false; // Prevent auto upload
    },
    onRemove: () => {
      setFileList([]);
    },
  };

  return (
    <Card title="Upload Logs" style={{ marginBottom: 24 }}>
      <Space direction="vertical" style={{ width: '100%' }} size="large">
        <div>
          <label style={{ marginRight: 8 }}>Log Format:</label>
          <Select
            value={format}
            onChange={setFormat}
            style={{ width: 200 }}
          >
            <Option value="text">Text</Option>
            <Option value="json">JSON</Option>
          </Select>
        </div>
        <Upload {...props}>
          <Button icon={<UploadOutlined />}>Select File</Button>
        </Upload>
        <Button
          type="primary"
          onClick={handleUpload}
          loading={loading}
          disabled={fileList.length === 0}
        >
          Upload and Analyze
        </Button>
      </Space>
    </Card>
  );
};

export default LogUpload;
