package cl.duoc.mssmartrentrentals.services;

import cl.duoc.mssmartrentrentals.clients.CatalogClient;
import cl.duoc.mssmartrentrentals.entities.Rental;
import cl.duoc.mssmartrentrentals.entities.RentalStatus;
import cl.duoc.mssmartrentrentals.events.RentalEventPublisher;
import cl.duoc.mssmartrentrentals.repositories.RentalRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.NoSuchElementException;

@Service
public class RentalService {

    private final RentalRepository rentalRepository;
    private final CatalogClient catalogClient;
    private final RentalEventPublisher eventPublisher;

    public RentalService(RentalRepository rentalRepository, CatalogClient catalogClient, RentalEventPublisher eventPublisher) {
        this.rentalRepository = rentalRepository;
        this.catalogClient = catalogClient;
        this.eventPublisher = eventPublisher;
    }

    @Transactional
    public Rental createRental(Rental rental) {
        rental.setStatus(RentalStatus.SOLICITADO);
        Rental savedRental = rentalRepository.save(rental);

        eventPublisher.publishAuditAndReportEvent(
                savedRental.getId(),
                savedRental.getMachineId(),
                savedRental.getUserId(),
                null,
                savedRental.getStatus().name(),
                "RENTAL_CREATED"
        );
        return savedRental;
    }

    @Transactional
    public Rental createExpressRental(Rental rental) {
        catalogClient.adjustStock(rental.getMachineId(), -1);
        rental.setStatus(RentalStatus.APROBADO);
        Rental savedRental = rentalRepository.save(rental);

        eventPublisher.publishAuditAndReportEvent(
                savedRental.getId(),
                savedRental.getMachineId(),
                savedRental.getUserId(),
                null,
                savedRental.getStatus().name(),
                "RENTAL_CREATED"
        );
        return savedRental;
    }

    public List<Rental> getRentalsByUser(String userId) {
        return rentalRepository.findByUserId(userId);
    }

    public List<Rental> getAllRentals() {
        return rentalRepository.findAll();
    }

    @Transactional
    public Rental changeRentalStatus(@org.springframework.lang.NonNull Long rentalId, RentalStatus newStatus, String operatorEmail) {
        Rental rental = rentalRepository.findById(rentalId)
            .orElseThrow(() -> new NoSuchElementException("Rental not found"));

        RentalStatus currentStatus = rental.getStatus();

        if (currentStatus == newStatus) {
            return rental;
        }

        // Máquina de estados básica
        validateTransition(currentStatus, newStatus);

        // Actualización síncrona de stock en catálogo antes de persistir el cambio de estado para evitar inconsistencias
        switch (newStatus) {
            case APROBADO -> catalogClient.adjustStock(rental.getMachineId(), -1);
            case DEVUELTO -> catalogClient.adjustStock(rental.getMachineId(), 1);
            case CANCELADO -> {
                if (currentStatus == RentalStatus.APROBADO || currentStatus == RentalStatus.EN_PREPARACION) {
                    catalogClient.adjustStock(rental.getMachineId(), 1);
                }
            }
            default -> {
                // Otros estados no modifican stock en catálogo
            }
        }

        rental.setStatus(newStatus);
        Rental updatedRental = rentalRepository.save(rental);

        // Destinatario real: el arrendatario dueño del arriendo (con respaldo al operador solo si userId está vacío)
        String recipientEmail = (updatedRental.getUserId() != null && !updatedRental.getUserId().isBlank())
                ? updatedRental.getUserId()
                : operatorEmail;

        // Eventos asíncronos según el nuevo estado
        switch (newStatus) {
            case APROBADO -> eventPublisher.publishEmailEvent(updatedRental.getId(), recipientEmail, "APROBADO");
            case EN_PREPARACION -> eventPublisher.publishPrepEvent(updatedRental.getId(), updatedRental.getMachineId());
            case DEVUELTO -> eventPublisher.publishEmailEvent(updatedRental.getId(), recipientEmail, "DEVUELTO");
            case CANCELADO -> eventPublisher.publishEmailEvent(updatedRental.getId(), recipientEmail, "CANCELADO");
            default -> {
                // EN_TERRENO solo registra el cambio de estado en Kafka
            }
        }

        // Siempre mandamos el evento de auditoría a Kafka
        eventPublisher.publishAuditAndReportEvent(
                updatedRental.getId(),
                updatedRental.getMachineId(),
                updatedRental.getUserId(),
                currentStatus.name(),
                updatedRental.getStatus().name(),
                "RENTAL_STATUS_CHANGED"
        );

        return updatedRental;
    }

    private void validateTransition(RentalStatus current, RentalStatus next) {
        if (current == next) return;

        boolean valid = switch (current) {
            case SOLICITADO -> next == RentalStatus.APROBADO || next == RentalStatus.CANCELADO;
            case APROBADO -> next == RentalStatus.EN_PREPARACION || next == RentalStatus.CANCELADO;
            case EN_PREPARACION -> next == RentalStatus.EN_TERRENO || next == RentalStatus.CANCELADO;
            case EN_TERRENO -> next == RentalStatus.DEVUELTO;
            case DEVUELTO, CANCELADO -> false; // Estados finales
        };

        if (!valid) {
            throw new IllegalStateException("Transición de estado inválida de " + current + " a " + next);
        }
    }
}
