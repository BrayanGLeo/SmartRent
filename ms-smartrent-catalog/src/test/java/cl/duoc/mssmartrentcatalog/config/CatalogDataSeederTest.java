package cl.duoc.mssmartrentcatalog.config;

import cl.duoc.mssmartrentcatalog.entities.Category;
import cl.duoc.mssmartrentcatalog.entities.Machine;
import cl.duoc.mssmartrentcatalog.repositories.CategoryRepository;
import cl.duoc.mssmartrentcatalog.repositories.MachineRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings("null")
class CatalogDataSeederTest {

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private MachineRepository machineRepository;

    @InjectMocks
    private CatalogDataSeeder seeder;

    @Test
    void run_WhenCatalogEmpty_ShouldSeedFiveCategoriesAndThirteenMachines() {
        when(machineRepository.count()).thenReturn(0L);
        when(categoryRepository.findByNameIgnoreCase(anyString())).thenReturn(Optional.empty());
        when(categoryRepository.save(any(Category.class))).thenAnswer(inv -> inv.getArgument(0));
        when(machineRepository.findBySerialNumberIgnoreCase(anyString())).thenReturn(Optional.empty());
        when(machineRepository.save(any(Machine.class))).thenAnswer(inv -> inv.getArgument(0));

        seeder.run();

        verify(categoryRepository, times(5)).save(any(Category.class));
        verify(machineRepository, times(13)).save(any(Machine.class));
    }

    @Test
    void run_WhenCatalogAlreadyPopulated_ShouldSkipSeeding() {
        when(machineRepository.count()).thenReturn(13L);

        seeder.run();

        verify(categoryRepository, never()).save(any(Category.class));
        verify(machineRepository, never()).save(any(Machine.class));
    }
}
