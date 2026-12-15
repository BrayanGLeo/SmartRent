import { ComponentFixture, TestBed } from '@angular/core/testing';
import { By } from '@angular/platform-browser';
import { signal } from '@angular/core';
import { of, throwError } from 'rxjs';
import { AdminPanel } from './admin';
import { AdminSharedStateService } from './admin-shared-state.service';
import { AdminUsersTab } from './tabs/admin-users-tab/admin-users-tab';
import { AdminInventoryTab } from './tabs/admin-inventory-tab/admin-inventory-tab';
import { AdminValidationTab } from './tabs/admin-validation-tab/admin-validation-tab';
import { AdminKpisTab } from './tabs/admin-kpis-tab/admin-kpis-tab';
import { AdminRabbitmqTab } from './tabs/admin-rabbitmq-tab/admin-rabbitmq-tab';
import { AdminKafkaTab } from './tabs/admin-kafka-tab/admin-kafka-tab';
import { ApiService } from '../../core/services/api/api.service';
import { AuthService, UserRole } from '../../core/services/auth/auth.service';

describe('AdminPanel & Modular Tabs', () => {
  let component: AdminPanel;
  let fixture: ComponentFixture<AdminPanel>;

  const accountSig = signal<any>({
    name: 'Brayan Admin',
    username: 'brayan@pepito123.onmicrosoft.com',
    idTokenClaims: { oid: '12345678-abcd', tid: '753ae9df-d5ec-4c6b-8227-b334fc775087', roles: ['ROLE_ADMIN'] }
  });
  const roleSig = signal<UserRole>('Administrador');

  const mockAuthService = {
    account: accountSig,
    userRole: roleSig
  };

  const mockApiService = {
    getAdminUsers: vi.fn(),
    getAllCatalog: vi.fn(),
    updateCatalogService: vi.fn(),
    createCatalogService: vi.fn(),
    deleteCatalogService: vi.fn(),
    getRentals: vi.fn(),
    updateRentalStatus: vi.fn(),
    getReportKpis: vi.fn(),
    getTopServices: vi.fn(),
    getRabbitQueues: vi.fn(),
    createRabbitQueue: vi.fn(),
    deleteRabbitQueue: vi.fn(),
    getRabbitExchanges: vi.fn(),
    createRabbitExchange: vi.fn(),
    deleteRabbitExchange: vi.fn(),
    getRabbitBindings: vi.fn(),
    createRabbitBinding: vi.fn(),
    deleteRabbitBinding: vi.fn(),
    getKafkaCluster: vi.fn(),
    getKafkaTopics: vi.fn(),
    getKafkaTopicDetail: vi.fn(),
    createKafkaTopic: vi.fn(),
    updateKafkaTopicConfig: vi.fn(),
    deleteKafkaTopic: vi.fn(),
    getKafkaConsumerGroups: vi.fn(),
    getKafkaConsumerGroupDetail: vi.fn()
  };

  beforeEach(async () => {
    localStorage.clear();
    vi.clearAllMocks();
    roleSig.set('Administrador');

    mockApiService.getAdminUsers.mockReturnValue(of([]));
    mockApiService.getAllCatalog.mockReturnValue(
      of([{ id: 99, sku: 'REM-99', name: 'Equipo Remoto', dailyPrice: 70000, isAvailable: true, totalStock: 3, availableStock: 2 }])
    );
    mockApiService.getRentals.mockReturnValue(
      of([{ id: 901, machineId: 1, userId: 'cliente@test.cl', startDate: '2026-10-01', endDate: '2026-10-05', status: 'SOLICITADO' }])
    );
    mockApiService.getReportKpis.mockReturnValue(
      of({
        range: 'last24h',
        dailyRentals: 14,
        totalRentals: 42,
        rentalsPerDay: [4, 5, 6, 7, 3, 3, 14],
        labels: ['Lun', 'Mar', 'Mié', 'Jue', 'Vie', 'Sáb', 'Dom'],
        rentalsByStatus: { SOLICITADO: 10, APROBADO: 12, EN_TERRENO: 15, DEVUELTO: 5 },
        topServices: [{ name: 'Excavadora Oruga Cat 320', count: 12 }],
        catalogSummary: { trackedMachines: 20, availableMachinesCount: 8, totalEvents: 5 }
      })
    );
    mockApiService.getTopServices.mockReturnValue(of([]));
    mockApiService.updateCatalogService.mockReturnValue(of({}));
    mockApiService.createCatalogService.mockReturnValue(of({ id: 500 }));
    mockApiService.deleteCatalogService.mockReturnValue(of({}));
    mockApiService.updateRentalStatus.mockReturnValue(of({}));

    mockApiService.getRabbitQueues.mockReturnValue(
      of([{ name: 'q.cmd.email', type: 'standard', durable: true, autoDelete: false, messages: 2, consumers: 1, isOfficial: true }])
    );
    mockApiService.getRabbitExchanges.mockReturnValue(
      of([{ name: 'cmd.direct', type: 'direct', durable: true, autoDelete: false, isOfficial: true }])
    );
    mockApiService.getRabbitBindings.mockReturnValue(
      of([{ id: 'email.send', propertiesKey: 'email.send', source: 'cmd.direct', destination: 'q.cmd.email', routingKey: 'email.send' }])
    );
    mockApiService.createRabbitQueue.mockReturnValue(of({}));
    mockApiService.deleteRabbitQueue.mockReturnValue(of({}));
    mockApiService.createRabbitExchange.mockReturnValue(of({}));
    mockApiService.deleteRabbitExchange.mockReturnValue(of({}));
    mockApiService.createRabbitBinding.mockReturnValue(of({}));
    mockApiService.deleteRabbitBinding.mockReturnValue(of({}));

    mockApiService.getKafkaCluster.mockReturnValue(
      of({
        clusterId: 'smartrent-cluster',
        controller: { id: 1, host: 'kafka-1', port: 29092 },
        brokerCount: 3,
        brokers: [
          { id: 1, host: 'kafka-1', port: 9092 },
          { id: 2, host: 'kafka-2', port: 9093 },
          { id: 3, host: 'kafka-3', port: 9094 }
        ]
      })
    );
    mockApiService.getKafkaTopics.mockReturnValue(
      of([
        { name: 'rentals.events', partitions: 3, replicationFactor: 3, underReplicatedPartitions: 0, configs: { 'cleanup.policy': 'delete', 'retention.ms': '604800000' } },
        { name: 'catalog.events', partitions: 3, replicationFactor: 3, underReplicatedPartitions: 0, configs: { 'cleanup.policy': 'compact,delete', 'retention.ms': '1209600000' } }
      ])
    );
    mockApiService.getKafkaTopicDetail.mockImplementation((name: string) =>
      of({ name, partitions: 3, partitionDetails: [{ partition: 0, leader: 1, replicas: [1, 2, 3], isr: [1, 2, 3], earliestOffset: 0, latestOffset: 5, messageCount: 5 }] })
    );
    mockApiService.createKafkaTopic.mockReturnValue(of({ name: 'custom.kafka' }));
    mockApiService.updateKafkaTopicConfig.mockReturnValue(of({ name: 'custom.kafka' }));
    mockApiService.deleteKafkaTopic.mockReturnValue(of({}));
    mockApiService.getKafkaConsumerGroups.mockReturnValue(
      of([{ groupId: 'audit-group', state: 'STABLE', isSimpleConsumerGroup: false }])
    );
    mockApiService.getKafkaConsumerGroupDetail.mockReturnValue(
      of({ groupId: 'audit-group', state: 'STABLE', memberCount: 1, members: [], totalLag: 0, offsets: [{ topic: 'rentals.events', partition: 0, currentOffset: 5, endOffset: 5, lag: 0 }] })
    );

    await TestBed.configureTestingModule({
      imports: [AdminPanel],
      providers: [
        { provide: AuthService, useValue: mockAuthService },
        { provide: ApiService, useValue: mockApiService }
      ]
    }).compileComponents();

    fixture = TestBed.createComponent(AdminPanel);
    component = fixture.componentInstance;
    fixture.detectChanges();
    await fixture.whenStable();
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  it('should compute role display, switch between all 6 tabs and manage users tab', () => {
    expect(component.currentUserRoleDisplay()).toBe('ADMIN');
    roleSig.set('JefeBodega');
    expect(component.currentUserRoleDisplay()).toBe('JEFE BODEGA');
    roleSig.set('Arrendatario');
    expect(component.currentUserRoleDisplay()).toBe('CLIENTE');
    roleSig.set('Auditor');
    expect(component.currentUserRoleDisplay()).toBe('AUDITOR');
    roleSig.set('None');
    expect(component.currentUserRoleDisplay()).toBe('ADMIN');

    const usersTab = fixture.debugElement.query(By.directive(AdminUsersTab)).componentInstance as AdminUsersTab;
    expect(usersTab.filteredUsers().length).toBeGreaterThan(0);

    usersTab.onTenantSelectChange('753ae9df-d5ec-4c6b-8227-b334fc775087');
    expect(usersTab.selectedTenantInfo()?.id).toBe('753ae9df-d5ec-4c6b-8227-b334fc775087');

    usersTab.viewUserIdentityCard(usersTab.users()[0]);
    expect(usersTab.isUserModalOpen()).toBe(true);
    usersTab.closeUserModal();
    expect(usersTab.isUserModalOpen()).toBe(false);

    mockApiService.getAdminUsers.mockReturnValue(
      of([{ id: 'u1', fullName: 'Remoto', email: 'remoto@test.cl', company: 'SmartRent', tenantId: '753ae9df-d5ec-4c6b-8227-b334fc775087', role: 'AUDITOR', status: 'ACTIVO', createdAt: '2026-01-01' }])
    );
    usersTab.syncTenantUsers();
    expect(usersTab.users().some(u => u.email === 'remoto@test.cl')).toBe(true);
  });

  it('should manage inventory tab CRUD and surface backend errors instead of swallowing them', () => {
    component.setTab('inventory');
    fixture.detectChanges();
    const invTab = fixture.debugElement.query(By.directive(AdminInventoryTab)).componentInstance as AdminInventoryTab;

    invTab.openCreateMachineModal();
    invTab.selectProductImage('/images/bomag-bw211.jpg');
    expect(invTab.getSelectedImageLabel()).toBe('Rodillo Bomag BW 211');

    invTab.machineForm.patchValue({
      sku: 'NEW-SKU-01',
      name: 'Compresor Atlas',
      category: 'GENERACION',
      dailyRate: 50000,
      totalStock: 5,
      availableStock: 3,
      assignedDepot: 'Patio Pudahuel Sur',
      status: 'DISPONIBLE',
      imageUrl: '/images/bomag-bw211.jpg'
    });
    invTab.saveMachine();
    expect(invTab.isMachineModalOpen()).toBe(false);
    expect(invTab.inventory().some(m => m.sku === 'NEW-SKU-01')).toBe(true);

    // Backend error on create should show error toast and keep modal open
    mockApiService.createCatalogService.mockReturnValue(throwError(() => ({ status: 500 })));
    invTab.openCreateMachineModal();
    invTab.machineForm.patchValue({
      sku: 'FAIL-SKU',
      name: 'Equipo Fallo',
      category: 'GENERACION',
      dailyRate: 50000,
      totalStock: 5,
      availableStock: 3,
      assignedDepot: 'Patio Pudahuel Sur',
      status: 'DISPONIBLE',
      imageUrl: '/images/bomag-bw211.jpg'
    });
    invTab.saveMachine();
    expect(invTab.isMachineModalOpen()).toBe(true);
    expect(component.shared.toasts().some(t => t.type === 'error')).toBe(true);
    invTab.closeMachineModal();

    const target = invTab.inventory()[0];
    invTab.confirmDeleteMachine(target);
    expect(component.shared.isConfirmModalOpen()).toBe(true);
    component.shared.executeConfirmAction();
    expect(mockApiService.deleteCatalogService).toHaveBeenCalledWith(target.id);
  });

  it('should manage validation tab dispatch/return and real KPIs tab data', () => {
    component.setTab('validation');
    fixture.detectChanges();
    const valTab = fixture.debugElement.query(By.directive(AdminValidationTab)).componentInstance as AdminValidationTab;

    const pending = valTab.pendingValidationOrders()[0];
    valTab.openInspectionModal(pending);
    valTab.approveAndDispatchOrder();
    expect(mockApiService.updateRentalStatus).toHaveBeenCalledWith(pending.id, 'EN_TERRENO');
    expect(valTab.validationOrders().find(o => o.id === pending.id)?.status).toBe('EN_TERRENO');

    // KPIs tab uses real response from ms-smartrent-report
    component.setTab('kpis');
    fixture.detectChanges();
    const kpisTab = fixture.debugElement.query(By.directive(AdminKpisTab)).componentInstance as AdminKpisTab;
    expect(kpisTab.kpisOnline()).toBe(true);
    expect(kpisTab.kpiMetrics().dailyRentals).toBe(14);
    expect(kpisTab.kpiMetrics().totalFleet).toBe(20);
    expect(kpisTab.topServices().length).toBe(1);

    kpisTab.setKpiRange('last7d');
    expect(mockApiService.getReportKpis).toHaveBeenCalledWith('last7d');
    expect(kpisTab.kpiMetrics().dailyRentals).toBe(42);
  });

  it('should load real RabbitMQ topology via BFF and manage CRUD + Kafka tab', () => {
    component.setTab('rabbitmq');
    fixture.detectChanges();
    const rabbitTab = fixture.debugElement.query(By.directive(AdminRabbitmqTab)).componentInstance as AdminRabbitmqTab;

    expect(rabbitTab.rabbitOnline()).toBe(true);
    expect(mockApiService.getRabbitQueues).toHaveBeenCalled();
    expect(rabbitTab.queues()[0].name).toBe('q.cmd.email');

    rabbitTab.openCreateQueueModal();
    rabbitTab.queueForm.patchValue({ name: 'q.cmd.custom', type: 'standard', purpose: 'Cola de prueba real' });
    rabbitTab.saveQueue();
    expect(mockApiService.createRabbitQueue).toHaveBeenCalled();
    expect(rabbitTab.queues().some(q => q.name === 'q.cmd.custom')).toBe(true);

    // RabbitMQ 503 error surfaces toast instead of faking success
    mockApiService.createRabbitExchange.mockReturnValue(throwError(() => ({ error: { error: 'Broker caído' } })));
    rabbitTab.openCreateExchangeModal();
    rabbitTab.exchangeForm.patchValue({ name: 'cmd.fail', type: 'topic', description: 'Exchange con fallo' });
    rabbitTab.saveExchange();
    expect(rabbitTab.exchanges().some(e => e.name === 'cmd.fail')).toBe(false);
    expect(component.shared.toasts().some(t => t.type === 'error')).toBe(true);

    // Kafka tab
    component.setTab('kafka');
    fixture.detectChanges();
    const kafkaTab = fixture.debugElement.query(By.directive(AdminKafkaTab)).componentInstance as AdminKafkaTab;
    expect(kafkaTab.kafkaOnline()).toBe(true);
    expect(kafkaTab.kafkaTopics().length).toBe(2);

    kafkaTab.openCreateKafkaTopicModal();
    kafkaTab.kafkaTopicForm.patchValue({ name: 'custom.kafka', partitions: 3, replicationFactor: 3, cleanupPolicy: 'delete', retentionMs: '604800000' });
    kafkaTab.saveKafkaTopic();
    expect(kafkaTab.kafkaTopics().some(t => t.name === 'custom.kafka')).toBe(true);
    expect(kafkaTab.formatRetention('604800000')).toContain('7 días');
  });

  it('should format shared helpers cleanly', () => {
    const shared = fixture.debugElement.injector.get(AdminSharedStateService);
    expect(shared.formatClp(150000)).toContain('150');
    expect(shared.getCategoryLabel('MOVIMIENTO_TIERRA')).toBe('Movimiento de Tierra');
    expect(shared.getRoleBadge('ADMIN').badgeClass).toBe('role-admin');
    expect(shared.getTenantName('753ae9df-d5ec-4c6b-8227-b334fc775087')).toContain('SmartRent');
  });
});
