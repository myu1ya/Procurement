package ru.university.procurement.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import ru.university.procurement.exception.OrderAlreadyExistsException;
import ru.university.procurement.exception.InvalidDeliveryException;
import ru.university.procurement.exception.ResourceNotFoundException;
import ru.university.procurement.dto.DeliveryRequest;
import ru.university.procurement.model.ProcurementRequest;
import ru.university.procurement.model.ProcurementStatus;
import ru.university.procurement.model.PurchaseOrder;
import ru.university.procurement.model.PurchaseOrderStatus;
import ru.university.procurement.model.SupplierQuote;
import ru.university.procurement.model.Supplier;
import ru.university.procurement.repository.ProcurementRequestRepository;
import ru.university.procurement.repository.PurchaseOrderRepository;
import ru.university.procurement.repository.SupplierQuoteRepository;
import ru.university.procurement.repository.SupplierRepository;

@ExtendWith(MockitoExtension.class)
class PurchaseOrderServiceTest {

    @Mock
    private PurchaseOrderRepository orders;
    @Mock
    private SupplierQuoteRepository quotes;
    @Mock
    private SupplierRepository suppliers;
    @Mock
    private ProcurementRequestRepository requests;
    @InjectMocks
    private PurchaseOrderService service;

    @Test
    void createOrderSelectsOneQuoteAndUpdatesRequest() {
        ProcurementRequest request = ProcurementRequest.builder().id(4L).status(ProcurementStatus.OPEN).build();
        SupplierQuote chosen = SupplierQuote.builder().id(7L).request(request).leadTimeDays(5).build();
        SupplierQuote other = SupplierQuote.builder().id(9L).request(request).selected(true).build();
        when(requests.findOneById(4L)).thenReturn(Optional.of(request));
        when(quotes.findById(7L)).thenReturn(Optional.of(chosen));
        when(quotes.findByRequest_Id(4L)).thenReturn(List.of(chosen, other));
        when(orders.save(any(PurchaseOrder.class))).thenAnswer(call -> call.getArgument(0));

        PurchaseOrder order = service.createOrderFromQuote(4L, 7L);

        assertSame(chosen, order.getAcceptedQuote());
        assertTrue(chosen.isSelected());
        assertFalse(other.isSelected());
        assertEquals(ProcurementStatus.ORDERED, request.getStatus());
        assertEquals(PurchaseOrderStatus.PENDING, order.getStatus());
        assertEquals(order.getOrderedAt().plusDays(5), order.getExpectedDeliveryDate());
    }

    @Test
    void quoteFromAnotherRequestIsRejected() {
        ProcurementRequest request = ProcurementRequest.builder().id(4L).build();
        ProcurementRequest otherRequest = ProcurementRequest.builder().id(5L).build();
        SupplierQuote quote = SupplierQuote.builder().id(7L).request(otherRequest).build();
        when(requests.findOneById(4L)).thenReturn(Optional.of(request));
        when(quotes.findById(7L)).thenReturn(Optional.of(quote));

        assertThrows(ResourceNotFoundException.class, () -> service.createOrderFromQuote(4L, 7L));
        assertFalse(quote.isSelected());
        verifyNoInteractions(orders);
    }

    @Test
    void existingOrderPreventsAnotherSelection() {
        ProcurementRequest request = ProcurementRequest.builder().id(4L).status(ProcurementStatus.OPEN).build();
        SupplierQuote quote = SupplierQuote.builder().id(7L).request(request).build();
        when(requests.findOneById(4L)).thenReturn(Optional.of(request));
        when(quotes.findById(7L)).thenReturn(Optional.of(quote));
        when(orders.existsByAcceptedQuote_Request_Id(4L)).thenReturn(true);

        assertThrows(OrderAlreadyExistsException.class, () -> service.createOrderFromQuote(4L, 7L));
        assertFalse(quote.isSelected());
    }

    @Test
    void receiveOrderWithMatchingQuantitySavesDeliveryAndUpdatesRating() {
        PurchaseOrder order = pendingOrder();
        when(orders.findById(8L)).thenReturn(Optional.of(order));
        when(orders.findByAcceptedQuote_Supplier_IdAndActualDeliveryDateIsNotNullAndActualTotalPriceIsNotNull(3L))
                .thenReturn(List.of(order));

        PurchaseOrder received = service.receiveOrder(8L, delivery(10));

        assertEquals(10, received.getActualQuantity());
        assertEquals(PurchaseOrderStatus.DELIVERED, received.getStatus());
        Supplier supplier = order.getAcceptedQuote().getSupplier();
        assertEquals(5.0, supplier.getReliabilityScore());
        verify(orders).save(order);
        verify(suppliers).save(supplier);
    }

    @Test
    void receiveOrderWithDifferentQuantityLeavesOrderPending() {
        PurchaseOrder order = pendingOrder();
        when(orders.findById(8L)).thenReturn(Optional.of(order));

        assertThrows(InvalidDeliveryException.class, () -> service.receiveOrder(8L, delivery(8)));

        assertEquals(PurchaseOrderStatus.PENDING, order.getStatus());
        assertNull(order.getActualDeliveryDate());
        assertNull(order.getActualQuantity());
        verifyNoInteractions(suppliers);
    }

    private PurchaseOrder pendingOrder() {
        ProcurementRequest request = ProcurementRequest.builder().quantity(10).build();
        Supplier supplier = Supplier.builder().id(3L).build();
        SupplierQuote quote = SupplierQuote.builder().request(request).supplier(supplier)
                .pricePerUnit(BigDecimal.valueOf(100)).build();
        return PurchaseOrder.builder().id(8L).acceptedQuote(quote)
                .expectedDeliveryDate(LocalDate.of(2026, 12, 16)).status(PurchaseOrderStatus.PENDING).build();
    }

    private DeliveryRequest delivery(int quantity) {
        DeliveryRequest delivery = new DeliveryRequest();
        delivery.setActualDeliveryDate(LocalDate.of(2026, 12, 16));
        delivery.setActualTotalPrice(BigDecimal.valueOf(1000));
        delivery.setActualQuantity(quantity);
        return delivery;
    }
}
