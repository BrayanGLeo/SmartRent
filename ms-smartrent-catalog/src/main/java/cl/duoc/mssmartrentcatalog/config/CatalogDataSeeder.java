package cl.duoc.mssmartrentcatalog.config;

import cl.duoc.mssmartrentcatalog.entities.Category;
import cl.duoc.mssmartrentcatalog.entities.Machine;
import cl.duoc.mssmartrentcatalog.repositories.CategoryRepository;
import cl.duoc.mssmartrentcatalog.repositories.MachineRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.Map;

@Component
@ConditionalOnProperty(name = "smartrent.catalog.seed.enabled", havingValue = "true", matchIfMissing = true)
public class CatalogDataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(CatalogDataSeeder.class);

    private final CategoryRepository categoryRepository;
    private final MachineRepository machineRepository;

    public CatalogDataSeeder(CategoryRepository categoryRepository, MachineRepository machineRepository) {
        this.categoryRepository = categoryRepository;
        this.machineRepository = machineRepository;
    }

    @Override
    public void run(String... args) {
        if (machineRepository.count() > 0) {
            backfillMissingStock();
            log.info("Catálogo ya poblado ({} equipos). Se omite seed inicial.", machineRepository.count());
            return;
        }

        Map<String, Category> categories = new LinkedHashMap<>();
        categories.put("Maquinaria Pesada", getOrCreateCategory("Maquinaria Pesada",
                "Equipos de gran tamaño para construcción, movimiento de tierras y demolición."));
        categories.put("Herramientas Eléctricas", getOrCreateCategory("Herramientas Eléctricas",
                "Herramientas motorizadas para trabajos de precisión, corte y perforación."));
        categories.put("Equipos de Elevación", getOrCreateCategory("Equipos de Elevación",
                "Plataformas, grúas y montacargas para trabajos en altura."));
        categories.put("Generadores y Energía", getOrCreateCategory("Generadores y Energía",
                "Generadores eléctricos, compresores y equipos de soporte energético."));
        categories.put("Jardinería y Paisajismo", getOrCreateCategory("Jardinería y Paisajismo",
                "Equipos para el mantenimiento de áreas verdes y agricultura ligera."));

        saveMachine("Excavadora Oruga Cat 320", "CAT-320-001", categories.get("Maquinaria Pesada"), 150000.0, true);
        saveMachine("Retroexcavadora John Deere 310L", "JD-310L-042", categories.get("Maquinaria Pesada"), 120000.0, true);
        saveMachine("Rodillo Compactador Bomag", "BMG-RC-909", categories.get("Maquinaria Pesada"), 85000.0, true);

        saveMachine("Taladro Percutor Makita 18V", "MAK-TP-01", categories.get("Herramientas Eléctricas"), 15000.0, true);
        saveMachine("Demoledor Bosch GSH 11 E", "BOS-GSH-11E", categories.get("Herramientas Eléctricas"), 25000.0, true);
        saveMachine("Sierra Circular DeWalt", "DW-SC-700", categories.get("Herramientas Eléctricas"), 12000.0, false);

        saveMachine("Plataforma Articulada JLG 450AJ", "JLG-450-X", categories.get("Equipos de Elevación"), 95000.0, true);
        saveMachine("Montacargas Yale 3 Toneladas", "YAL-MC-03", categories.get("Equipos de Elevación"), 75000.0, true);

        saveMachine("Generador Diésel Cummins 50kVA", "CUM-50-GEN", categories.get("Generadores y Energía"), 60000.0, true);
        saveMachine("Generador Portátil Honda EU2200i", "HON-EU-22", categories.get("Generadores y Energía"), 20000.0, true);
        saveMachine("Compresor de Aire Sullair 185", "SUL-185-AIR", categories.get("Generadores y Energía"), 45000.0, true);

        saveMachine("Motosierra Husqvarna 450", "HUS-450-MS", categories.get("Jardinería y Paisajismo"), 18000.0, true);
        saveMachine("Cortadora de Pasto Honda", "HON-CP-11", categories.get("Jardinería y Paisajismo"), 15000.0, true);

        log.info("Seed inicial de catálogo completado: 5 categorías y 13 maquinarias cargadas en PostgreSQL.");
    }

    private void backfillMissingStock() {
        for (Machine m : machineRepository.findAll()) {
            boolean changed = false;
            if (m.getTotalStock() == null || m.getTotalStock() < 1) {
                m.setTotalStock(5);
                changed = true;
            }
            if (m.getAvailableStock() == null || m.getAvailableStock() < 0) {
                m.setAvailableStock(Boolean.TRUE.equals(m.getIsAvailable()) ? m.getTotalStock() : 0);
                changed = true;
            }
            if (changed) {
                machineRepository.save(m);
            }
        }
    }

    private Category getOrCreateCategory(String name, String description) {
        return categoryRepository.findByNameIgnoreCase(name).orElseGet(() -> {
            Category c = new Category();
            c.setName(name);
            c.setDescription(description);
            return categoryRepository.save(c);
        });
    }

    private void saveMachine(String name, String serialNumber, Category category, double dailyPrice, boolean available) {
        if (machineRepository.findBySerialNumberIgnoreCase(serialNumber).isPresent()) {
            return;
        }
        Machine m = new Machine();
        m.setName(name);
        m.setSerialNumber(serialNumber);
        m.setCategory(category);
        m.setDailyPrice(dailyPrice);
        m.setIsAvailable(available);
        m.setTotalStock(5);
        m.setAvailableStock(available ? 5 : 0);
        machineRepository.save(m);
    }
}
