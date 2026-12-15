import { Component, ViewEncapsulation, computed, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { AuthService } from '../../core/services/auth/auth.service';
import { AdminTab } from './admin.models';
import { AdminSharedStateService } from './admin-shared-state.service';
import { AdminUsersTab } from './tabs/admin-users-tab/admin-users-tab';
import { AdminInventoryTab } from './tabs/admin-inventory-tab/admin-inventory-tab';
import { AdminValidationTab } from './tabs/admin-validation-tab/admin-validation-tab';
import { AdminKpisTab } from './tabs/admin-kpis-tab/admin-kpis-tab';
import { AdminRabbitmqTab } from './tabs/admin-rabbitmq-tab/admin-rabbitmq-tab';
import { AdminKafkaTab } from './tabs/admin-kafka-tab/admin-kafka-tab';

export * from './admin.models';

@Component({
  selector: 'app-admin-panel',
  standalone: true,
  imports: [
    CommonModule,
    AdminUsersTab,
    AdminInventoryTab,
    AdminValidationTab,
    AdminKpisTab,
    AdminRabbitmqTab,
    AdminKafkaTab
  ],
  providers: [AdminSharedStateService],
  templateUrl: './admin.html',
  styleUrl: './admin.css',
  encapsulation: ViewEncapsulation.None
})
export class AdminPanel {
  public readonly authService = inject(AuthService);
  public readonly shared = inject(AdminSharedStateService);

  public activeTab = signal<AdminTab>('users');

  public currentUserRoleDisplay = computed(() => {
    const role = this.authService.userRole();
    if (role === 'Administrador') return 'ADMIN';
    if (role === 'JefeBodega') return 'JEFE BODEGA';
    if (role === 'Arrendatario') return 'CLIENTE';
    if (role === 'Auditor') return 'AUDITOR';
    return 'ADMIN';
  });

  public setTab(tab: AdminTab): void {
    this.activeTab.set(tab);
  }
}
