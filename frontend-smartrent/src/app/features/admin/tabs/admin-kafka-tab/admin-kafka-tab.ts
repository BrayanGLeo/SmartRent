import { Component, OnInit, effect, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService } from '../../../../core/services/api/api.service';
import {
  KafkaClusterInfo,
  KafkaConsumerGroupDetail,
  KafkaConsumerGroupSummary,
  KafkaTopicInfo
} from '../../admin.models';
import { AdminSharedStateService } from '../../admin-shared-state.service';

@Component({
  selector: 'app-admin-kafka-tab',
  standalone: true,
  imports: [CommonModule, FormsModule, ReactiveFormsModule],
  templateUrl: './admin-kafka-tab.html'
})
export class AdminKafkaTab implements OnInit {
  private readonly apiService = inject(ApiService);
  private readonly fb = inject(FormBuilder);
  private readonly shared = inject(AdminSharedStateService);

  public kafkaOnline = signal<boolean>(false);
  public isKafkaLoading = signal<boolean>(false);
  public kafkaCluster = signal<KafkaClusterInfo>({
    clusterId: 'smartrent-cluster-ha',
    controller: { id: 1, host: 'kafka-1', port: 29092 },
    brokerCount: 3,
    brokers: [
      { id: 1, host: 'kafka-1', port: 9092 },
      { id: 2, host: 'kafka-2', port: 9093 },
      { id: 3, host: 'kafka-3', port: 9094 }
    ]
  });
  public kafkaTopics = signal<KafkaTopicInfo[]>([]);
  public kafkaGroups = signal<KafkaConsumerGroupSummary[]>([]);
  public selectedKafkaTopicDetail = signal<any | null>(null);
  public isKafkaTopicModalOpen = signal<boolean>(false);
  public isKafkaTopicConfigModalOpen = signal<boolean>(false);
  public editingKafkaTopic = signal<KafkaTopicInfo | null>(null);
  public isKafkaGroupDetailModalOpen = signal<boolean>(false);
  public selectedKafkaGroupDetail = signal<KafkaConsumerGroupDetail | null>(null);

  public kafkaTopicForm: FormGroup = this.fb.group({
    name: ['', [Validators.required, Validators.pattern(/^[a-zA-Z0-9._-]+$/), Validators.minLength(3)]],
    partitions: [3, [Validators.required, Validators.min(1), Validators.max(32)]],
    replicationFactor: [3, [Validators.required, Validators.min(1), Validators.max(3)]],
    cleanupPolicy: ['delete', [Validators.required]],
    retentionMs: ['604800000', [Validators.required, Validators.pattern(/^[0-9]+$/)]]
  });

  public kafkaTopicConfigForm: FormGroup = this.fb.group({
    partitions: [3, [Validators.required, Validators.min(1), Validators.max(32)]],
    cleanupPolicy: ['delete', [Validators.required]],
    retentionMs: ['604800000', [Validators.required, Validators.pattern(/^[0-9]+$/)]],
    minInsyncReplicas: ['2', [Validators.required, Validators.pattern(/^[1-3]$/)]]
  });

  constructor() {
    effect(() => {
      this.shared.kafkaTopicsCount.set(this.kafkaTopics().length);
    });
  }

  ngOnInit(): void {
    this.initializeKafkaTopology();
  }

  private initializeKafkaTopology(): void {
    this.kafkaTopics.set([
      { name: 'rentals.events', partitions: 3, replicationFactor: 3, underReplicatedPartitions: 0, configs: { 'cleanup.policy': 'delete', 'retention.ms': '604800000', 'min.insync.replicas': '2' }, isOfficial: true },
      { name: 'catalog.events', partitions: 3, replicationFactor: 3, underReplicatedPartitions: 0, configs: { 'cleanup.policy': 'compact,delete', 'retention.ms': '1209600000', 'min.insync.replicas': '2' }, isOfficial: true },
      { name: 'rentals.events-dlt', partitions: 3, replicationFactor: 3, underReplicatedPartitions: 0, configs: { 'cleanup.policy': 'delete', 'retention.ms': '2592000000', 'min.insync.replicas': '2' }, isOfficial: true },
      { name: 'catalog.events-dlt', partitions: 3, replicationFactor: 3, underReplicatedPartitions: 0, configs: { 'cleanup.policy': 'delete', 'retention.ms': '2592000000', 'min.insync.replicas': '2' }, isOfficial: true }
    ]);
    this.kafkaGroups.set([
      { groupId: 'audit-group', state: 'STABLE', isSimpleConsumerGroup: false },
      { groupId: 'report-group', state: 'STABLE', isSimpleConsumerGroup: false }
    ]);
    this.loadKafkaTopology(false);
  }

  public loadKafkaTopology(showToastOnSuccess: boolean = true): void {
    this.isKafkaLoading.set(true);
    this.apiService.getKafkaCluster?.().subscribe({
      next: (cluster: KafkaClusterInfo) => {
        if (cluster && Array.isArray(cluster.brokers)) {
          this.kafkaCluster.set(cluster);
          this.kafkaOnline.set(true);
        }
      },
      error: () => {
        this.kafkaOnline.set(false);
      }
    });

    this.apiService.getKafkaTopics?.().subscribe({
      next: (topics: KafkaTopicInfo[]) => {
        this.isKafkaLoading.set(false);
        if (Array.isArray(topics)) {
          this.kafkaTopics.set(topics.map(t => ({ ...t, isOfficial: this.isOfficialKafkaTopic(t.name) })));
          this.kafkaOnline.set(true);
          if (showToastOnSuccess) {
            this.shared.showToast('success', 'Cluster Kafka Sincronizado', `${topics.length} tópicos leídos vía BFF.`);
          }
        }
      },
      error: () => {
        this.isKafkaLoading.set(false);
        this.kafkaOnline.set(false);
        if (showToastOnSuccess) {
          this.shared.showToast('warning', 'Modo Referencia Kafka', 'No se pudo conectar al clúster; mostrando topología base HA.');
        }
      }
    });

    this.apiService.getKafkaConsumerGroups?.().subscribe({
      next: (groups: KafkaConsumerGroupSummary[]) => {
        if (Array.isArray(groups) && groups.length > 0) {
          this.kafkaGroups.set(groups);
        }
      },
      error: () => {}
    });
  }

  public openCreateKafkaTopicModal(): void {
    this.kafkaTopicForm.reset({ name: '', partitions: 3, replicationFactor: 3, cleanupPolicy: 'delete', retentionMs: '604800000' });
    this.isKafkaTopicModalOpen.set(true);
  }

  public closeKafkaTopicModal(): void {
    this.isKafkaTopicModalOpen.set(false);
  }

  public saveKafkaTopic(): void {
    if (this.kafkaTopicForm.invalid) {
      this.kafkaTopicForm.markAllAsTouched();
      this.shared.showToast('error', 'Validación Kafka', 'Verifica el nombre del tópico, particiones y factor de replicación.');
      return;
    }

    const { name, partitions, replicationFactor, cleanupPolicy, retentionMs } = this.kafkaTopicForm.value;
    const cleanName = String(name).trim();
    if (this.kafkaTopics().some(t => t.name.toLowerCase() === cleanName.toLowerCase())) {
      this.shared.showToast('error', 'Tópico Existente', `Ya existe el tópico "${cleanName}".`);
      return;
    }

    const configs = {
      'cleanup.policy': String(cleanupPolicy),
      'retention.ms': String(retentionMs),
      'min.insync.replicas': '2'
    };
    const payload = { name: cleanName, partitions: Number(partitions), replicationFactor: Number(replicationFactor), configs };
    const newTopic: KafkaTopicInfo = {
      name: cleanName,
      partitions: Number(partitions),
      replicationFactor: Number(replicationFactor),
      underReplicatedPartitions: 0,
      configs,
      isOfficial: this.isOfficialKafkaTopic(cleanName)
    };

    this.apiService.createKafkaTopic?.(payload).subscribe({
      next: () => {
        this.kafkaTopics.update(list => [...list, newTopic]);
        this.kafkaOnline.set(true);
        this.closeKafkaTopicModal();
        this.shared.showToast('success', 'Tópico Kafka Creado', `Tópico ${cleanName} (${partitions}P / ${replicationFactor}R) creado.`);
      },
      error: (err) => {
        const msg = err?.error?.error || `No se pudo crear el tópico ${cleanName} en Kafka.`;
        this.shared.showToast('error', 'Error Kafka', msg);
      }
    });
  }

  public openEditKafkaTopicModal(topic: KafkaTopicInfo): void {
    this.editingKafkaTopic.set(topic);
    this.kafkaTopicConfigForm.reset({
      partitions: topic.partitions || 3,
      cleanupPolicy: topic.configs?.['cleanup.policy'] || 'delete',
      retentionMs: topic.configs?.['retention.ms'] || '604800000',
      minInsyncReplicas: topic.configs?.['min.insync.replicas'] || '2'
    });
    this.isKafkaTopicConfigModalOpen.set(true);
  }

  public closeKafkaTopicConfigModal(): void {
    this.isKafkaTopicConfigModalOpen.set(false);
    this.editingKafkaTopic.set(null);
  }

  public saveKafkaTopicConfig(): void {
    const target = this.editingKafkaTopic();
    if (!target || this.kafkaTopicConfigForm.invalid) {
      this.kafkaTopicConfigForm.markAllAsTouched();
      return;
    }

    const { partitions, cleanupPolicy, retentionMs, minInsyncReplicas } = this.kafkaTopicConfigForm.value;
    const newPartitions = Number(partitions);
    if (newPartitions < target.partitions) {
      this.shared.showToast('error', 'Particiones Inválidas', 'Kafka no permite reducir particiones existentes.');
      return;
    }

    const updatedConfigs: Record<string, string> = {
      ...target.configs,
      'cleanup.policy': String(cleanupPolicy),
      'retention.ms': String(retentionMs),
      'min.insync.replicas': String(minInsyncReplicas)
    };

    this.apiService.updateKafkaTopicConfig?.(target.name, {
      partitions: newPartitions > target.partitions ? newPartitions : null,
      configs: updatedConfigs
    }).subscribe({
      next: () => {
        this.kafkaTopics.update(list =>
          list.map(t => (t.name === target.name ? { ...t, partitions: newPartitions, configs: updatedConfigs } : t))
        );
        this.closeKafkaTopicConfigModal();
        this.shared.showToast('success', 'Configuración Actualizada', `Políticas de ${target.name} actualizadas en Kafka.`);
      },
      error: (err) => {
        const msg = err?.error?.error || `No se pudo actualizar la configuración de ${target.name} en Kafka.`;
        this.shared.showToast('error', 'Error Kafka', msg);
      }
    });
  }

  public inspectKafkaTopic(topic: KafkaTopicInfo): void {
    this.apiService.getKafkaTopicDetail?.(topic.name).subscribe({
      next: (detail: any) => {
        this.selectedKafkaTopicDetail.set(detail);
      },
      error: () => {
        this.shared.showToast('warning', 'Sin detalle remoto', `No se pudieron leer las particiones de ${topic.name} desde Kafka.`);
      }
    });
  }

  public closeKafkaTopicDetail(): void {
    this.selectedKafkaTopicDetail.set(null);
  }

  public confirmDeleteKafkaTopic(topic: KafkaTopicInfo): void {
    this.shared.openConfirmModal(
      'Eliminar Tópico Kafka',
      `¿Deseas eliminar permanentemente el tópico "${topic.name}" del clúster Kafka?`,
      () => {
        this.apiService.deleteKafkaTopic?.(topic.name).subscribe({
          next: () => {
            this.kafkaTopics.update(list => list.filter(t => t.name !== topic.name));
            if (this.selectedKafkaTopicDetail()?.name === topic.name) {
              this.selectedKafkaTopicDetail.set(null);
            }
            this.shared.showToast('success', 'Tópico Eliminado', `Se eliminó el tópico ${topic.name}.`);
          },
          error: (err) => {
            const msg = err?.error?.error || `No se pudo eliminar el tópico ${topic.name} en Kafka.`;
            this.shared.showToast('error', 'Error Kafka', msg);
          }
        });
      }
    );
  }

  public inspectKafkaConsumerGroup(group: KafkaConsumerGroupSummary): void {
    this.apiService.getKafkaConsumerGroupDetail?.(group.groupId).subscribe({
      next: (detail: KafkaConsumerGroupDetail) => {
        this.selectedKafkaGroupDetail.set(detail);
        this.isKafkaGroupDetailModalOpen.set(true);
      },
      error: () => {
        this.shared.showToast('warning', 'Sin detalle de Consumer Group', `No se pudo consultar lag y offsets para ${group.groupId}.`);
      }
    });
  }

  public closeKafkaGroupDetailModal(): void {
    this.isKafkaGroupDetailModalOpen.set(false);
    this.selectedKafkaGroupDetail.set(null);
  }

  public isOfficialKafkaTopic(name: string): boolean {
    return ['rentals.events', 'catalog.events', 'rentals.events-dlt', 'catalog.events-dlt'].includes(name);
  }

  public formatRetention(ms?: string): string {
    const parsed = Number(ms);
    if (!ms || Number.isNaN(parsed) || parsed <= 0) {
      return ms || 'Default';
    }
    const days = Math.round(parsed / 86400000);
    if (days >= 1) {
      return `${days} días (${ms} ms)`;
    }
    const hours = Math.max(1, Math.round(parsed / 3600000));
    return `${hours} h (${ms} ms)`;
  }
}
