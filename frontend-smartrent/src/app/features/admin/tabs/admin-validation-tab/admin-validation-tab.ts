import { Component, OnInit, computed, effect, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService } from '../../../../core/services/api/api.service';
import { MachineItem, MachineValidationOrder } from '../../admin.models';
import { AdminSharedStateService } from '../../admin-shared-state.service';

@Component({
  selector: 'app-admin-validation-tab',
  standalone: true,
  imports: [CommonModule, FormsModule, ReactiveFormsModule],
  templateUrl: './admin-validation-tab.html'
})
export class AdminValidationTab implements OnInit {
  private readonly apiService = inject(ApiService);
  private readonly fb = inject(FormBuilder);
  private readonly shared = inject(AdminSharedStateService);

  public validationOrders = signal<MachineValidationOrder[]>([]);
  public isInspectionModalOpen = signal<boolean>(false);
  public inspectingOrder = signal<MachineValidationOrder | null>(null);

  public inspectionForm: FormGroup = this.fb.group({
    operatorName: ['Carlos Mendoza (Jefe de Bodega)', [Validators.required]],
    horometerOut: [1420, [Validators.required, Validators.min(0)]],
    fluidsChecked: [true, [Validators.requiredTrue]],
    structureChecked: [true, [Validators.requiredTrue]],
    securityKitChecked: [true, [Validators.requiredTrue]],
    brakeEngineChecked: [true, [Validators.requiredTrue]],
    notes: ['Equipo verificado en patio. Presión hidráulica 210 bar y combustible al 100%. Aprobado para despacho.']
  });

  public pendingValidationOrders = computed(() =>
    this.validationOrders().filter(o => o.status === 'SOLICITADO' || o.status === 'EN_PREPARACION')
  );

  public inFieldOrders = computed(() =>
    this.validationOrders().filter(o => o.status === 'EN_TERRENO')
  );

  constructor() {
    effect(() => {
      this.shared.pendingValidationCount.set(this.pendingValidationOrders().length);
    });
  }

  ngOnInit(): void {
    this.initializeValidationOrders();
  }

  public initializeValidationOrders(): void {
    const cached = localStorage.getItem('smartrent_validation_orders');
    if (cached) {
      try {
        const parsed = JSON.parse(cached);
        if (Array.isArray(parsed) && parsed.length > 0) {
          this.validationOrders.set(parsed);
          this.syncRemoteValidationOrders();
          return;
        }
      } catch {
        console.warn('Error reading cached validation orders');
      }
    }

    const defaultOrders: MachineValidationOrder[] = [
      { id: 1044, rentalCode: 'ARR-2026-1044', machineId: 1, machineName: 'Excavadora Oruga Cat 320', sku: 'CAT-320D', lesseeName: 'Constanza Valenzuela', company: 'Constructora Besalco S.A.', tenantId: 'TNT-BESALCO-03', workSiteAddress: 'Faena Autopista Vespucio Oriente Tramo II', startDate: '2026-10-20', endDate: '2026-10-27', status: 'EN_PREPARACION', horometerOut: 1420, notes: 'En preparación en taller de patio Pudahuel.' },
      { id: 1045, rentalCode: 'ARR-2026-1045', machineId: 2, machineName: 'Rodillo Compactador Bomag BW 211', sku: 'BOM-BW211', lesseeName: 'Daniela Soto Navarrete', company: 'Echeverría Izquierdo Ingeniería', tenantId: 'TNT-ECHEVERRIA-07', workSiteAddress: 'Faena Lo Boza Módulo B, Pudahuel', startDate: '2026-10-21', endDate: '2026-10-28', status: 'SOLICITADO', horometerOut: 890, notes: 'Solicitud aprobada comercialmente, pendiente inspección técnica de salida.' },
      { id: 1046, rentalCode: 'ARR-2026-1046', machineId: 3, machineName: 'Generador Diésel Cummins 50kVA Insonorizado', sku: 'CUM-50KVA', lesseeName: 'Carlos Mendoza Silva', company: 'Maquinarias Pudahuel Sur SpA', tenantId: 'TNT-PUDAHUEL-02', workSiteAddress: 'Faena Costanera Sur Módulo C', startDate: '2026-10-19', endDate: '2026-10-26', status: 'SOLICITADO', horometerOut: 650, notes: 'Generador solicitado para turno continuo.' },
      { id: 1042, rentalCode: 'ARR-2026-1042', machineId: 6, machineName: 'Miniexcavadora Terreno Komatsu PC35', sku: 'EXC-MINI35', lesseeName: 'Constanza Valenzuela', company: 'Constructora Besalco S.A.', tenantId: 'TNT-BESALCO-03', workSiteAddress: 'Faena Metro Línea 7 Estación Baquedano', startDate: '2026-10-10', endDate: '2026-10-22', status: 'EN_TERRENO', horometerOut: 1100, inspectedBy: 'Carlos Mendoza (Jefe de Bodega)', inspectionDate: '2026-10-10', checklistPassed: true, notes: 'Operando en faena de cliente.' },
      { id: 1043, rentalCode: 'ARR-2026-1043', machineId: 5, machineName: 'Sierra Circular DeWalt DWE575K 7-1/4"', sku: 'DEW-DWE575', lesseeName: 'Felipe Morales Tapia', company: 'Equipos Mineros Antofagasta Ltda', tenantId: 'TNT-ANTOF-04', workSiteAddress: 'Faena Minera Escondida Módulo 8', startDate: '2026-10-12', endDate: '2026-10-25', status: 'EN_TERRENO', horometerOut: 320, inspectedBy: 'Felipe Morales (Jefe de Bodega)', inspectionDate: '2026-10-12', checklistPassed: true, notes: 'Herramienta entregada con disco de tungsteno nuevo.' }
    ];

    this.validationOrders.set(defaultOrders);
    this.saveValidationOrdersToStorage();
    this.syncRemoteValidationOrders();
  }

  private syncRemoteValidationOrders(): void {
    this.apiService.getRentals().subscribe({
      next: (remoteRentals) => {
        if (!Array.isArray(remoteRentals) || remoteRentals.length === 0) return;
        const merged = [...this.validationOrders()];
        for (const r of remoteRentals) {
          const exists = merged.some(o => String(o.id) === String(r.id));
          if (!exists) {
            const matchedMach = this.shared.inventory().find(m => String(m.id) === String(r.machineId));
            merged.unshift({
              id: r.id,
              rentalCode: `ARR-2026-${r.id}`,
              machineId: r.machineId,
              machineName: r.machineName || matchedMach?.name || `Equipo Serie #${r.machineId}`,
              sku: matchedMach?.sku || `SKU-${r.machineId}`,
              lesseeName: r.lesseeName || r.userId || 'Cliente Corporativo',
              company: 'SmartRent Red CIAM',
              tenantId: '753ae9df-d5ec-4c6b-8227-b334fc775087',
              workSiteAddress: r.workSiteAddress || 'Faena Central RM',
              startDate: r.startDate,
              endDate: r.endDate,
              status: (r.status as any) || 'SOLICITADO',
              horometerOut: 1000,
              notes: 'Orden sincronizada desde ms-smartrent-rentals.'
            });
          }
        }
        this.validationOrders.set(merged);
        this.saveValidationOrdersToStorage();
      },
      error: () => {
        this.shared.showToast('warning', 'Arriendos remotos sin respuesta', 'Mostrando órdenes locales de bodega.');
      }
    });
  }

  private saveValidationOrdersToStorage(): void {
    localStorage.setItem('smartrent_validation_orders', JSON.stringify(this.validationOrders()));
  }

  public openInspectionModal(order: MachineValidationOrder): void {
    this.inspectingOrder.set(order);
    this.inspectionForm.reset({
      operatorName: 'Carlos Mendoza (Jefe de Bodega)',
      horometerOut: order.horometerOut || 1200,
      fluidsChecked: true,
      structureChecked: true,
      securityKitChecked: true,
      brakeEngineChecked: true,
      notes: `Inspección de pre-entrega para ${order.machineName} (${order.sku}). Niveles certificados y baliza de faena montada.`
    });
    this.isInspectionModalOpen.set(true);
  }

  public closeInspectionModal(): void {
    this.isInspectionModalOpen.set(false);
    this.inspectingOrder.set(null);
  }

  public approveAndDispatchOrder(): void {
    const order = this.inspectingOrder();
    if (!order) return;

    if (this.inspectionForm.invalid) {
      this.inspectionForm.markAllAsTouched();
      this.shared.showToast('warning', 'Checklist Obligatorio', 'Debes validar los 4 puntos del checklist técnico preoperacional.');
      return;
    }

    const mach = this.shared.inventory().find(m => m.sku === order.sku || m.id === order.machineId);
    if (mach && mach.availableStock <= 0) {
      this.shared.showToast('error', 'Stock Agotado', `El equipo ${mach.name} ya no tiene unidades disponibles en patio para despachar.`);
      return;
    }

    const formVal = this.inspectionForm.value;
    this.apiService.updateRentalStatus(order.id, 'EN_TERRENO').subscribe({
      next: () => {
        if (mach) {
          const nextStock = Math.max(0, mach.availableStock - 1);
          const updatedMach: MachineItem = {
            ...mach,
            availableStock: nextStock,
            status: nextStock === 0 ? 'SIN_STOCK' : mach.status
          };
          this.shared.inventory.update(list => list.map(m => (m.id === mach.id ? updatedMach : m)));
          localStorage.setItem('smartrent_catalog_inventory', JSON.stringify(this.shared.inventory()));
        }

        const updatedOrder: MachineValidationOrder = {
          ...order,
          status: 'EN_TERRENO',
          horometerOut: Number(formVal.horometerOut),
          inspectedBy: formVal.operatorName,
          inspectionDate: new Date().toISOString().split('T')[0],
          checklistPassed: true,
          notes: formVal.notes
        };

        this.validationOrders.update(list => list.map(o => (o.id === order.id ? updatedOrder : o)));
        this.saveValidationOrdersToStorage();
        this.closeInspectionModal();

        this.shared.showToast(
          'success',
          'Maquinaria Validada y Despachada',
          `El Jefe de Bodega validó y despachó a faena ${order.machineName} (Orden ${order.rentalCode}).`
        );
      },
      error: (err) => {
        const msg = err?.status === 400
          ? `Transición inválida hacia EN_TERRENO para la orden ${order.rentalCode}. Verifica el estado actual.`
          : `No se pudo confirmar el despacho de ${order.rentalCode} en ms-smartrent-rentals.`;
        this.shared.showToast('error', 'Error al despachar orden', msg);
      }
    });
  }

  public rejectOrderForMaintenance(): void {
    const order = this.inspectingOrder();
    if (!order) return;

    const mach = this.shared.inventory().find(m => m.sku === order.sku || m.id === order.machineId);
    if (mach) {
      const updatedMach: MachineItem = {
        ...mach,
        status: 'EN_MANTENCION',
        availableStock: Math.max(0, mach.availableStock - 1)
      };
      this.shared.inventory.update(list => list.map(m => (m.id === mach.id ? updatedMach : m)));
      localStorage.setItem('smartrent_catalog_inventory', JSON.stringify(this.shared.inventory()));
    }

    const updatedOrder: MachineValidationOrder = {
      ...order,
      status: 'EN_MANTENCION',
      notes: 'Rechazado por Jefe de Bodega en inspección: fallas mecánicas detectadas. Requiere reasignación de equipo.'
    };

    this.validationOrders.update(list => list.map(o => (o.id === order.id ? updatedOrder : o)));
    this.saveValidationOrdersToStorage();
    this.closeInspectionModal();

    this.shared.showToast(
      'warning',
      'Despacho Rechazado - A Taller',
      `El equipo ${order.machineName} no superó la inspección técnica de bodega y fue derivado a mantenimiento.`
    );
  }

  public receiveAndReturnMachine(order: MachineValidationOrder): void {
    this.shared.openConfirmModal(
      'Recepción y Devolución de Faena',
      `¿Confirmas la recepción en patio del equipo "${order.machineName}" (${order.sku}) devuelto de la faena "${order.workSiteAddress}"? Se reincorporará 1 unidad al stock disponible.`,
      () => {
        this.apiService.updateRentalStatus(order.id, 'DEVUELTO').subscribe({
          next: () => {
            const mach = this.shared.inventory().find(m => m.sku === order.sku || m.id === order.machineId);
            if (mach) {
              const nextStock = Math.min(mach.totalStock, mach.availableStock + 1);
              const updatedMach: MachineItem = {
                ...mach,
                availableStock: nextStock,
                status: nextStock > 0 ? 'DISPONIBLE' : mach.status
              };
              this.shared.inventory.update(list => list.map(m => (m.id === mach.id ? updatedMach : m)));
              localStorage.setItem('smartrent_catalog_inventory', JSON.stringify(this.shared.inventory()));
            }

            const updatedOrder: MachineValidationOrder = {
              ...order,
              status: 'DEVUELTO',
              notes: 'Equipo retornado de faena, inspeccionado sin daños estructurales y reingresado al stock de patio.'
            };
            this.validationOrders.update(list => list.map(o => (o.id === order.id ? updatedOrder : o)));
            this.saveValidationOrdersToStorage();

            this.shared.showToast(
              'success',
              'Equipo Devuelto a Stock',
              `Se recepcionó ${order.machineName} y se actualizó el stock disponible.`
            );
          },
          error: () => {
            this.shared.showToast('error', 'Error en devolución', `No se pudo registrar la devolución de ${order.rentalCode} en ms-smartrent-rentals.`);
          }
        });
      }
    );
  }
}
