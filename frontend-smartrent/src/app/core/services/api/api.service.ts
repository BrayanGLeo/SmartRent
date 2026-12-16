import { Injectable, inject } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable, of } from 'rxjs';
import { catchError, delay, map } from 'rxjs/operators';
import { environment } from '../../../../environments/environment';
import {
  Machine,
  Category,
  Rental,
  RentalStatus,
  KpiData,
  AuditEvent,
  AuditTimeline,
  CartItem,
  CheckoutEvent,
  CheckoutRequest,
  Order,
  OrderCreatedEvent
} from '../../models';

export type {
  Machine,
  Category,
  Rental,
  RentalStatus,
  KpiData,
  AuditEvent,
  AuditTimeline,
  CartItem,
  CheckoutEvent,
  CheckoutRequest,
  Order,
  OrderCreatedEvent
};

@Injectable({
  providedIn: 'root'
})
export class ApiService {
  public readonly http = inject(HttpClient);
  public readonly baseUrl = environment.apiBaseUrl;

  private readonly mockCatalog: Machine[] = [
    {
      id: 1,
      name: 'Excavadora Oruga Cat 320',
      serialNumber: 'CAT-320-001',
      category: 'Maquinaria Pesada',
      dailyPrice: 150000,
      isAvailable: true,
      status: 'DISPONIBLE',
      pricePerDay: 150000,
      brand: 'Caterpillar',
      modelYear: 2023,
      warrantyDepositClp: 1500000,
      locationDepot: 'Patio Pudahuel (Santiago)',
      sku: 'EQ-CAT-320',
      imageUrl: '/images/cat-320.jpg',
      description: 'Excavadora hidráulica sobre orugas de 22.5 toneladas métricas. Motor Cat C4.4 de 122 kW (164 hp). Profundidad máxima de excavación 6.72 m y balde de 1.19 m³.',
      specs: {
        operatingWeightKg: 22500,
        powerHp: 164,
        maxReachMeters: 9.86,
        fuelType: 'DIESEL',
        bucketCapacityM3: 1.19,
        brand: 'Caterpillar',
        year: 2023
      }
    },
    {
      id: 2,
      name: 'Retroexcavadora John Deere 310L',
      serialNumber: 'JD-310L-042',
      category: 'Maquinaria Pesada',
      dailyPrice: 120000,
      isAvailable: true,
      status: 'DISPONIBLE',
      pricePerDay: 120000,
      brand: 'John Deere',
      modelYear: 2022,
      warrantyDepositClp: 1200000,
      locationDepot: 'Patio Pudahuel (Santiago)',
      sku: 'EQ-JD-310L',
      imageUrl: '/images/jd-310l.jpg',
      description: 'Retroexcavadora 4x4 versátil de 7.5 toneladas. Motor diésel John Deere PowerTech 4.5L de 86 hp. Balde frontal de 0.96 m³ y brazo extensible a 4.3 m.',
      specs: {
        operatingWeightKg: 7490,
        powerHp: 86,
        maxReachMeters: 4.3,
        fuelType: 'DIESEL',
        bucketCapacityM3: 0.96,
        brand: 'John Deere',
        year: 2022
      }
    },
    {
      id: 3,
      name: 'Rodillo Compactador Bomag BW 211',
      serialNumber: 'BMG-RC-909',
      category: 'Maquinaria Pesada',
      dailyPrice: 85000,
      isAvailable: true,
      status: 'DISPONIBLE',
      pricePerDay: 85000,
      brand: 'Bomag',
      modelYear: 2022,
      warrantyDepositClp: 900000,
      locationDepot: 'Patio La Negra (Antofagasta)',
      sku: 'EQ-BMG-211',
      imageUrl: '/images/bomag-bw211.jpg',
      description: 'Rodillo vibratorio monocilíndrico de 11.2 toneladas para compactación de suelos y bases granulares. Ancho de rodillo 2.13 m con sistema Terrameter.',
      specs: {
        operatingWeightKg: 11200,
        powerHp: 130,
        fuelType: 'DIESEL',
        brand: 'Bomag',
        year: 2022
      }
    },
    {
      id: 4,
      name: 'Taladro Percutor Makita 18V LXT',
      serialNumber: 'MAK-TP-01',
      category: 'Herramientas Eléctricas',
      dailyPrice: 15000,
      isAvailable: true,
      status: 'DISPONIBLE',
      pricePerDay: 15000,
      brand: 'Makita',
      modelYear: 2024,
      warrantyDepositClp: 150000,
      locationDepot: 'Patio Pudahuel (Santiago)',
      sku: 'HER-MAK-18V',
      imageUrl: '/images/makita-18v.jpg',
      description: 'Taladro percutor inalámbrico Brushless con 2 baterías de 5.0Ah y cargador rápido. Torque máximo 115 Nm, 2 velocidades y mandril metálico de 13 mm.',
      specs: {
        operatingWeightKg: 2.7,
        powerHp: 2,
        fuelType: 'BATERIA_ION_LITIO',
        brand: 'Makita',
        year: 2024
      }
    },
    {
      id: 5,
      name: 'Demoledor Bosch GSH 11 E Professional',
      serialNumber: 'BOS-GSH-11E',
      category: 'Herramientas Eléctricas',
      dailyPrice: 25000,
      isAvailable: true,
      status: 'DISPONIBLE',
      pricePerDay: 25000,
      brand: 'Bosch',
      modelYear: 2023,
      warrantyDepositClp: 300000,
      locationDepot: 'Patio San Pedro (Concepción)',
      sku: 'HER-BOS-11E',
      imageUrl: '/images/bosch-gsh11e.jpg',
      description: 'Martillo demoledor de 11 kg encastre SDS-Max. Potencia 1.500 W con energía de impacto de 16.8 Joules. Sistema Vario-Lock de 12 posiciones de cincel.',
      specs: {
        operatingWeightKg: 11.0,
        powerHp: 2,
        fuelType: 'ELECTRICO_TRIFASICO',
        brand: 'Bosch',
        year: 2023
      }
    },
    {
      id: 6,
      name: 'Sierra Circular DeWalt DWE575',
      serialNumber: 'DW-SC-700',
      category: 'Herramientas Eléctricas',
      dailyPrice: 12000,
      isAvailable: false,
      status: 'ARRENDADO',
      pricePerDay: 12000,
      brand: 'DeWalt',
      modelYear: 2023,
      warrantyDepositClp: 120000,
      locationDepot: 'Patio Pudahuel (Santiago)',
      sku: 'HER-DW-700',
      imageUrl: '/images/dewalt-dwe575.jpg',
      description: 'Sierra circular ligera de 7-1/4" (184 mm). Potencia motor 1.600W a 5.200 RPM con base de aluminio resistente a impactos.',
      specs: {
        operatingWeightKg: 4.0,
        powerHp: 2.1,
        brand: 'DeWalt',
        year: 2023
      }
    },
    {
      id: 7,
      name: 'Plataforma Articulada JLG 450AJ',
      serialNumber: 'JLG-450-X',
      category: 'Equipos de Elevación',
      dailyPrice: 95000,
      isAvailable: true,
      status: 'DISPONIBLE',
      pricePerDay: 95000,
      brand: 'JLG',
      modelYear: 2022,
      warrantyDepositClp: 1000000,
      locationDepot: 'Patio Pudahuel (Santiago)',
      sku: 'EQ-JLG-450',
      imageUrl: '/images/jlg-450aj.jpg',
      description: 'Brazo articulado diésel 4x4 con altura de trabajo de 15.77 m y alcance horizontal de 7.62 m. Capacidad de plataforma 250 kg para 2 operarios.',
      specs: {
        operatingWeightKg: 6490,
        loadCapacityKg: 250,
        maxReachMeters: 15.77,
        powerHp: 49,
        fuelType: 'DIESEL',
        brand: 'JLG',
        year: 2022
      }
    },
    {
      id: 8,
      name: 'Montacargas Yale 3 Toneladas Diésel',
      serialNumber: 'YAL-MC-03',
      category: 'Equipos de Elevación',
      dailyPrice: 75000,
      isAvailable: true,
      status: 'DISPONIBLE',
      pricePerDay: 75000,
      brand: 'Yale',
      modelYear: 2023,
      warrantyDepositClp: 800000,
      locationDepot: 'Patio Pudahuel (Santiago)',
      sku: 'EQ-YAL-3T',
      imageUrl: '/images/yale-3t.jpg',
      description: 'Grúa horquilla diésel de 3.000 kg de capacidad con mástil triple triplex de 4.8 m de elevación, desplazador lateral y neumáticos todo terreno.',
      specs: {
        operatingWeightKg: 4650,
        loadCapacityKg: 3000,
        maxReachMeters: 4.8,
        powerHp: 58,
        fuelType: 'DIESEL',
        brand: 'Yale',
        year: 2023
      }
    },
    {
      id: 9,
      name: 'Generador Diésel Cummins 50kVA Insonorizado',
      serialNumber: 'CUM-50-GEN',
      category: 'Generadores y Energía',
      dailyPrice: 60000,
      isAvailable: true,
      status: 'DISPONIBLE',
      pricePerDay: 60000,
      brand: 'Cummins',
      modelYear: 2023,
      warrantyDepositClp: 700000,
      locationDepot: 'Patio Pudahuel (Santiago)',
      sku: 'EQ-CUM-50K',
      imageUrl: '/images/cummins-50kva.jpg',
      description: 'Grupo electrógeno trifásico 380V/220V insonorizado (68 dBA a 7m). Motor Cummins 4BTA3.9 con estanque de combustible de 150L y autonomía de 16h continuas.',
      specs: {
        operatingWeightKg: 1350,
        powerHp: 67,
        noiseLevelDb: 68,
        fuelType: 'DIESEL',
        brand: 'Cummins',
        year: 2023
      }
    },
    {
      id: 10,
      name: 'Generador Portátil Honda EU2200i Inverter',
      serialNumber: 'HON-EU-22',
      category: 'Generadores y Energía',
      dailyPrice: 20000,
      isAvailable: true,
      status: 'DISPONIBLE',
      pricePerDay: 20000,
      brand: 'Honda',
      modelYear: 2024,
      warrantyDepositClp: 200000,
      locationDepot: 'Patio San Pedro (Concepción)',
      sku: 'EQ-HON-2200',
      imageUrl: '/images/honda-eu2200i.jpg',
      description: 'Generador inverter ultrasilencioso (48-57 dBA) de 2.200W pico. Ideal para equipos electrónicos de precisión, estaciones topográficas y oficinas de faena.',
      specs: {
        operatingWeightKg: 21.1,
        powerHp: 3.6,
        noiseLevelDb: 53,
        fuelType: 'BENCINA',
        brand: 'Honda',
        year: 2024
      }
    },
    {
      id: 11,
      name: 'Compresor de Aire Sullair 185 CFM',
      serialNumber: 'SUL-185-AIR',
      category: 'Generadores y Energía',
      dailyPrice: 45000,
      isAvailable: true,
      status: 'DISPONIBLE',
      pricePerDay: 45000,
      brand: 'Sullair',
      modelYear: 2022,
      warrantyDepositClp: 500000,
      locationDepot: 'Patio La Negra (Antofagasta)',
      sku: 'EQ-SUL-185',
      imageUrl: '/images/sullair-185.jpg',
      description: 'Compresor de tornillo portátil de 185 CFM a 100 PSI montado sobre tráiler de remolque. Motor diésel Caterpillar C2.2 para martillos neumáticos y arenado.',
      specs: {
        operatingWeightKg: 1020,
        powerHp: 49,
        fuelType: 'DIESEL',
        brand: 'Sullair',
        year: 2022
      }
    },
    {
      id: 12,
      name: 'Motosierra Profesional Husqvarna 450 Rancher',
      serialNumber: 'HUS-450-MS',
      category: 'Jardinería y Paisajismo',
      dailyPrice: 18000,
      isAvailable: true,
      status: 'DISPONIBLE',
      pricePerDay: 18000,
      brand: 'Husqvarna',
      modelYear: 2023,
      warrantyDepositClp: 180000,
      locationDepot: 'Patio Pudahuel (Santiago)',
      sku: 'HER-HUS-450',
      imageUrl: '/images/husqvarna-450.jpg',
      description: 'Motosierra con motor X-Torq de 50.2 cc y espada de 18 pulgadas (45 cm). Sistema LowVib de amortiguación para corte de tala y despeje de predios.',
      specs: {
        operatingWeightKg: 5.1,
        powerHp: 3.2,
        fuelType: 'BENCINA',
        brand: 'Husqvarna',
        year: 2023
      }
    },
    {
      id: 13,
      name: 'Cortadora de Césped Industrial Honda HRN216',
      serialNumber: 'HON-CP-11',
      category: 'Jardinería y Paisajismo',
      dailyPrice: 15000,
      isAvailable: true,
      status: 'DISPONIBLE',
      pricePerDay: 15000,
      brand: 'Honda',
      modelYear: 2024,
      warrantyDepositClp: 150000,
      locationDepot: 'Patio Pudahuel (Santiago)',
      sku: 'HER-HON-CP11',
      imageUrl: '/images/honda-hrn216.jpg',
      description: 'Cortacésped autopropulsado con motor GCV170 de 166 cc. Chasis de acero de 21" con doble cuchilla MicroCut Twin Blades y bolsa colectora de 66L.',
      specs: {
        operatingWeightKg: 36.0,
        powerHp: 4.8,
        fuelType: 'BENCINA',
        brand: 'Honda',
        year: 2024
      }
    }
  ];

  private getLocalInventoryMap(): Record<string, any> {
    const map: Record<string, any> = {};
    try {
      if (typeof localStorage !== 'undefined') {
        const cached = localStorage.getItem('smartrent_catalog_inventory');
        if (cached) {
          const list = JSON.parse(cached);
          if (Array.isArray(list)) {
            list.forEach((item: any) => {
              if (item.sku) map[item.sku] = item;
              if (item.name) map[item.name.toLowerCase()] = item;
              if (item.id) map[item.id.toString()] = item;
            });
          }
        }
      }
    } catch (e) { }
    return map;
  }

  getMockCatalog(): Machine[] {
    const invMap = this.getLocalInventoryMap();
    return this.mockCatalog.map(m => {
      const inv = invMap[m.sku || ''] || invMap[m.name.toLowerCase()] || invMap[m.id.toString()];
      if (inv) {
        const availableStock = inv.availableStock !== undefined ? inv.availableStock : (m.availableStock ?? (m.isAvailable ? 2 : 0));
        const totalStock = inv.totalStock !== undefined ? inv.totalStock : (m.totalStock ?? 5);
        const isAvail = availableStock > 0 && inv.status !== 'EN_MANTENCION';
        return {
          ...m,
          dailyPrice: inv.dailyRate || m.dailyPrice,
          pricePerDay: inv.dailyRate || m.pricePerDay,
          availableStock,
          totalStock,
          isAvailable: isAvail,
          status: isAvail ? 'DISPONIBLE' : (inv.status === 'EN_MANTENCION' ? 'EN_MANTENCION' : 'SIN_STOCK')
        };
      }
      return {
        ...m,
        availableStock: m.availableStock ?? (m.isAvailable ? 2 : 0),
        totalStock: m.totalStock ?? 5
      };
    });
  }

  getCatalog(): Observable<Machine[]> {
    return this.fetchCatalogFromEndpoint(`${this.baseUrl}/catalog/services`);
  }

  getAllCatalog(): Observable<Machine[]> {
    return this.fetchCatalogFromEndpoint(`${this.baseUrl}/catalog/services/all`);
  }

  private fetchCatalogFromEndpoint(url: string): Observable<Machine[]> {
    return this.http.get<any[]>(url).pipe(
      map((data: any[]) => {
        return data.map(m => {
          const matchedMock = this.mockCatalog.find(mock =>
            (m.serialNumber && mock.serialNumber === m.serialNumber) ||
            (m.name && mock.name.toLowerCase() === m.name.toLowerCase()) ||
            (m.id && mock.id.toString() === m.id.toString())
          );
          const sku = m.serialNumber || matchedMock?.sku || (m.name ? m.name.toUpperCase().slice(0, 7) : 'SKU-GEN');
          const backendAvailable = m.isAvailable !== undefined ? Boolean(m.isAvailable) : true;
          const totalStock = m.totalStock !== undefined && m.totalStock !== null ? Number(m.totalStock) : 5;
          const availableStock = m.availableStock !== undefined && m.availableStock !== null
            ? Number(m.availableStock)
            : (backendAvailable ? totalStock : 0);
          const isAvail = backendAvailable && availableStock > 0;
          const dailyPrice = m.dailyPrice !== undefined && m.dailyPrice !== null
            ? Number(m.dailyPrice)
            : (matchedMock?.dailyPrice || 0);

          return {
            id: m.id ? m.id.toString() : crypto.randomUUID(),
            name: m.name,
            serialNumber: m.serialNumber,
            description: m.description || matchedMock?.description || 'Sin descripción',
            category: m.category?.name || (typeof m.category === 'string' ? m.category : undefined) || matchedMock?.category || 'General',
            status: isAvail ? 'DISPONIBLE' : 'SIN_STOCK',
            isAvailable: isAvail,
            availableStock,
            totalStock,
            dailyPrice,
            pricePerDay: dailyPrice,
            brand: matchedMock?.brand,
            sku,
            specs: matchedMock?.specs,
            imageUrl: matchedMock?.imageUrl,
            locationDepot: matchedMock?.locationDepot,
            warrantyDepositClp: matchedMock?.warrantyDepositClp
          };
        });
      }),
      catchError(() => of(this.getMockCatalog()))
    );
  }

  addMachine(machine: Partial<Machine>): Observable<Machine> {
    const newMachine = { ...machine, id: crypto.randomUUID() } as Machine;
    this.mockCatalog.push(newMachine);
    return of(newMachine).pipe(delay(800));
  }

  // Rentals
  getRentals(): Observable<Rental[]> {
    return this.http.get<Rental[]>(`${this.baseUrl}/rentals`);
  }

  requestRental(rental: Partial<Rental>): Observable<Rental> {
    return this.http.post<Rental>(`${this.baseUrl}/rentals`, rental);
  }

  updateRentalStatus(id: string | number, status: string): Observable<Rental> {
    return this.http.put<Rental>(`${this.baseUrl}/rentals/${id}/status`, { status });
  }

  // Catalog Management (Admin)
  updateCatalogService(id: string | number, data: Partial<any>): Observable<any> {
    return this.http.put(`${this.baseUrl}/catalog/services/${id}`, data);
  }

  createCatalogService(data: any): Observable<any> {
    return this.http.post(`${this.baseUrl}/catalog/services`, data);
  }

  deleteCatalogService(id: string | number): Observable<any> {
    return this.http.delete(`${this.baseUrl}/catalog/services/${id}`);
  }

  // Users (Admin)
  getAdminUsers(): Observable<any[]> {
    return this.http.get<any[]>(`${this.baseUrl}/users`);
  }

  createAdminUser(user: any): Observable<any> {
    return this.http.post<any>(`${this.baseUrl}/users`, user);
  }

  updateAdminUser(id: string | number, user: any): Observable<any> {
    return this.http.put<any>(`${this.baseUrl}/users/${id}`, user);
  }

  deleteAdminUser(id: string | number): Observable<any> {
    return this.http.delete<any>(`${this.baseUrl}/users/${id}`);
  }

  // Reports
  getKpis(): Observable<KpiData> {
    return this.http.get<any>(`${this.baseUrl}/reports/kpis`).pipe(
      map((data: any) => ({
        rentalsPerDay: Array.isArray(data?.rentalsPerDay)
          ? data.rentalsPerDay
          : (data?.dailyRentals !== undefined ? [0, 0, 0, 0, 0, 0, data.dailyRentals] : [0, 0, 0, 0, 0, 0, 0]),
        labels: Array.isArray(data?.labels) && data.labels.length > 0
          ? data.labels
          : ['Lun', 'Mar', 'Mié', 'Jue', 'Vie', 'Sáb', 'Dom'],
        dailyRentals: data?.dailyRentals,
        totalRentals: data?.totalRentals,
        rentalsByStatus: data?.rentalsByStatus,
        topServices: data?.topServices,
        catalogSummary: data?.catalogSummary
      }))
    );
  }

  getReportKpis(range: string = 'last24h'): Observable<any> {
    return this.http.get<any>(`${this.baseUrl}/reports/kpis`, { params: { range } });
  }

  getTopServices(range: string = 'last7d'): Observable<any> {
    return this.http.get<any>(`${this.baseUrl}/reports/top-services`, { params: { range } });
  }

  // RabbitMQ Topology Administration
  getRabbitQueues(): Observable<any[]> {
    return this.http.get<any[]>(`${this.baseUrl}/queues`);
  }

  createRabbitQueue(queue: any): Observable<any> {
    return this.http.post<any>(`${this.baseUrl}/queues`, queue);
  }

  deleteRabbitQueue(name: string): Observable<any> {
    return this.http.delete<any>(`${this.baseUrl}/queues/${encodeURIComponent(name)}`);
  }

  getRabbitExchanges(): Observable<any[]> {
    return this.http.get<any[]>(`${this.baseUrl}/exchanges`);
  }

  createRabbitExchange(exchange: any): Observable<any> {
    return this.http.post<any>(`${this.baseUrl}/exchanges`, exchange);
  }

  deleteRabbitExchange(name: string): Observable<any> {
    return this.http.delete<any>(`${this.baseUrl}/exchanges/${encodeURIComponent(name)}`);
  }

  getRabbitBindings(): Observable<any[]> {
    return this.http.get<any[]>(`${this.baseUrl}/bindings`);
  }

  createRabbitBinding(binding: any): Observable<any> {
    return this.http.post<any>(`${this.baseUrl}/bindings`, binding);
  }

  deleteRabbitBinding(binding: any): Observable<any> {
    return this.http.request<any>('delete', `${this.baseUrl}/bindings`, { body: binding });
  }

  // Kafka Cluster, Topics & Consumer Groups Administration
  getKafkaCluster(): Observable<any> {
    return this.http.get<any>(`${this.baseUrl}/kafka/cluster`);
  }

  getKafkaTopics(includeInternal: boolean = false): Observable<any[]> {
    return this.http.get<any[]>(`${this.baseUrl}/kafka/topics`, { params: { includeInternal } });
  }

  getKafkaTopicDetail(name: string): Observable<any> {
    return this.http.get<any>(`${this.baseUrl}/kafka/topics/${encodeURIComponent(name)}`);
  }

  createKafkaTopic(topic: any): Observable<any> {
    return this.http.post<any>(`${this.baseUrl}/kafka/topics`, topic);
  }

  updateKafkaTopicConfig(name: string, update: any): Observable<any> {
    return this.http.put<any>(`${this.baseUrl}/kafka/topics/${encodeURIComponent(name)}/config`, update);
  }

  deleteKafkaTopic(name: string): Observable<any> {
    return this.http.delete<any>(`${this.baseUrl}/kafka/topics/${encodeURIComponent(name)}`);
  }

  getKafkaConsumerGroups(): Observable<any[]> {
    return this.http.get<any[]>(`${this.baseUrl}/kafka/consumer-groups`);
  }

  getKafkaConsumerGroupDetail(groupId: string): Observable<any> {
    return this.http.get<any>(`${this.baseUrl}/kafka/consumer-groups/${encodeURIComponent(groupId)}`);
  }

  deleteKafkaConsumerGroup(groupId: string): Observable<any> {
    return this.http.delete<any>(`${this.baseUrl}/kafka/consumer-groups/${encodeURIComponent(groupId)}`);
  }

  getCatalogReportActivity(): Observable<any> {
    return this.http.get<any>(`${this.baseUrl}/reports/catalog-activity`);
  }

  // Audit
  getAuditTimeline(): Observable<AuditEvent[]> {
    return this.http.get<AuditEvent[]>(`${this.baseUrl}/audit/events`);
  }

  // Cart & Checkout
  getCart(): Observable<any> {
    return this.http.get<any>(`${this.baseUrl}/cart`);
  }

  syncCart(items: any[]): Observable<any> {
    return this.http.post<any>(`${this.baseUrl}/cart/sync`, items);
  }

  checkoutCart(type: string): Observable<any> {
    return this.http.post<any>(`${this.baseUrl}/cart/checkout/${type}`, {});
  }

  processCheckout(request: any): Observable<any> {
    return this.http.post<any>(`${this.baseUrl}/checkout/process`, request);
  }

  getMyOrders(): Observable<Order[]> {
    return this.http.get<Order[]>(`${this.baseUrl}/checkout/orders`);
  }
}
