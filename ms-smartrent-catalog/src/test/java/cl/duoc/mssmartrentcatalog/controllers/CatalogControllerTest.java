package cl.duoc.mssmartrentcatalog.controllers;

import cl.duoc.mssmartrentcatalog.controllers.CatalogController.MachineRequest;
import cl.duoc.mssmartrentcatalog.entities.Machine;
import cl.duoc.mssmartrentcatalog.services.CatalogService;
import jakarta.persistence.EntityNotFoundException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import java.util.List;
import java.util.Map;
import java.util.Objects;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CatalogControllerTest {

    @Mock
    private CatalogService catalogService;

    @InjectMocks
    private CatalogController catalogController;

    private Machine testMachine;

    @BeforeEach
    void setUp() {
        testMachine = new Machine();
        testMachine.setId(1L);
        testMachine.setName("Grúa");
    }

    @Test
    void getCatalog_ShouldReturnAvailableMachines() {
        when(catalogService.getAllAvailableMachines()).thenReturn(List.of(testMachine));

        ResponseEntity<List<Machine>> response = catalogController.getCatalog();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        List<Machine> body = Objects.requireNonNull(response.getBody());
        assertFalse(body.isEmpty());
        assertEquals("Grúa", body.get(0).getName());
    }

    @Test
    void createMachine_ShouldMapRequestAndReturnCreatedMachine() {
        MachineRequest request = new MachineRequest("Grúa", "SN123", 1L, 50000.0, true);
        when(catalogService.createMachine(any(Machine.class))).thenReturn(testMachine);

        ResponseEntity<Machine> response = catalogController.createMachine(request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        verify(catalogService, times(1)).createMachine(any(Machine.class));
    }

    @Test
    void createMachine_ShouldSupportFrontendPayloadFields() {
        MachineRequest request = new MachineRequest(
                "Excavadora", null, null, null, null,
                "CAT-320D", 150000.0, "Movimiento de Tierra", 5, "DISPONIBLE"
        );
        when(catalogService.createMachine(any(Machine.class))).thenReturn(testMachine);

        ResponseEntity<Machine> response = catalogController.createMachine(request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        verify(catalogService, times(1)).createMachine(any(Machine.class));
    }

    @Test
    void updateMachine_ShouldReturnUpdatedMachine() {
        Map<String, Object> body = Map.of("dailyPrice", 150000, "availableStock", 5, "isAvailable", true);
        when(catalogService.updateMachine(1L, body)).thenReturn(testMachine);

        ResponseEntity<Machine> response = catalogController.updateMachine(1L, body);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        verify(catalogService, times(1)).updateMachine(1L, body);
    }

    @Test
    void updateMachine_ShouldReturnNotFoundWhenMissing() {
        Map<String, Object> body = Map.of("dailyPrice", 150000);
        when(catalogService.updateMachine(99L, body)).thenThrow(new EntityNotFoundException("Not found"));

        ResponseEntity<Machine> response = catalogController.updateMachine(99L, body);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    void deleteMachine_ShouldReturnNoContent() {
        doNothing().when(catalogService).deleteMachine(1L);

        ResponseEntity<Void> response = catalogController.deleteMachine(1L);

        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
        verify(catalogService, times(1)).deleteMachine(1L);
    }

    @Test
    void updateAvailability_ShouldReturnUpdatedMachine() {
        when(catalogService.updateMachineAvailability(1L, false)).thenReturn(testMachine);

        ResponseEntity<Machine> response = catalogController.updateAvailability(1L, false);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(catalogService, times(1)).updateMachineAvailability(1L, false);
    }

    @Test
    void updateAvailability_WithBodyMap_ShouldReturnUpdatedMachine() {
        when(catalogService.updateMachineAvailability(1L, false)).thenReturn(testMachine);

        ResponseEntity<Machine> response = catalogController.updateAvailability(1L, null, Map.of("isAvailable", false));

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(catalogService, times(1)).updateMachineAvailability(1L, false);
    }
    
    @Test
    void updateAvailability_ShouldReturnNotFoundWhenExceptionThrown() {
        when(catalogService.updateMachineAvailability(99L, false))
                .thenThrow(new EntityNotFoundException("Not found"));

        ResponseEntity<Machine> response = catalogController.updateAvailability(99L, false);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    void getMachineById_ShouldReturnMachineWhenFound() {
        when(catalogService.getMachineById(1L)).thenReturn(java.util.Optional.of(testMachine));

        ResponseEntity<Machine> response = catalogController.getMachineById(1L);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertEquals(1L, java.util.Objects.requireNonNull(response.getBody()).getId());
    }

    @Test
    void getMachineById_ShouldReturnNotFoundWhenMissing() {
        when(catalogService.getMachineById(99L)).thenReturn(java.util.Optional.empty());

        ResponseEntity<Machine> response = catalogController.getMachineById(99L);

        assertEquals(HttpStatus.NOT_FOUND, response.getStatusCode());
    }

    @Test
    void getAllCatalog_ShouldReturnAllMachines() {
        when(catalogService.getAllMachines()).thenReturn(List.of(testMachine));

        ResponseEntity<List<Machine>> response = catalogController.getAllCatalog();

        assertEquals(HttpStatus.OK, response.getStatusCode());
        assertNotNull(response.getBody());
        assertFalse(java.util.Objects.requireNonNull(response.getBody()).isEmpty());
    }

    @Test
    void createMachine_ShouldMapRequestWithNullIsAvailable() {
        MachineRequest request = new MachineRequest("Grúa", "SN123", 1L, 50000.0, null);
        when(catalogService.createMachine(any(Machine.class))).thenReturn(testMachine);

        ResponseEntity<Machine> response = catalogController.createMachine(request);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(catalogService, times(1)).createMachine(any(Machine.class));
    }

    @Test
    void createMachine_ShouldHandleBlankFieldsStatusesAndStock() {
        when(catalogService.createMachine(any(Machine.class))).thenAnswer(inv -> inv.getArgument(0));

        MachineRequest blankReq = new MachineRequest("  ", "  ", null, null, null, null, null, null, null, null);
        Machine blankRes = Objects.requireNonNull(catalogController.createMachine(blankReq).getBody());
        assertEquals("Equipo Nuevo", blankRes.getName());
        assertTrue(blankRes.getSerialNumber().startsWith("SKU-"));
        assertEquals(0.0, blankRes.getDailyPrice());
        assertTrue(blankRes.getIsAvailable());

        MachineRequest sinStockReq = new MachineRequest("M1", null, null, 100.0, null, "SKU-1", null, "Cat", 2, "SIN_STOCK");
        assertFalse(Objects.requireNonNull(catalogController.createMachine(sinStockReq).getBody()).getIsAvailable());

        MachineRequest mantReq = new MachineRequest("M2", null, null, 100.0, null, "SKU-2", null, "Cat", 2, "EN_MANTENCION");
        assertFalse(Objects.requireNonNull(catalogController.createMachine(mantReq).getBody()).getIsAvailable());

        MachineRequest zeroStockReq = new MachineRequest("M3", "SN-3", 1L, 100.0, null, null, null, null, 0, null);
        assertFalse(Objects.requireNonNull(catalogController.createMachine(zeroStockReq).getBody()).getIsAvailable());

        MachineRequest positiveStockReq = new MachineRequest("M4", "SN-4", 1L, 100.0, null, null, null, null, 2, null);
        assertTrue(Objects.requireNonNull(catalogController.createMachine(positiveStockReq).getBody()).getIsAvailable());
    }

    @Test
    void updateAvailability_WithNullParams_ShouldDefaultToTrue() {
        when(catalogService.updateMachineAvailability(1L, true)).thenReturn(testMachine);

        ResponseEntity<Machine> response = catalogController.updateAvailability(1L, null, null);

        assertEquals(HttpStatus.OK, response.getStatusCode());
        verify(catalogService).updateMachineAvailability(1L, true);
    }

    @Test
    void adjustStock_ShouldHandleQueryParamBodyInvalidAndNotFound() {
        when(catalogService.adjustMachineStock(1L, -1)).thenReturn(testMachine);
        assertEquals(HttpStatus.OK, catalogController.adjustStock(1L, -1, null).getStatusCode());

        when(catalogService.adjustMachineStock(1L, 1)).thenReturn(testMachine);
        assertEquals(HttpStatus.OK, catalogController.adjustStock(1L, null, Map.of("delta", 1)).getStatusCode());

        assertEquals(HttpStatus.BAD_REQUEST, catalogController.adjustStock(1L, null, Map.of("delta", "abc")).getStatusCode());

        when(catalogService.adjustMachineStock(99L, -1)).thenThrow(new EntityNotFoundException("Not found"));
        assertEquals(HttpStatus.NOT_FOUND, catalogController.adjustStock(99L, -1, null).getStatusCode());
    }
}
