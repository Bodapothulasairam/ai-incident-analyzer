import React, { useState } from 'react';
import { Layout, Menu, Card } from 'antd';
import {
  DashboardOutlined,
  UploadOutlined,
  ApartmentOutlined,
} from '@ant-design/icons';
import LogUpload from './components/LogUpload';
import ServiceTopologyInput from './components/ServiceTopologyInput';
import IncidentDashboard from './components/IncidentDashboard';
import 'antd/dist/antd.css';

const { Header, Content, Sider } = Layout;

const App: React.FC = () => {
  const [selectedMenu, setSelectedMenu] = useState<string>('dashboard');

  const menuItems = [
    {
      key: 'dashboard',
      icon: <DashboardOutlined />,
      label: 'Incident Dashboard',
    },
    {
      key: 'upload',
      icon: <UploadOutlined />,
      label: 'Upload Logs',
    },
    {
      key: 'topology',
      icon: <ApartmentOutlined />,
      label: 'Service Topology',
    },
  ];

  const renderContent = () => {
    switch (selectedMenu) {
      case 'dashboard':
        return <IncidentDashboard />;
      case 'upload':
        return <LogUpload />;
      case 'topology':
        return <ServiceTopologyInput />;
      default:
        return <IncidentDashboard />;
    }
  };

  return (
    <Layout style={{ minHeight: '100vh' }}>
      <Header style={{ background: '#001529', color: '#fff', padding: '0 24px' }}>
        <h1 style={{ color: '#fff', margin: 0, lineHeight: '64px' }}>
          AI Production Incident Analyzer
        </h1>
      </Header>
      <Layout>
        <Sider width={200} style={{ background: '#fff' }}>
          <Menu
            mode="inline"
            selectedKeys={[selectedMenu]}
            items={menuItems}
            onClick={({ key }) => setSelectedMenu(key)}
            style={{ height: '100%', borderRight: 0 }}
          />
        </Sider>
        <Layout style={{ padding: '24px' }}>
          <Content>
            {renderContent()}
          </Content>
        </Layout>
      </Layout>
    </Layout>
  );
};

export default App;
