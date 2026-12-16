import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService } from '../../../../core/services/api/api.service';
import { MachineCategory, MachineItem } from '../../admin.models';
import { AdminSharedStateService } from '../../admin-shared-state.service';

@Component({
  selector: 'app-admin-inventory-tab',
  standalone: true,
  imports: [CommonModule, FormsModule, ReactiveFormsModule],
  templateUrl: './admin-inventory-tab.html'
})
export class AdminInventoryTab implements OnInit {
  private readonly apiService = inject(ApiService);
  private readonly fb = inject(FormBuilder);
  private readonly shared = inject(AdminSharedStateService);

  public get inventory() {
    return this.shared.inventory;
  }

  public inventorySearchQuery = signal<string>('');
  public inventoryCategoryFilter = signal<string>('ALL');
  public inventoryStatusFilter = signal<string>('ALL');
  public isMachineModalOpen = signal<boolean>(false);
  public editingMachine = signal<MachineItem | null>(null);
  public isQuickEditModalOpen = signal<boolean>(false);
  public quickEditingMachine = signal<MachineItem | null>(null);
  public isImageGalleryOpen = signal<boolean>(false);
  public selectedProductImage = signal<string>('/images/cat-320.jpg');

  public readonly localCatalogImages: { label: string; url: string }[] = [
    { label: 'Excavadora Cat 320', url: '/images/cat-320.jpg' },
    { label: 'Rodillo Bomag BW 211', url: '/images/bomag-bw211.jpg' },
    { label: 'Generador Cummins 50kVA', url: '/images/cummins-50kva.jpg' },
    { label: 'Demoledor Bosch GSH 11E', url: '/images/bosch-gsh11e.jpg' },
    { label: 'Sierra DeWalt DWE575', url: '/images/dewalt-dwe575.jpg' },
    { label: 'Miniexcavadora Terreno', url: '/images/excavator.jpg' },
    { label: 'Grúa Móvil Grove', url: '/images/crane.jpg' },
    { label: 'Grupo Generador Industrial', url: '/images/generator.jpg' }
  ];

  public machineForm: FormGroup = this.fb.group({
    sku: ['', [Validators.required, Validators.maxLength(15), Validators.pattern(/^[a-zA-Z0-9-]{1,15}$/)]],
    name: [
      '',
      [
        Validators.required,
        Validators.maxLength(100),
        Validators.pattern(/^[a-zA-Z0-9áéíóúÁÉÍÓÚñÑ][a-zA-Z0-9áéíóúÁÉÍÓÚñÑ\s]{0,99}$/)
      ]
    ],
    category: ['MOVIMIENTO_TIERRA', [Validators.required]],
    dailyRate: [null, [Validators.required, Validators.min(1), Validators.max(999999999), Validators.pattern(/^[0-9]{1,9}$/)]],
    totalStock: [null, [Validators.required, Validators.min(1), Validators.max(99999), Validators.pattern(/^[0-9]{1,5}$/)]],
    availableStock: [null, [Validators.required, Validators.min(0), Validators.max(99999), Validators.pattern(/^[0-9]{1,5}$/)]],
    assignedDepot: ['Patio Pudahuel Sur', [Validators.required]],
    status: ['DISPONIBLE', [Validators.required]],
    imageUrl: ['/images/cat-320.jpg', [Validators.required]]
  });

  public quickEditForm: FormGroup = this.fb.group({
    dailyRate: [0, [Validators.required, Validators.min(1000)]],
    availableStock: [0, [Validators.required, Validators.min(0)]],
    totalStock: [0, [Validators.required, Validators.min(1)]],
    status: ['DISPONIBLE', [Validators.required]],
    assignedDepot: ['']
  });

  public filteredInventory = computed(() => {
    const query = this.inventorySearchQuery().toLowerCase().trim();
    const cat = this.inventoryCategoryFilter();
    const st = this.inventoryStatusFilter();

    return this.inventory().filter(m => {
      const matchesSearch =
        !query ||
        m.name.toLowerCase().includes(query) ||
        m.sku.toLowerCase().includes(query) ||
        (m.assignedDepot && m.assignedDepot.toLowerCase().includes(query));
      const matchesCat = cat === 'ALL' || m.category === cat;
      const matchesStatus = st === 'ALL' || m.status === st;
      return matchesSearch && matchesCat && matchesStatus;
    });
  });

  public fleetStats = computed(() => {
    const list = this.inventory();
    const total = list.reduce((acc, curr) => acc + (curr.totalStock || 0), 0);
    const available = list.reduce((acc, curr) => acc + (curr.availableStock || 0), 0);
    const inMaintenance = list
      .filter(m => m.status === 'EN_MANTENCION')
      .reduce((acc, curr) => acc + (curr.totalStock - curr.availableStock), 0);
    const inUse = Math.max(0, total - available - inMaintenance);
    const occupancyRate = total > 0 ? Math.round(((total - available) / total) * 100) : 0;
    return { total, available, inUse, inMaintenance, occupancyRate };
  });

  ngOnInit(): void {
    this.initializeInventory();
  }

  public initializeInventory(): void {
    const cached = localStorage.getItem('smartrent_catalog_inventory');
    if (cached) {
      try {
        const parsed = JSON.parse(cached);
        if (Array.isArray(parsed) && parsed.length > 0) {
          this.inventory.set(parsed);
          this.syncRemoteInventory();
          return;
        }
      } catch {
        console.warn('Error loading cached inventory');
      }
    }

    const initialMachines: MachineItem[] = [
      { id: 1, sku: 'CAT-320D', name: 'Excavadora Oruga Cat 320', category: 'MOVIMIENTO_TIERRA', dailyRate: 150000, totalStock: 6, availableStock: 2, status: 'DISPONIBLE', imageUrl: '/images/cat-320.jpg', serialNumber: 'CAT-320-001', assignedDepot: 'Patio Pudahuel Sur' },
      { id: 2, sku: 'BOM-BW211', name: 'Rodillo Compactador Bomag BW 211', category: 'COMPACTACION', dailyRate: 85000, totalStock: 5, availableStock: 3, status: 'DISPONIBLE', imageUrl: '/images/bomag-bw211.jpg', serialNumber: 'BMG-RC-909', assignedDepot: 'Patio La Negra Antofagasta' },
      { id: 3, sku: 'CUM-50KVA', name: 'Generador Diésel Cummins 50kVA Insonorizado', category: 'GENERACION', dailyRate: 60000, totalStock: 8, availableStock: 4, status: 'DISPONIBLE', imageUrl: '/images/cummins-50kva.jpg', serialNumber: 'CUM-50-GEN', assignedDepot: 'Patio Pudahuel Sur' },
      { id: 4, sku: 'BOS-GSH11E', name: 'Demoledor Bosch GSH 11 E Professional', category: 'HERRAMIENTAS', dailyRate: 25000, totalStock: 14, availableStock: 9, status: 'DISPONIBLE', imageUrl: '/images/bosch-gsh11e.jpg', serialNumber: 'BOS-GSH-11E', assignedDepot: 'Patio San Pedro Biobío' },
      { id: 5, sku: 'DEW-DWE575', name: 'Sierra Circular DeWalt DWE575K 7-1/4"', category: 'HERRAMIENTAS', dailyRate: 12000, totalStock: 20, availableStock: 12, status: 'DISPONIBLE', imageUrl: '/images/dewalt-dwe575.jpg', serialNumber: 'DEW-SC-575', assignedDepot: 'Patio Pudahuel Sur' },
      { id: 6, sku: 'EXC-MINI35', name: 'Miniexcavadora Terreno Komatsu PC35', category: 'MOVIMIENTO_TIERRA', dailyRate: 95000, totalStock: 4, availableStock: 1, status: 'DISPONIBLE', imageUrl: '/images/excavator.jpg', serialNumber: 'KOM-PC35-08', assignedDepot: 'Patio Central Pudahuel' },
      { id: 7, sku: 'CRN-RT550', name: 'Grúa Todo Terreno Grove RT550E 45T', category: 'ELEVACION', dailyRate: 320000, totalStock: 2, availableStock: 0, status: 'SIN_STOCK', imageUrl: '/images/crane.jpg', serialNumber: 'GRV-RT550-02', assignedDepot: 'Patio La Negra Antofagasta' },
      { id: 8, sku: 'GEN-IND100', name: 'Grupo Electrógeno Atlas Copco QAS 100', category: 'GENERACION', dailyRate: 90000, totalStock: 3, availableStock: 1, status: 'DISPONIBLE', imageUrl: '/images/generator.jpg', serialNumber: 'AC-QAS-100', assignedDepot: 'Patio San Pedro Biobío' }
    ];

    this.inventory.set(initialMachines);
    this.saveInventoryToStorage();
    this.syncRemoteInventory();
  }

  private syncRemoteInventory(): void {
    this.apiService.getAllCatalog().subscribe({
      next: (remoteMachines) => {
        if (!Array.isArray(remoteMachines) || remoteMachines.length === 0) {
          return;
        }
        const existingByKey = new Map(
          this.inventory().map(m => [String(m.id), m])
        );
        const synced: MachineItem[] = remoteMachines.map(rm => {
          const prev = existingByKey.get(String(rm.id));
          const totalStock = rm.totalStock !== undefined && rm.totalStock !== null ? Number(rm.totalStock) : (prev?.totalStock ?? 5);
          const availableStock = rm.availableStock !== undefined && rm.availableStock !== null
            ? Number(rm.availableStock)
            : (rm.isAvailable ? totalStock : 0);
          const isAvail = rm.isAvailable !== undefined ? Boolean(rm.isAvailable) : availableStock > 0;
          const status: 'DISPONIBLE' | 'EN_MANTENCION' | 'SIN_STOCK' =
            isAvail && availableStock > 0
              ? 'DISPONIBLE'
              : (prev?.status === 'EN_MANTENCION' ? 'EN_MANTENCION' : 'SIN_STOCK');
          return {
            id: rm.id,
            sku: rm.sku || rm.serialNumber || prev?.sku || `SKU-${rm.id}`,
            name: rm.name || prev?.name || `Equipo #${rm.id}`,
            category: this.mapRemoteCategory(rm.category, prev?.category),
            dailyRate: rm.dailyPrice || rm.pricePerDay || prev?.dailyRate || 50000,
            totalStock,
            availableStock,
            status,
            imageUrl: rm.imageUrl || prev?.imageUrl || '/images/cat-320.jpg',
            serialNumber: rm.serialNumber || prev?.serialNumber,
            assignedDepot: rm.locationDepot || prev?.assignedDepot || 'Patio Pudahuel Sur'
          };
        });
        this.inventory.set(synced);
        this.saveInventoryToStorage();
      },
      error: () => {
        this.shared.showToast('warning', 'Catálogo remoto sin respuesta', 'No se pudo sincronizar inventario desde ms-smartrent-catalog.');
      }
    });
  }

  private mapRemoteCategory(rawCategory: any, fallback?: MachineCategory): MachineCategory {
    const label = (typeof rawCategory === 'string' ? rawCategory : rawCategory?.name || '').toLowerCase();
    if (label.includes('eleva') || label.includes('grúa')) return 'ELEVACION';
    if (label.includes('genera') || label.includes('energ')) return 'GENERACION';
    if (label.includes('herramienta') || label.includes('eléctric') || label.includes('jard')) return 'HERRAMIENTAS';
    if (label.includes('compact')) return 'COMPACTACION';
    if (label.includes('pesada') || label.includes('movimiento') || label.includes('tierra')) return 'MOVIMIENTO_TIERRA';
    return fallback || 'MOVIMIENTO_TIERRA';
  }

  private saveInventoryToStorage(): void {
    localStorage.setItem('smartrent_catalog_inventory', JSON.stringify(this.inventory()));
  }

  public openCreateProductModal(): void {
    this.editingMachine.set(null);
    const defaultImg = '/images/cat-320.jpg';
    this.selectedProductImage.set(defaultImg);
    this.isImageGalleryOpen.set(false);
    this.machineForm.reset({
      sku: '',
      name: '',
      category: 'MOVIMIENTO_TIERRA',
      dailyRate: null,
      totalStock: null,
      availableStock: null,
      assignedDepot: 'Patio Pudahuel Sur',
      status: 'DISPONIBLE',
      imageUrl: defaultImg
    });
    this.isMachineModalOpen.set(true);
  }

  public openCreateMachineModal(): void {
    this.openCreateProductModal();
  }

  public openEditMachineModal(item: MachineItem): void {
    this.editingMachine.set(item);
    const imgUrl = item.imageUrl || '/images/cat-320.jpg';
    this.selectedProductImage.set(imgUrl);
    this.isImageGalleryOpen.set(false);
    this.machineForm.patchValue({
      sku: item.sku,
      name: item.name,
      category: item.category,
      dailyRate: item.dailyRate,
      totalStock: item.totalStock,
      availableStock: item.availableStock,
      assignedDepot: item.assignedDepot || 'Patio Pudahuel Sur',
      status: item.status,
      imageUrl: imgUrl
    });
    this.isMachineModalOpen.set(true);
  }

  public closeMachineModal(): void {
    this.isMachineModalOpen.set(false);
    this.editingMachine.set(null);
    this.isImageGalleryOpen.set(false);
  }

  public toggleImageGallery(): void {
    this.isImageGalleryOpen.update(v => !v);
  }

  public selectProductImage(url: string): void {
    this.selectedProductImage.set(url);
    this.machineForm.patchValue({ imageUrl: url });
    this.machineForm.get('imageUrl')?.markAsDirty();
  }

  public getSelectedImageLabel(): string {
    const url = this.selectedProductImage();
    const found = this.localCatalogImages.find(img => img.url === url);
    return found ? found.label : 'Imagen seleccionada';
  }

  public trackByImgUrl(_index: number, item: { label: string; url: string }): string {
    return item.url;
  }

  public preventSpaces(event: KeyboardEvent): void {
    if (event.key === ' ' || event.code === 'Space') {
      event.preventDefault();
    }
  }

  public preventFirstSpace(event: KeyboardEvent, currentVal: string | null | undefined): void {
    if ((event.key === ' ' || event.code === 'Space') && (!currentVal || currentVal.length === 0)) {
      event.preventDefault();
    }
  }

  public preventNonNumeric(event: KeyboardEvent): void {
    const allowed = ['Backspace', 'Tab', 'Enter', 'ArrowLeft', 'ArrowRight', 'Delete'];
    if (allowed.includes(event.key)) return;
    if (event.key === ' ' || !/^[0-9]$/.test(event.key)) {
      event.preventDefault();
    }
  }

  public onSkuInput(event: Event): void {
    const input = event.target as HTMLInputElement;
    let val = input.value.replace(/\s+/g, '').toUpperCase();
    if (val.length > 15) val = val.slice(0, 15);
    input.value = val;
    this.machineForm.get('sku')?.setValue(val);
  }

  public onNameInput(event: Event): void {
    const input = event.target as HTMLInputElement;
    let val = input.value;
    if (val.startsWith(' ')) val = val.trimStart();
    if (val.length > 100) val = val.slice(0, 100);
    input.value = val;
    this.machineForm.get('name')?.setValue(val);
  }

  public onNumericInput(event: Event, controlName: string, maxDigits: number): void {
    const input = event.target as HTMLInputElement;
    let val = input.value.replace(/[^0-9]/g, '');
    if (val.length > maxDigits) val = val.slice(0, maxDigits);
    input.value = val;
    this.machineForm.get(controlName)?.setValue(val === '' ? null : Number(val));
  }

  public saveMachine(): void {
    if (this.machineForm.invalid) {
      this.machineForm.markAllAsTouched();
      this.shared.showToast('warning', 'Campos incompletos o inválidos', 'Por favor completa todos los campos requeridos respetando las restricciones de formato.');
      return;
    }

    const formVal = this.machineForm.value;
    const sku = String(formVal.sku || '').trim();
    const name = String(formVal.name || '');
    const dailyRate = Number(formVal.dailyRate);
    const totalStock = Number(formVal.totalStock);
    const availableStock = Number(formVal.availableStock);

    if (availableStock > totalStock) {
      this.shared.showToast('warning', 'Stock inconsistente', 'El stock disponible en patio no puede superar la flota total.');
      return;
    }

    let status: 'DISPONIBLE' | 'EN_MANTENCION' | 'SIN_STOCK' = formVal.status || 'DISPONIBLE';
    if (availableStock === 0 && status === 'DISPONIBLE') {
      status = 'SIN_STOCK';
    }

    const current = this.editingMachine();
    if (current) {
      const updated: MachineItem = {
        ...current,
        sku,
        name,
        category: formVal.category,
        dailyRate,
        totalStock,
        availableStock,
        assignedDepot: formVal.assignedDepot,
        status,
        imageUrl: formVal.imageUrl
      };

      this.apiService.updateCatalogService(current.id, {
        ...updated,
        dailyPrice: updated.dailyRate,
        totalStock: updated.totalStock,
        availableStock: updated.availableStock,
        isAvailable: updated.availableStock > 0 && updated.status !== 'EN_MANTENCION',
        status: updated.status
      }).subscribe({
        next: (savedRemote: any) => {
          const syncedItem: MachineItem = {
            ...updated,
            totalStock: savedRemote?.totalStock ?? updated.totalStock,
            availableStock: savedRemote?.availableStock ?? updated.availableStock
          };
          this.inventory.update(list => list.map(m => (m.id === current.id ? syncedItem : m)));
          this.saveInventoryToStorage();
          this.closeMachineModal();
          this.shared.showToast('success', 'Producto modificado', `Inventario actualizado para ${syncedItem.name}.`);
        },
        error: (err) => {
          const msg = err?.status === 404
            ? `El equipo #${current.id} no existe en ms-smartrent-catalog.`
            : `No se pudo actualizar ${updated.name} en el servidor.`;
          this.shared.showToast('error', 'Error al actualizar equipo', msg);
        }
      });
    } else {
      const newMachine: MachineItem = {
        id: Date.now(),
        sku,
        name,
        category: formVal.category,
        dailyRate,
        totalStock,
        availableStock,
        assignedDepot: formVal.assignedDepot,
        status,
        imageUrl: formVal.imageUrl
      };

      this.apiService.createCatalogService(newMachine).subscribe({
        next: (created: any) => {
          const savedItem: MachineItem = { ...newMachine, id: created?.id ?? newMachine.id };
          this.inventory.update(list => [savedItem, ...list]);
          this.saveInventoryToStorage();
          this.closeMachineModal();
          this.shared.showToast('success', 'Producto creado', `Se incorporó ${savedItem.name} al catálogo.`);
        },
        error: () => {
          this.shared.showToast('error', 'Error al crear equipo', `No se pudo registrar ${newMachine.name} en ms-smartrent-catalog.`);
        }
      });
    }
  }

  public openQuickEditModal(item: MachineItem): void {
    this.quickEditingMachine.set(item);
    this.quickEditForm.patchValue({
      dailyRate: item.dailyRate,
      availableStock: item.availableStock,
      totalStock: item.totalStock,
      status: item.status,
      assignedDepot: item.assignedDepot || 'Patio Pudahuel Sur'
    });
    this.isQuickEditModalOpen.set(true);
  }

  public closeQuickEditModal(): void {
    this.isQuickEditModalOpen.set(false);
    this.quickEditingMachine.set(null);
  }

  public saveQuickEdit(): void {
    const item = this.quickEditingMachine();
    if (!item || this.quickEditForm.invalid) {
      this.shared.showToast('warning', 'Valores inválidos', 'Revisa la tarifa y stock ingresados.');
      return;
    }

    const { dailyRate, availableStock, totalStock, status, assignedDepot } = this.quickEditForm.value;
    if (availableStock > totalStock) {
      this.shared.showToast('warning', 'Stock excedido', 'El stock disponible no puede superar la flota total.');
      return;
    }

    const resolvedStatus: 'DISPONIBLE' | 'EN_MANTENCION' | 'SIN_STOCK' =
      availableStock === 0 && status === 'DISPONIBLE' ? 'SIN_STOCK' : status;

    const updated: MachineItem = {
      ...item,
      dailyRate: Number(dailyRate),
      availableStock: Number(availableStock),
      totalStock: Number(totalStock),
      assignedDepot,
      status: resolvedStatus
    };

    this.apiService.updateCatalogService(item.id, {
      dailyPrice: updated.dailyRate,
      availableStock: updated.availableStock,
      totalStock: updated.totalStock,
      status: updated.status,
      isAvailable: updated.availableStock > 0 && updated.status !== 'EN_MANTENCION'
    }).subscribe({
      next: (savedRemote: any) => {
        const syncedItem: MachineItem = {
          ...updated,
          totalStock: savedRemote?.totalStock ?? updated.totalStock,
          availableStock: savedRemote?.availableStock ?? updated.availableStock
        };
        this.inventory.update(list => list.map(m => (m.id === item.id ? syncedItem : m)));
        this.saveInventoryToStorage();
        this.closeQuickEditModal();
        this.shared.showToast(
          'success',
          'Stock y Tarifa Sincronizados',
          `${item.sku}: Tarifa ${this.formatClp(dailyRate)} / Disp: ${syncedItem.availableStock} de ${syncedItem.totalStock}.`
        );
      },
      error: () => {
        this.shared.showToast('error', 'Error de sincronización', `No se pudo actualizar ${item.sku} en ms-smartrent-catalog.`);
      }
    });
  }

  public toggleMaintenance(item: MachineItem): void {
    const goingToMaintenance = item.status !== 'EN_MANTENCION';
    const newAvailable = goingToMaintenance
      ? Math.max(0, item.availableStock - 1)
      : Math.min(item.totalStock, item.availableStock + 1);
    const updated: MachineItem = {
      ...item,
      status: goingToMaintenance ? 'EN_MANTENCION' : (newAvailable > 0 ? 'DISPONIBLE' : 'SIN_STOCK'),
      availableStock: newAvailable
    };

    this.apiService.updateCatalogService(item.id, {
      status: updated.status,
      availableStock: updated.availableStock,
      isAvailable: !goingToMaintenance && newAvailable > 0
    }).subscribe({
      next: () => {
        this.inventory.update(list => list.map(m => (m.id === item.id ? updated : m)));
        this.saveInventoryToStorage();
        this.shared.showToast(
          goingToMaintenance ? 'warning' : 'success',
          goingToMaintenance ? 'Equipo a Taller Técnico' : 'Equipo Reintegrado',
          goingToMaintenance
            ? `${item.name} enviado a mantención técnica preventiva.`
            : `${item.name} volvió a servicio en patio (Stock: ${newAvailable}).`
        );
      },
      error: () => {
        this.shared.showToast('error', 'Error al cambiar mantención', `No se pudo sincronizar el estado de ${item.name} en el servidor.`);
      }
    });
  }

  public toggleOrderBlock(item: MachineItem): void {
    const nextBlocked = !item.isOrderBlocked;
    const updated: MachineItem = {
      ...item,
      isOrderBlocked: nextBlocked,
      status: nextBlocked ? 'SIN_STOCK' : (item.availableStock > 0 ? 'DISPONIBLE' : 'SIN_STOCK')
    };

    this.apiService.updateCatalogService(item.id, {
      isAvailable: !nextBlocked && item.availableStock > 0,
      status: updated.status
    }).subscribe({
      next: () => {
        this.inventory.update(list => list.map(m => (m.id === item.id ? updated : m)));
        this.saveInventoryToStorage();
        this.shared.showToast(
          nextBlocked ? 'warning' : 'success',
          nextBlocked ? 'Pedidos Bloqueados' : 'Pedidos Desbloqueados',
          nextBlocked
            ? `Se bloquearon nuevos arriendos para ${item.sku}.`
            : `Se reactivó la recepción de pedidos para ${item.sku}.`
        );
      },
      error: () => {
        this.shared.showToast('error', 'Error al actualizar bloqueo', `No se pudo cambiar la disponibilidad de ${item.sku}.`);
      }
    });
  }

  public confirmDeleteMachine(item: MachineItem): void {
    this.shared.openConfirmModal(
      'Dar de Baja Equipo',
      `¿Deseas dar de baja del catálogo el equipo "${item.name}" (SKU: ${item.sku})? Se revocarán futuras reservas.`,
      () => {
        this.apiService.deleteCatalogService(item.id).subscribe({
          next: () => {
            this.inventory.update(list => list.filter(m => m.id !== item.id));
            this.saveInventoryToStorage();
            this.shared.showToast('success', 'Equipo dado de baja', `El equipo ${item.sku} fue removido del catálogo.`);
          },
          error: () => {
            this.shared.showToast('error', 'Error al eliminar equipo', `No se pudo eliminar ${item.sku} desde ms-smartrent-catalog.`);
          }
        });
      }
    );
  }

  public formatClp(val: number): string {
    return this.shared.formatClp(val);
  }

  public getCategoryLabel(cat: MachineCategory | string): string {
    return this.shared.getCategoryLabel(cat);
  }
}
