import { Injectable, computed, signal, inject } from '@angular/core';
import { CartItem, CartSummary } from '../../models';
import { ApiService } from '../api/api.service';
import { AuthService } from '../auth/auth.service';

const CART_STORAGE_KEY = 'smartrent_cart';

@Injectable({
  providedIn: 'root'
})
export class CartService {
  private readonly apiService = inject(ApiService);
  private readonly authService = inject(AuthService, { optional: true });

  private readonly itemsSignal = signal<CartItem[]>(this.loadFromStorage());
  public readonly isSyncing = signal<boolean>(false);
  public readonly syncError = signal<string | null>(null);

  public items = computed(() => this.itemsSignal());
  public totalItemsCount = computed(() => this.itemsSignal().length);
  public expressItems = computed(() => this.itemsSignal().filter(i => i.type === 'express'));
  public quoteItems = computed(() => this.itemsSignal().filter(i => i.type === 'quote'));

  public summary = computed<CartSummary>(() => {
    const items = this.itemsSignal();
    const expressCount = items.filter(i => i.type === 'express').length;
    const quoteCount = items.filter(i => i.type === 'quote').length;

    let estimatedNet = 0;
    let totalDeposit = 0;

    for (const item of items) {
      const days = Math.max(1, item.days || 1);
      const price = item.dailyPrice || 0;
      estimatedNet += price * days;
      totalDeposit += item.warrantyDeposit || (price * 1.5);
    }

    const iva = Math.round(estimatedNet * 0.19);
    const total = estimatedNet + iva;

    return {
      expressCount,
      quoteCount,
      totalItems: items.length,
      estimatedNetClp: estimatedNet,
      totalDepositClp: Math.round(totalDeposit),
      estimatedIvaClp: iva,
      estimatedTotalClp: total
    };
  });

  private canSyncWithBackend(): boolean {
    if (!this.authService?.account?.()) {
      return false;
    }
    const role = this.authService.userRole?.();
    return role === 'Arrendatario' || role === 'Administrador';
  }

  private loadFromStorage(): CartItem[] {
    try {
      const data = localStorage.getItem(CART_STORAGE_KEY);
      if (!data) return [];
      const parsed = JSON.parse(data);
      if (!Array.isArray(parsed)) return [];

      return parsed.map((item: any) => {
        if (item.machine) {
          const m = item.machine;
          return {
            machineId: m.id,
            machineName: m.name,
            type: item.type || 'quote',
            dailyPrice: m.dailyPrice || m.pricePerDay || 0,
            days: item.days || 3,
            warrantyDeposit: m.warrantyDepositClp || ((m.dailyPrice || m.pricePerDay || 0) * 1.5),
            machine: m
          } as CartItem;
        }
        return item as CartItem;
      });
    } catch {
      return [];
    }
  }

  private persistLocal(items: CartItem[]): void {
    this.itemsSignal.set(items);
    try {
      localStorage.setItem(CART_STORAGE_KEY, JSON.stringify(items));
    } catch (e) {
      console.error('Error guardando carrito en storage', e);
    }
  }

  private persist(items: CartItem[]): void {
    this.persistLocal(items);
    this.syncToBackend(items);
  }

  public loadFromBackend(): void {
    if (!this.canSyncWithBackend()) {
      return;
    }
    this.isSyncing.set(true);
    this.syncError.set(null);

    this.apiService.getCart().subscribe({
      next: (cart) => {
        this.isSyncing.set(false);
        const backendItems = Array.isArray(cart?.items) ? cart.items : [];
        if (backendItems.length === 0) {
          // Si hay ítems locales pendientes (agregados antes del login), sincronizarlos hacia el backend
          const localItems = this.itemsSignal();
          if (localItems.length > 0) {
            this.syncToBackend(localItems);
          }
          return;
        }

        const localById = new Map(this.itemsSignal().map(i => [String(i.machineId), i]));
        const hydrated: CartItem[] = backendItems.map((bi: any) => {
          const local = localById.get(String(bi.machineId));
          const dailyPrice = Number(bi.dailyPrice ?? local?.dailyPrice ?? 0);
          return {
            id: bi.id,
            machineId: bi.machineId,
            machineName: bi.machineName || local?.machineName || `Equipo #${bi.machineId}`,
            type: bi.type === 'express' ? 'express' : 'quote',
            dailyPrice,
            days: local?.days || 3,
            startDate: local?.startDate,
            endDate: local?.endDate,
            warrantyDeposit: local?.warrantyDeposit || Math.round(dailyPrice * 1.5),
            machine: local?.machine
          };
        });
        this.persistLocal(hydrated);
      },
      error: () => {
        this.isSyncing.set(false);
        this.syncError.set('No se pudo cargar el carrito desde el servidor; se muestran los datos locales.');
      }
    });
  }

  public syncToBackend(items: CartItem[] = this.itemsSignal()): void {
    if (!this.canSyncWithBackend()) {
      return;
    }
    const payload = items.map(item => ({
      machineId: Number(item.machineId) || 1,
      machineName: item.machineName,
      type: item.type,
      dailyPrice: Math.round(Number(item.dailyPrice) || 0)
    }));

    this.isSyncing.set(true);
    this.syncError.set(null);

    this.apiService.syncCart(payload).subscribe({
      next: () => {
        this.isSyncing.set(false);
      },
      error: () => {
        this.isSyncing.set(false);
        this.syncError.set('No se pudo sincronizar el carrito con el servidor.');
      }
    });
  }

  public addItem(item: CartItem): void {
    const current = [...this.itemsSignal()];
    const existingIndex = current.findIndex(c => String(c.machineId) === String(item.machineId));
    if (existingIndex >= 0) {
      current[existingIndex] = { ...current[existingIndex], ...item };
    } else {
      current.push(item);
    }
    this.persist(current);
  }

  public removeItem(machineId: number | string): void {
    const current = this.itemsSignal().filter(c => String(c.machineId) !== String(machineId));
    this.persist(current);
  }

  public updateRentalDays(machineId: number | string, days: number, startDate?: string, endDate?: string): void {
    const current = this.itemsSignal().map(item => {
      if (String(item.machineId) === String(machineId)) {
        return {
          ...item,
          days: Math.max(1, days),
          startDate: startDate || item.startDate,
          endDate: endDate || item.endDate
        };
      }
      return item;
    });
    this.persist(current);
  }

  public clear(): void {
    this.persist([]);
  }
}
