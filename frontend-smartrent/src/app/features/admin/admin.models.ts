export type AdminTab = 'users' | 'inventory' | 'validation' | 'kpis' | 'rabbitmq' | 'kafka';

export interface TenantInfo {
  id: string;
  name: string;
  rut: string;
  headquarters: string;
  activeUsersCount: number;
  contactEmail: string;
  depotLocation: string;
  status: 'ACTIVO' | 'EN_MIGRACION';
}

export interface AdminUser {
  id: string | number;
  fullName: string;
  email: string;
  company: string;
  tenantId: string;
  role: 'ADMIN' | 'OPERADOR' | 'CLIENTE' | 'AUDITOR';
  status: 'ACTIVO' | 'INACTIVO';
  createdAt: string;
}

export type MachineCategory =
  | 'MOVIMIENTO_TIERRA'
  | 'COMPACTACION'
  | 'GENERACION'
  | 'ELEVACION'
  | 'HERRAMIENTAS'
  | 'ACCESORIOS';

export interface MachineItem {
  id: number | string;
  sku: string;
  name: string;
  category: MachineCategory;
  dailyRate: number;
  totalStock: number;
  availableStock: number;
  status: 'DISPONIBLE' | 'EN_MANTENCION' | 'SIN_STOCK';
  imageUrl: string;
  serialNumber?: string;
  location?: string;
  assignedDepot?: string;
  isOrderBlocked?: boolean;
}

export interface MachineValidationOrder {
  id: number | string;
  rentalCode: string;
  machineId: number | string;
  machineName: string;
  sku: string;
  lesseeName: string;
  company: string;
  tenantId: string;
  workSiteAddress: string;
  startDate: string;
  endDate: string;
  status: 'SOLICITADO' | 'EN_PREPARACION' | 'EN_TERRENO' | 'DEVUELTO' | 'EN_MANTENCION';
  horometerOut?: number;
  horometerIn?: number;
  inspectedBy?: string;
  inspectionDate?: string;
  notes?: string;
  fluidsChecked?: boolean;
  structureChecked?: boolean;
  securityKitChecked?: boolean;
  brakeEngineChecked?: boolean;
  checklistPassed?: boolean;
}

export interface RabbitExchange {
  name: string;
  type: 'direct' | 'topic' | 'fanout' | 'headers';
  durable: boolean;
  autoDelete: boolean;
  description?: string;
  isOfficial?: boolean;
}

export interface RabbitQueue {
  name: string;
  type: 'standard' | 'quorum' | 'dlq';
  durable: boolean;
  autoDelete: boolean;
  dlqAssociated?: string;
  purpose: string;
  messageCount: number;
  consumerCount: number;
  isOfficial?: boolean;
}

export interface RabbitBinding {
  id: string;
  propertiesKey?: string;
  source: string;
  destination: string;
  routingKey: string;
}

export interface KafkaBrokerInfo {
  id: number;
  host: string;
  port: number;
  rack?: string | null;
}

export interface KafkaClusterInfo {
  clusterId: string;
  controller?: KafkaBrokerInfo | null;
  brokerCount: number;
  brokers: KafkaBrokerInfo[];
}

export interface KafkaTopicInfo {
  name: string;
  internal?: boolean;
  partitions: number;
  replicationFactor: number;
  underReplicatedPartitions: number;
  configs: Record<string, string>;
  isOfficial?: boolean;
}

export interface KafkaConsumerGroupSummary {
  groupId: string;
  state: string;
  isSimpleConsumerGroup?: boolean;
}

export interface KafkaPartitionOffset {
  topic: string;
  partition: number;
  currentOffset: number;
  endOffset: number;
  lag: number;
}

export interface KafkaConsumerGroupDetail {
  groupId: string;
  state: string;
  coordinator?: KafkaBrokerInfo | null;
  memberCount: number;
  members: { consumerId: string; clientId: string; host: string; assignedPartitions: string[] }[];
  totalLag: number;
  offsets: KafkaPartitionOffset[];
}

export interface TopServiceMetric {
  sku: string;
  name: string;
  category: string;
  rentalsCount: number;
  occupancyPercent: number;
  revenueClp: number;
  imageUrl: string;
}

export interface RentalStatusMetric {
  status: string;
  label: string;
  count: number;
  percentage: number;
  color: string;
  description: string;
}

export interface AdminKpiMetrics {
  dailyRentals: number;
  dailyRentalsComparison: string;
  avgCycleHours: number;
  avgCycleDesc: string;
  activeMachines: number;
  totalFleet: number;
  occupancyPercent: number;
  activeDailyRevenueClp: number;
  activeDailyRevenueDesc: string;
}

export interface ToastNotification {
  id: string;
  type: 'success' | 'error' | 'warning' | 'info';
  title: string;
  message: string;
}
