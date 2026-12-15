import { Component, OnInit, effect, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { forkJoin } from 'rxjs';
import { ApiService } from '../../../../core/services/api/api.service';
import { RabbitBinding, RabbitExchange, RabbitQueue } from '../../admin.models';
import { AdminSharedStateService } from '../../admin-shared-state.service';

@Component({
  selector: 'app-admin-rabbitmq-tab',
  standalone: true,
  imports: [CommonModule, FormsModule, ReactiveFormsModule],
  templateUrl: './admin-rabbitmq-tab.html'
})
export class AdminRabbitmqTab implements OnInit {
  private readonly apiService = inject(ApiService);
  private readonly fb = inject(FormBuilder);
  private readonly shared = inject(AdminSharedStateService);

  public rabbitOnline = signal<boolean>(false);
  public isRabbitLoading = signal<boolean>(false);
  public exchanges = signal<RabbitExchange[]>([]);
  public queues = signal<RabbitQueue[]>([]);
  public bindings = signal<RabbitBinding[]>([]);

  public isQueueModalOpen = signal<boolean>(false);
  public isExchangeModalOpen = signal<boolean>(false);
  public isBindingModalOpen = signal<boolean>(false);

  public queueForm: FormGroup = this.fb.group({
    name: ['', [Validators.required, Validators.pattern(/^[a-zA-Z0-9._-]+$/), Validators.minLength(3)]],
    type: ['standard', [Validators.required]],
    durable: [true],
    autoDelete: [false],
    dlqAssociated: [''],
    purpose: ['', [Validators.required, Validators.minLength(5)]]
  });

  public exchangeForm: FormGroup = this.fb.group({
    name: ['', [Validators.required, Validators.pattern(/^[a-zA-Z0-9._-]+$/), Validators.minLength(3)]],
    type: ['direct', [Validators.required]],
    durable: [true],
    autoDelete: [false],
    description: ['', [Validators.required, Validators.minLength(5)]]
  });

  public bindingForm: FormGroup = this.fb.group({
    source: ['', [Validators.required]],
    destination: ['', [Validators.required]],
    routingKey: ['', [Validators.required, Validators.pattern(/^[a-zA-Z0-9.*#_-]+$/), Validators.minLength(2)]]
  });

  constructor() {
    effect(() => {
      this.shared.queuesCount.set(this.queues().length);
    });
  }

  ngOnInit(): void {
    this.loadRabbitTopology(false);
  }

  public loadRabbitTopology(showToastOnSuccess: boolean = true): void {
    this.isRabbitLoading.set(true);
    forkJoin({
      queues: this.apiService.getRabbitQueues(),
      exchanges: this.apiService.getRabbitExchanges(),
      bindings: this.apiService.getRabbitBindings()
    }).subscribe({
      next: ({ queues, exchanges, bindings }) => {
        this.isRabbitLoading.set(false);
        this.rabbitOnline.set(true);

        const mappedQueues: RabbitQueue[] = (Array.isArray(queues) ? queues : []).map((q: any) => ({
          name: q.name,
          type: q.type === 'dlq' || String(q.name || '').endsWith('.dlq') ? 'dlq' : (q.type || 'standard'),
          durable: q.durable !== false,
          autoDelete: Boolean(q.autoDelete),
          dlqAssociated: q.dlqAssociated,
          purpose: q.purpose || (q.isOfficial ? 'Cola oficial del ecosistema SmartRent' : 'Cola operativa RabbitMQ'),
          messageCount: Number(q.messages ?? q.messageCount ?? 0),
          consumerCount: Number(q.consumers ?? q.consumerCount ?? 0),
          isOfficial: Boolean(q.isOfficial)
        }));

        const mappedExchanges: RabbitExchange[] = (Array.isArray(exchanges) ? exchanges : []).map((e: any) => ({
          name: e.name,
          type: e.type || 'direct',
          durable: e.durable !== false,
          autoDelete: Boolean(e.autoDelete),
          description: e.description || (e.isOfficial ? 'Exchange oficial de SmartRent' : `Exchange ${e.type || 'direct'}`),
          isOfficial: Boolean(e.isOfficial)
        }));

        const mappedBindings: RabbitBinding[] = (Array.isArray(bindings) ? bindings : []).map((b: any, idx: number) => ({
          id: b.id || b.propertiesKey || `b-${idx}`,
          propertiesKey: b.propertiesKey || b.routingKey || b.id,
          source: b.source,
          destination: b.destination,
          routingKey: b.routingKey || ''
        }));

        this.queues.set(mappedQueues);
        this.exchanges.set(mappedExchanges);
        this.bindings.set(mappedBindings);

        if (showToastOnSuccess) {
          this.shared.showToast(
            'success',
            'RabbitMQ Sincronizado',
            `${mappedExchanges.length} exchanges, ${mappedQueues.length} colas y ${mappedBindings.length} bindings leídos del broker.`
          );
        }
      },
      error: () => {
        this.isRabbitLoading.set(false);
        this.rabbitOnline.set(false);
        if (this.queues().length === 0) {
          this.applyReferenceTopology();
        }
        if (showToastOnSuccess) {
          this.shared.showToast(
            'warning',
            'RabbitMQ Management API no disponible',
            'No se pudo conectar con el broker vía BFF; mostrando topología de referencia.'
          );
        }
      }
    });
  }

  private applyReferenceTopology(): void {
    this.exchanges.set([
      { name: 'cmd.direct', type: 'direct', durable: true, autoDelete: false, description: 'Enrutamiento directo de comandos operacionales.', isOfficial: true },
      { name: 'smartrent.exchange', type: 'direct', durable: true, autoDelete: false, description: 'Exchange de eventos de negocio para carrito y checkout.', isOfficial: true },
      { name: 'x.notify', type: 'direct', durable: true, autoDelete: false, description: 'Exchange directo de notificaciones y alistamiento.', isOfficial: true }
    ]);
    this.queues.set([
      { name: 'q.cmd.email', type: 'standard', durable: true, autoDelete: false, dlqAssociated: 'q.cmd.email.dlq', purpose: 'Despacho de notificaciones por correo al arrendatario.', messageCount: 0, consumerCount: 1, isOfficial: true },
      { name: 'q.cmd.prep', type: 'standard', durable: true, autoDelete: false, purpose: 'Generación de ticket de alistamiento en bodega.', messageCount: 0, consumerCount: 1, isOfficial: true },
      { name: 'q.rentals.order.created', type: 'standard', durable: true, autoDelete: false, purpose: 'Creación automática de arriendos desde órdenes de Checkout.', messageCount: 0, consumerCount: 1, isOfficial: true },
      { name: 'q.cmd.email.dlq', type: 'dlq', durable: true, autoDelete: false, purpose: 'Dead Letter Queue para contingencia de correos.', messageCount: 0, consumerCount: 0, isOfficial: true }
    ]);
    this.bindings.set([
      { id: 'email.send', propertiesKey: 'email.send', source: 'cmd.direct', destination: 'q.cmd.email', routingKey: 'email.send' },
      { id: 'order.created', propertiesKey: 'order.created', source: 'smartrent.exchange', destination: 'q.cmd.email', routingKey: 'order.created' },
      { id: 'order.created-rentals', propertiesKey: 'order.created', source: 'smartrent.exchange', destination: 'q.rentals.order.created', routingKey: 'order.created' },
      { id: 'smartrent.routing.checkout', propertiesKey: 'smartrent.routing.checkout', source: 'smartrent.exchange', destination: 'q.cmd.email', routingKey: 'smartrent.routing.checkout' },
      { id: 'prep', propertiesKey: 'prep', source: 'x.notify', destination: 'q.cmd.prep', routingKey: 'prep' }
    ]);
  }

  public restoreBaseTopology(showNotification: boolean = true): void {
    this.applyReferenceTopology();
    if (showNotification) {
      this.shared.showToast(
        'info',
        'Topología Oficial Cargada',
        'Se cargaron los 3 Exchanges, 4 Colas y 5 Bindings oficiales de SmartRent.'
      );
    }
  }

  public openCreateQueueModal(): void {
    this.queueForm.reset({ name: 'q.cmd.', type: 'standard', durable: true, autoDelete: false, dlqAssociated: '', purpose: '' });
    this.isQueueModalOpen.set(true);
  }

  public closeQueueModal(): void {
    this.isQueueModalOpen.set(false);
  }

  public saveQueue(): void {
    if (this.queueForm.invalid) {
      this.queueForm.markAllAsTouched();
      this.shared.showToast('error', 'Validación RabbitMQ', 'El nombre de la cola es obligatorio, sin espacios y solo caracteres alfanuméricos, puntos o guiones.');
      return;
    }

    const { name, type, durable, autoDelete, dlqAssociated, purpose } = this.queueForm.value;
    const cleanName = name.trim();
    if (this.queues().some(q => q.name.toLowerCase() === cleanName.toLowerCase())) {
      this.shared.showToast('error', 'Cola Existente', `Ya existe una cola registrada con el nombre "${cleanName}".`);
      return;
    }

    const newQueue: RabbitQueue = {
      name: cleanName,
      type,
      durable: !!durable,
      autoDelete: !!autoDelete,
      dlqAssociated: dlqAssociated?.trim() || undefined,
      purpose: purpose.trim(),
      messageCount: 0,
      consumerCount: 0,
      isOfficial: false
    };

    this.apiService.createRabbitQueue(newQueue).subscribe({
      next: () => {
        this.queues.update(list => [...list, newQueue]);
        this.rabbitOnline.set(true);
        this.closeQueueModal();
        this.shared.showToast('success', 'Cola Creada', `Cola ${cleanName} creada exitosamente en RabbitMQ.`);
      },
      error: (err) => {
        const msg = err?.error?.error || `No se pudo crear la cola ${cleanName} en RabbitMQ.`;
        this.shared.showToast('error', 'Error RabbitMQ', msg);
      }
    });
  }

  public confirmDeleteQueue(queue: RabbitQueue): void {
    this.shared.openConfirmModal(
      'Eliminar Cola de RabbitMQ',
      `¿Deseas eliminar permanentemente la cola "${queue.name}"? Los mensajes no consumidos serán descartados.`,
      () => {
        this.apiService.deleteRabbitQueue(queue.name).subscribe({
          next: () => {
            this.queues.update(list => list.filter(q => q.name !== queue.name));
            this.bindings.update(list => list.filter(b => b.destination !== queue.name));
            this.shared.showToast('success', 'Cola Eliminada', `Se eliminó la cola ${queue.name} del broker.`);
          },
          error: (err) => {
            const msg = err?.error?.error || `No se pudo eliminar la cola ${queue.name} en RabbitMQ.`;
            this.shared.showToast('error', 'Error RabbitMQ', msg);
          }
        });
      }
    );
  }

  public openCreateExchangeModal(): void {
    this.exchangeForm.reset({ name: 'cmd.', type: 'direct', durable: true, autoDelete: false, description: '' });
    this.isExchangeModalOpen.set(true);
  }

  public closeExchangeModal(): void {
    this.isExchangeModalOpen.set(false);
  }

  public saveExchange(): void {
    if (this.exchangeForm.invalid) {
      this.exchangeForm.markAllAsTouched();
      this.shared.showToast('error', 'Validación Exchange', 'El nombre del exchange es obligatorio, sin espacios y con sintaxis válida.');
      return;
    }

    const { name, type, durable, autoDelete, description } = this.exchangeForm.value;
    const cleanName = name.trim();
    if (this.exchanges().some(e => e.name.toLowerCase() === cleanName.toLowerCase())) {
      this.shared.showToast('error', 'Exchange Existente', `Ya existe un exchange llamado "${cleanName}".`);
      return;
    }

    const newEx: RabbitExchange = {
      name: cleanName,
      type,
      durable: !!durable,
      autoDelete: !!autoDelete,
      description: description.trim(),
      isOfficial: false
    };

    this.apiService.createRabbitExchange(newEx).subscribe({
      next: () => {
        this.exchanges.update(list => [...list, newEx]);
        this.rabbitOnline.set(true);
        this.closeExchangeModal();
        this.shared.showToast('success', 'Exchange Creado', `Exchange ${cleanName} (${type}) registrado en RabbitMQ.`);
      },
      error: (err) => {
        const msg = err?.error?.error || `No se pudo crear el exchange ${cleanName} en RabbitMQ.`;
        this.shared.showToast('error', 'Error RabbitMQ', msg);
      }
    });
  }

  public confirmDeleteExchange(exchange: RabbitExchange): void {
    this.shared.openConfirmModal(
      'Eliminar Exchange',
      `¿Deseas eliminar el exchange "${exchange.name}"? Se desenrutarán los bindings conectados.`,
      () => {
        this.apiService.deleteRabbitExchange(exchange.name).subscribe({
          next: () => {
            this.exchanges.update(list => list.filter(e => e.name !== exchange.name));
            this.bindings.update(list => list.filter(b => b.source !== exchange.name));
            this.shared.showToast('success', 'Exchange Eliminado', `Se eliminó el exchange ${exchange.name} del broker.`);
          },
          error: (err) => {
            const msg = err?.error?.error || `No se pudo eliminar el exchange ${exchange.name} en RabbitMQ.`;
            this.shared.showToast('error', 'Error RabbitMQ', msg);
          }
        });
      }
    );
  }

  public openCreateBindingModal(): void {
    const firstEx = this.exchanges()[0]?.name || 'cmd.direct';
    const firstQ = this.queues()[0]?.name || 'q.cmd.email';
    this.bindingForm.reset({ source: firstEx, destination: firstQ, routingKey: '' });
    this.isBindingModalOpen.set(true);
  }

  public closeBindingModal(): void {
    this.isBindingModalOpen.set(false);
  }

  public saveBinding(): void {
    if (this.bindingForm.invalid) {
      this.bindingForm.markAllAsTouched();
      this.shared.showToast('error', 'Routing Key Inválida', 'Ingresa una routingKey válida (ej: "email.send", "prep.#", "contract.*").');
      return;
    }

    const { source, destination, routingKey } = this.bindingForm.value;
    const cleanKey = routingKey.trim();
    const exists = this.bindings().some(b => b.source === source && b.destination === destination && b.routingKey === cleanKey);
    if (exists) {
      this.shared.showToast('warning', 'Binding duplicado', 'Ya existe un enlace con esta misma routing key.');
      return;
    }

    const newBinding: RabbitBinding = {
      id: cleanKey,
      propertiesKey: cleanKey,
      source,
      destination,
      routingKey: cleanKey
    };

    this.apiService.createRabbitBinding(newBinding).subscribe({
      next: () => {
        this.bindings.update(list => [...list, newBinding]);
        this.closeBindingModal();
        this.shared.showToast('success', 'Binding Creado', `Vinculado [${source}] -> (${cleanKey}) -> [${destination}].`);
      },
      error: (err) => {
        const msg = err?.error?.error || 'No se pudo crear el binding en RabbitMQ.';
        this.shared.showToast('error', 'Error RabbitMQ', msg);
      }
    });
  }

  public deleteBinding(binding: RabbitBinding): void {
    this.apiService.deleteRabbitBinding(binding).subscribe({
      next: () => {
        this.bindings.update(list =>
          list.filter(b => !(b.source === binding.source && b.destination === binding.destination && b.routingKey === binding.routingKey))
        );
        this.shared.showToast('info', 'Binding eliminado', `Se desvinculó ${binding.source} de ${binding.destination}.`);
      },
      error: (err) => {
        const msg = err?.error?.error || 'No se pudo eliminar el binding en RabbitMQ.';
        this.shared.showToast('error', 'Error RabbitMQ', msg);
      }
    });
  }
}
