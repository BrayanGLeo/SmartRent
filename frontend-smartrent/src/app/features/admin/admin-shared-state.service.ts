import { Injectable, signal } from '@angular/core';
import { MachineCategory, MachineItem, TenantInfo, ToastNotification } from './admin.models';

@Injectable()
export class AdminSharedStateService {
  public readonly tenants: TenantInfo[] = [
    {
      id: '753ae9df-d5ec-4c6b-8227-b334fc775087',
      name: 'SmartRent Red CIAM (pepito123.onmicrosoft.com)',
      rut: '76.842.100-K',
      headquarters: 'Directorio Cloud Native Azure CIAM (pepito123)',
      depotLocation: 'Patio Pudahuel Central / Red 20 Empresas',
      activeUsersCount: 5,
      contactEmail: 'admin@smartrent.cl',
      status: 'ACTIVO'
    },
    {
      id: 'TNT-PUDAHUEL-02',
      name: 'Maquinarias Pudahuel Sur SpA',
      rut: '77.201.340-8',
      headquarters: 'Parque Industrial Lo Boza, Pudahuel, RM',
      depotLocation: 'Patio Pudahuel Sur',
      activeUsersCount: 2,
      contactEmail: 'operaciones@pudahuel-rent.cl',
      status: 'ACTIVO'
    },
    {
      id: 'TNT-BESALCO-03',
      name: 'Constructora Besalco S.A.',
      rut: '96.550.210-4',
      headquarters: 'Av. Vitacura 2939, Las Condes, RM',
      depotLocation: 'Faena Lo Espejo / AVO II',
      activeUsersCount: 2,
      contactEmail: 'adquisiciones@besalco.cl',
      status: 'ACTIVO'
    },
    {
      id: 'TNT-ANTOF-04',
      name: 'Equipos Mineros Antofagasta Ltda',
      rut: '78.910.420-1',
      headquarters: 'Sector Industrial La Negra Módulo 14, Antofagasta',
      depotLocation: 'Patio La Negra Antofagasta',
      activeUsersCount: 2,
      contactEmail: 'patio@antofagasta-equipos.cl',
      status: 'ACTIVO'
    },
    {
      id: 'TNT-BIOBIO-05',
      name: 'Vial Rent Biobío SpA',
      rut: '79.430.880-3',
      headquarters: 'Ruta 160 Km 12, San Pedro de la Paz, Biobío',
      depotLocation: 'Patio San Pedro Biobío',
      activeUsersCount: 1,
      contactEmail: 'bodega@vial-biobio.cl',
      status: 'ACTIVO'
    },
    {
      id: 'TNT-KPMG-06',
      name: 'KPMG Auditores Consultores',
      rut: '81.320.100-2',
      headquarters: 'Av. Andrés Bello 2711, Providencia, RM',
      depotLocation: 'Oficina Central RM',
      activeUsersCount: 1,
      contactEmail: 'auditoria@kpmg-audit.cl',
      status: 'ACTIVO'
    },
    {
      id: 'TNT-ECHEVERRIA-07',
      name: 'Echeverría Izquierdo Ingeniería',
      rut: '96.720.500-9',
      headquarters: 'Av. El Valle 554, Huechuraba, RM',
      depotLocation: 'Faena Américo Vespucio Norte',
      activeUsersCount: 1,
      contactEmail: 'logistica@echeverria-izquierdo.cl',
      status: 'ACTIVO'
    }
  ];

  // Inventario compartido entre pestaña Inventario y pestaña Validación de Bodega
  public inventory = signal<MachineItem[]>([]);

  // Contadores para badges de la barra de pestañas
  public usersCount = signal<number>(0);
  public pendingValidationCount = signal<number>(0);
  public queuesCount = signal<number>(0);
  public kafkaTopicsCount = signal<number>(0);

  // Confirmación modal compartida
  public isConfirmModalOpen = signal<boolean>(false);
  public confirmActionData = signal<{ title: string; message: string; onConfirm: () => void } | null>(null);

  // Toasts globales del panel
  public toasts = signal<ToastNotification[]>([]);

  public openConfirmModal(title: string, message: string, onConfirm: () => void): void {
    this.confirmActionData.set({ title, message, onConfirm });
    this.isConfirmModalOpen.set(true);
  }

  public closeConfirmModal(): void {
    this.isConfirmModalOpen.set(false);
    this.confirmActionData.set(null);
  }

  public executeConfirmAction(): void {
    const data = this.confirmActionData();
    if (data) {
      data.onConfirm();
    }
    this.closeConfirmModal();
  }

  public showToast(type: 'success' | 'error' | 'warning' | 'info', title: string, message: string): void {
    const id = `toast-${Date.now()}-${Math.random()}`;
    const newToast: ToastNotification = { id, type, title, message };
    this.toasts.update(list => [...list, newToast]);

    setTimeout(() => {
      this.dismissToast(id);
    }, 4500);
  }

  public dismissToast(id: string): void {
    this.toasts.update(list => list.filter(t => t.id !== id));
  }

  public formatClp(val: number): string {
    return '$' + (val || 0).toLocaleString('es-CL');
  }

  public getCategoryLabel(cat: MachineCategory | string): string {
    const map: Record<string, string> = {
      MOVIMIENTO_TIERRA: 'Movimiento de Tierra',
      COMPACTACION: 'Compactación',
      GENERACION: 'Generación y Energía',
      ELEVACION: 'Equipos de Elevación',
      HERRAMIENTAS: 'Herramientas Eléctricas',
      ACCESORIOS: 'Accesorios y Acoples'
    };
    return map[cat] || cat;
  }

  public getRoleBadge(role: string): { label: string; badgeClass: string } {
    switch (role) {
      case 'ADMIN':
        return { label: 'Admin', badgeClass: 'role-admin' };
      case 'OPERADOR':
        return { label: 'Jefe de bodega (Operador)', badgeClass: 'role-operador' };
      case 'CLIENTE':
        return { label: 'Arrendatario (Cliente)', badgeClass: 'role-cliente' };
      case 'AUDITOR':
        return { label: 'Auditor', badgeClass: 'role-auditor' };
      default:
        return { label: role, badgeClass: 'role-default' };
    }
  }

  public getTenantName(tenantId: string): string {
    const found = this.tenants.find(t => t.id === tenantId);
    return found ? found.name : tenantId;
  }
}
