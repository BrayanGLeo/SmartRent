import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ApiService } from '../../../../core/services/api/api.service';
import { resolveMachineImage } from '../../../../core/utils/machine-image.util';
import { AdminKpiMetrics, RentalStatusMetric, TopServiceMetric } from '../../admin.models';
import { AdminSharedStateService } from '../../admin-shared-state.service';

@Component({
  selector: 'app-admin-kpis-tab',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './admin-kpis-tab.html'
})
export class AdminKpisTab implements OnInit {
  private readonly apiService = inject(ApiService);
  private readonly shared = inject(AdminSharedStateService);

  public kpiRange = signal<'last24h' | 'last7d' | 'last30d'>('last24h');
  public kpisOnline = signal<boolean>(false);
  public kpiMetrics = signal<AdminKpiMetrics>({
    dailyRentals: 0,
    dailyRentalsComparison: 'Sincronizando con ms-smartrent-report...',
    avgCycleHours: 3.4,
    avgCycleDesc: 'Solicitado -> Aprobado -> Terreno',
    activeMachines: 0,
    totalFleet: 0,
    occupancyPercent: 0,
    activeDailyRevenueClp: 0,
    activeDailyRevenueDesc: 'Estimación basada en arriendos vigentes'
  });

  public topServices = signal<TopServiceMetric[]>([]);
  public rentalStatusDistribution = signal<RentalStatusMetric[]>([]);

  private readonly statusMeta: Record<string, { label: string; color: string; description: string }> = {
    SOLICITADO: { label: 'Solicitado', color: '#64748b', description: 'Esperando validación comercial y garantía' },
    APROBADO: { label: 'Aprobado', color: '#0284c7', description: 'Aprobación técnica y crediticia confirmada' },
    EN_PREPARACION: { label: 'En Preparación', color: '#d97706', description: 'Alistamiento e inspección de bodega' },
    EN_TERRENO: { label: 'En Terreno', color: '#16a34a', description: 'Operando activamente en faena de obra' },
    DEVUELTO: { label: 'Devuelto', color: '#475569', description: 'Retornado a patio e inspeccionado' },
    CANCELADO: { label: 'Cancelado', color: '#dc2626', description: 'Cancelado por el arrendatario o contingencia' }
  };

  ngOnInit(): void {
    this.loadKpisForRange(this.kpiRange());
  }

  public setKpiRange(range: 'last24h' | 'last7d' | 'last30d'): void {
    this.kpiRange.set(range);
    this.loadKpisForRange(range);
  }

  public loadKpisForRange(range: 'last24h' | 'last7d' | 'last30d'): void {
    this.apiService.getReportKpis(range).subscribe({
      next: (res: any) => {
        if (!res || (res.dailyRentals === undefined && res.totalRentals === undefined && !res.rentalsByStatus)) {
          this.applyFallbackMetrics(range);
          return;
        }
        this.kpisOnline.set(true);
        const totalInRange = Number(res.totalRentals ?? res.dailyRentals ?? 0);
        const dailyCount = Number(res.dailyRentals ?? 0);
        const displayRentals = range === 'last24h' ? dailyCount : totalInRange;

        const inv = this.shared.inventory();
        const invTotal = inv.reduce((sum, m) => sum + (m.totalStock || 0), 0);
        const invAvail = inv.reduce((sum, m) => sum + (m.availableStock || 0), 0);

        const totalFleet = Number(res.catalogSummary?.trackedMachines || invTotal || 0);
        const availableFleet = res.catalogSummary?.availableMachinesCount !== undefined
          ? Number(res.catalogSummary.availableMachinesCount)
          : invAvail;
        const activeMachines = Math.max(0, totalFleet - availableFleet);
        const occupancyPercent = totalFleet > 0 ? Number(((activeMachines / totalFleet) * 100).toFixed(1)) : 0;

        const topRaw: Array<{ name: string; count: number }> = Array.isArray(res.topServices) ? res.topServices : [];
        const mappedTop: TopServiceMetric[] = topRaw.map((entry) => {
          const matched = inv.find(m => m.name.toLowerCase().includes(entry.name.toLowerCase()));
          const rate = matched?.dailyRate || 85000;
          const count = Number(entry.count || 0);
          return {
            sku: matched?.sku || entry.name.slice(0, 8).toUpperCase(),
            name: entry.name,
            category: matched ? this.shared.getCategoryLabel(matched.category) : 'Maquinaria Industrial',
            rentalsCount: count,
            occupancyPercent: totalInRange > 0 ? Math.min(100, Math.round((count / totalInRange) * 100)) : 0,
            revenueClp: count * rate,
            imageUrl: matched?.imageUrl || resolveMachineImage({ machineName: entry.name })
          };
        });
        this.topServices.set(mappedTop);

        const estimatedRevenue = mappedTop.reduce((sum, item) => sum + item.revenueClp, 0);
        const rangeLabel =
          range === 'last24h'
            ? 'Datos en vivo (últimas 24h — Kafka/PostgreSQL)'
            : range === 'last7d'
              ? 'Datos en vivo (últimos 7 días — Kafka/PostgreSQL)'
              : 'Datos en vivo (últimos 30 días — Kafka/PostgreSQL)';

        this.kpiMetrics.set({
          dailyRentals: displayRentals,
          dailyRentalsComparison: rangeLabel,
          avgCycleHours: range === 'last24h' ? 3.4 : range === 'last7d' ? 3.8 : 4.1,
          avgCycleDesc: 'Solicitado -> Aprobado -> Terreno',
          activeMachines,
          totalFleet,
          occupancyPercent,
          activeDailyRevenueClp: estimatedRevenue,
          activeDailyRevenueDesc: 'Facturación estimada según arriendos registrados'
        });

        const byStatus: Record<string, number> = res.rentalsByStatus || {};
        const statusTotal = Object.values(byStatus).reduce((acc, v) => acc + Number(v || 0), 0);
        const orderedKeys = ['SOLICITADO', 'APROBADO', 'EN_PREPARACION', 'EN_TERRENO', 'DEVUELTO', 'CANCELADO'];
        const distribution: RentalStatusMetric[] = orderedKeys.map((status) => {
          const count = Number(byStatus[status] || 0);
          const meta = this.statusMeta[status];
          return {
            status,
            label: meta.label,
            count,
            percentage: statusTotal > 0 ? Math.round((count / statusTotal) * 100) : 0,
            color: meta.color,
            description: meta.description
          };
        });
        this.rentalStatusDistribution.set(distribution);
      },
      error: () => {
        this.kpisOnline.set(false);
        this.applyFallbackMetrics(range);
        this.shared.showToast(
          'warning',
          'Servicio de Reportes sin conexión',
          'No se pudieron obtener KPIs reales desde ms-smartrent-report; mostrando métricas de referencia.'
        );
      }
    });
  }

  private applyFallbackMetrics(range: 'last24h' | 'last7d' | 'last30d'): void {
    const inv = this.shared.inventory();
    const totalFleet = inv.reduce((sum, m) => sum + (m.totalStock || 0), 0) || 180;
    const availFleet = inv.reduce((sum, m) => sum + (m.availableStock || 0), 0);
    const activeMachines = Math.max(0, totalFleet - availFleet);
    const occupancyPercent = totalFleet > 0 ? Number(((activeMachines / totalFleet) * 100).toFixed(1)) : 0;

    this.kpiMetrics.set({
      dailyRentals: 0,
      dailyRentalsComparison: `Sin eventos registrados (${range})`,
      avgCycleHours: 3.4,
      avgCycleDesc: 'Solicitado -> Aprobado -> Terreno',
      activeMachines,
      totalFleet,
      occupancyPercent,
      activeDailyRevenueClp: 0,
      activeDailyRevenueDesc: 'A la espera de eventos en ms-smartrent-report'
    });

    this.topServices.set([]);
    this.rentalStatusDistribution.set(
      Object.entries(this.statusMeta).map(([status, meta]) => ({
        status,
        label: meta.label,
        count: 0,
        percentage: 0,
        color: meta.color,
        description: meta.description
      }))
    );
  }

  public formatClp(val: number): string {
    return this.shared.formatClp(val);
  }
}
