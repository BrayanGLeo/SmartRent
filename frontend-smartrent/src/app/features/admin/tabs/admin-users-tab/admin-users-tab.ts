import { Component, OnInit, computed, effect, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormBuilder, FormGroup, FormsModule, ReactiveFormsModule, Validators } from '@angular/forms';
import { ApiService } from '../../../../core/services/api/api.service';
import { AuthService } from '../../../../core/services/auth/auth.service';
import { AdminUser, TenantInfo } from '../../admin.models';
import { AdminSharedStateService } from '../../admin-shared-state.service';

@Component({
  selector: 'app-admin-users-tab',
  standalone: true,
  imports: [CommonModule, FormsModule, ReactiveFormsModule],
  templateUrl: './admin-users-tab.html'
})
export class AdminUsersTab implements OnInit {
  private readonly apiService = inject(ApiService);
  private readonly authService = inject(AuthService);
  private readonly fb = inject(FormBuilder);
  private readonly shared = inject(AdminSharedStateService);

  public readonly tenants: TenantInfo[] = this.shared.tenants;
  public isSyncing = signal<boolean>(false);
  public selectedTenantId = signal<string>('753ae9df-d5ec-4c6b-8227-b334fc775087');
  public users = signal<AdminUser[]>([]);
  public userSearchQuery = signal<string>('');
  public userRoleFilter = signal<string>('ALL');
  public isUserModalOpen = signal<boolean>(false);
  public editingUser = signal<AdminUser | null>(null);

  public userForm: FormGroup = this.fb.group({
    fullName: ['', [Validators.required, Validators.minLength(3)]],
    email: ['', [Validators.required, Validators.email]],
    tenantId: ['753ae9df-d5ec-4c6b-8227-b334fc775087', [Validators.required]],
    company: ['', [Validators.required, Validators.minLength(2)]],
    role: ['CLIENTE', [Validators.required]],
    status: ['ACTIVO', [Validators.required]]
  });

  public selectedTenantInfo = computed<TenantInfo | null>(() => {
    const tid = this.selectedTenantId();
    if (tid === 'ALL') return null;
    return this.tenants.find(t => t.id === tid) || null;
  });

  public filteredUsers = computed(() => {
    const query = this.userSearchQuery().toLowerCase().trim();
    const role = this.userRoleFilter();
    const tid = this.selectedTenantId();

    return this.users().filter(u => {
      const matchesTenant = tid === 'ALL' || u.tenantId === tid;
      const matchesSearch =
        !query ||
        u.fullName.toLowerCase().includes(query) ||
        u.email.toLowerCase().includes(query) ||
        u.company.toLowerCase().includes(query) ||
        u.tenantId.toLowerCase().includes(query);
      const matchesRole = role === 'ALL' || u.role === role;
      return matchesTenant && matchesSearch && matchesRole;
    });
  });

  constructor() {
    effect(() => {
      this.shared.usersCount.set(this.filteredUsers().length);
    });
  }

  ngOnInit(): void {
    this.initializeUsers();
  }

  public initializeUsers(): void {
    const cached = localStorage.getItem('smartrent_admin_users');
    if (cached) {
      try {
        const parsed = JSON.parse(cached);
        if (Array.isArray(parsed) && parsed.length > 0) {
          this.users.set(parsed);
          this.refreshActiveUserFromMsal();
          return;
        }
      } catch {
        console.warn('Error reading cached users');
      }
    }

    const initialUsers: AdminUser[] = [
      {
        id: '42392204-fa6d-42ec-8118-542a929e9f82',
        fullName: 'Brayan',
        email: 'Brayan@pepito123.onmicrosoft.com',
        company: 'SmartRent Red CIAM (pepito123.onmicrosoft.com)',
        tenantId: '753ae9df-d5ec-4c6b-8227-b334fc775087',
        role: 'ADMIN',
        status: 'ACTIVO',
        createdAt: '2024-01-15'
      },
      {
        id: '6f3d972f-78d8-40a5-a916-023271ed94cf',
        fullName: 'Juan Administrador',
        email: 'Juan@pepito123.onmicrosoft.com',
        company: 'SmartRent Red CIAM (pepito123.onmicrosoft.com)',
        tenantId: '753ae9df-d5ec-4c6b-8227-b334fc775087',
        role: 'ADMIN',
        status: 'ACTIVO',
        createdAt: '2024-01-15'
      },
      {
        id: '79c25ca9-bc8e-4709-b345-6b19b5ae6e1f',
        fullName: 'Lucas Jefe de Bodega',
        email: 'Lucas@pepito123.onmicrosoft.com',
        company: 'SmartRent Red CIAM (pepito123.onmicrosoft.com)',
        tenantId: '753ae9df-d5ec-4c6b-8227-b334fc775087',
        role: 'OPERADOR',
        status: 'ACTIVO',
        createdAt: '2024-02-01'
      },
      {
        id: 'b4fc592c-d2d9-4aab-aead-565a4df1afc3',
        fullName: 'Diego Auditor',
        email: 'Diego@pepito123.onmicrosoft.com',
        company: 'SmartRent Red CIAM (pepito123.onmicrosoft.com)',
        tenantId: '753ae9df-d5ec-4c6b-8227-b334fc775087',
        role: 'AUDITOR',
        status: 'ACTIVO',
        createdAt: '2024-01-20'
      },
      {
        id: 'b89795b0-c4c2-4b55-b525-e80607ea1edb',
        fullName: 'DANIEL GODOY SEPULVEDA',
        email: 'dan.godoys_duocuc.cl#EXT#@pepito123.onmicrosoft.com',
        company: 'SmartRent Red CIAM (pepito123.onmicrosoft.com)',
        tenantId: '753ae9df-d5ec-4c6b-8227-b334fc775087',
        role: 'CLIENTE',
        status: 'ACTIVO',
        createdAt: '2024-02-18'
      }
    ];

    this.users.set(initialUsers);
    this.refreshActiveUserFromMsal();
    this.saveUsersToStorage();

    this.apiService.getAdminUsers().subscribe({
      next: (remoteUsers: any[]) => {
        if (Array.isArray(remoteUsers) && remoteUsers.length > 0) {
          this.users.set(remoteUsers);
          this.refreshActiveUserFromMsal();
          this.saveUsersToStorage();
        }
      },
      error: () => {
        this.shared.showToast(
          'warning',
          'Directorio Graph no disponible',
          'Se muestran los usuarios federados en caché local mientras se restablece Microsoft Graph.'
        );
      }
    });
  }

  public syncTenantUsers(): void {
    this.isSyncing.set(true);
    this.apiService.getAdminUsers().subscribe({
      next: (remoteUsers: any[]) => {
        this.isSyncing.set(false);
        if (Array.isArray(remoteUsers) && remoteUsers.length > 0) {
          this.users.set(remoteUsers);
          this.refreshActiveUserFromMsal();
          this.saveUsersToStorage();
          this.shared.showToast(
            'success',
            'Directorio Sincronizado',
            `Se obtuvieron ${remoteUsers.length} usuarios desde el Tenant de Microsoft Entra ID.`
          );
        } else {
          this.refreshActiveUserFromMsal();
          this.shared.showToast(
            'info',
            'Directorio Actualizado',
            'Sincronizado con la sesión activa autenticada en Microsoft Entra ID.'
          );
        }
      },
      error: () => {
        this.isSyncing.set(false);
        this.refreshActiveUserFromMsal();
        this.shared.showToast(
          'warning',
          'Error al consultar Microsoft Graph',
          'Mostrando usuarios federados locales de la sesión activa.'
        );
      }
    });
  }

  public refreshActiveUserFromMsal(): void {
    const currentAcc = this.authService.account();
    if (!currentAcc) return;

    const claims = (currentAcc.idTokenClaims || {}) as any;
    const roles: string[] = claims.roles || [];
    let mappedRole: 'ADMIN' | 'OPERADOR' | 'CLIENTE' | 'AUDITOR' = 'ADMIN';
    if (roles.includes('ROLE_ADMIN')) mappedRole = 'ADMIN';
    else if (roles.includes('ROLE_JEFEBODEGA')) mappedRole = 'OPERADOR';
    else if (roles.includes('ROLE_AUDITOR')) mappedRole = 'AUDITOR';
    else if (roles.includes('ROLE_ARRENDATARIO')) mappedRole = 'CLIENTE';

    const activeUser: AdminUser = {
      id: claims.oid ? `AZ-${claims.oid.substring(0, 8)}` : 'AZ-ACTIVO',
      fullName: currentAcc.name || currentAcc.username,
      email: currentAcc.username,
      company: 'SmartRent Red CIAM (Microsoft Entra ID)',
      tenantId: claims.tid || '753ae9df-d5ec-4c6b-8227-b334fc775087',
      role: mappedRole,
      status: 'ACTIVO',
      createdAt: new Date().toISOString().split('T')[0]
    };

    this.users.update(list => {
      const filtered = list.filter(u => u.email.toLowerCase() !== activeUser.email.toLowerCase());
      return [activeUser, ...filtered];
    });
    this.saveUsersToStorage();
  }

  private saveUsersToStorage(): void {
    localStorage.setItem('smartrent_admin_users', JSON.stringify(this.users()));
  }

  public onTenantSelectChange(tenantId: string): void {
    this.selectedTenantId.set(tenantId);
    const tenant = this.tenants.find(t => t.id === tenantId);
    if (tenant) {
      this.shared.showToast('info', 'Filtro Tenant Aplicado', `Visualizando usuarios del tenant: ${tenant.name}`);
    }
  }

  public viewUserIdentityCard(user: AdminUser): void {
    this.editingUser.set(user);
    this.userForm.patchValue({
      fullName: user.fullName,
      email: user.email,
      tenantId: user.tenantId,
      company: user.company,
      role: user.role,
      status: user.status
    });
    this.isUserModalOpen.set(true);
  }

  public closeUserModal(): void {
    this.isUserModalOpen.set(false);
    this.editingUser.set(null);
  }

  public getRoleBadge(role: string) {
    return this.shared.getRoleBadge(role);
  }

  public getTenantName(tenantId: string): string {
    return this.shared.getTenantName(tenantId);
  }
}
