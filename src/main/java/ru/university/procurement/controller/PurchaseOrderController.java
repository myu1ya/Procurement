
package ru.university.procurement.controller;

import org.springframework.security.access.prepost.PreAuthorize;
import ru.university.procurement.exception.ResourceNotFoundException;

import org.springframework.web.bind.annotation.*;

import ru.university.procurement.dto.DeliveryRequest;
import ru.university.procurement.model.PurchaseOrder;
import ru.university.procurement.model.PurchaseOrderStatus;
import ru.university.procurement.service.PurchaseOrderService;

import java.util.List;

@RestController
@RequestMapping("/api/purchase-orders")
public class PurchaseOrderController {

    private final PurchaseOrderService purchaseOrderService;

    public PurchaseOrderController(
            PurchaseOrderService purchaseOrderService) {
        this.purchaseOrderService = purchaseOrderService;
    }

    @PreAuthorize("hasAuthority('PROCUREMENT:READ')")
    @GetMapping
    public List<PurchaseOrder> getAllOrders() {
        return purchaseOrderService.getAllOrders();
    }

    @PreAuthorize("hasAuthority('PROCUREMENT:READ')")
    @GetMapping("/{id}")
    public PurchaseOrder getOrderById(@PathVariable Long id) {
        return purchaseOrderService.getOrderById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Заказ не найден"));
    }

    @PreAuthorize("hasAuthority('PROCUREMENT:READ')")
    @GetMapping("/status/{status}")
    public List<PurchaseOrder> getOrdersByStatus(
            @PathVariable PurchaseOrderStatus status) {
        return purchaseOrderService.getOrdersByStatus(status);
    }

    @PreAuthorize("hasAuthority('PROCUREMENT:APPROVE')")
    @PutMapping("/{id}/receive")
    public PurchaseOrder receiveOrder(
            @PathVariable Long id,
            @RequestBody DeliveryRequest deliveryRequest) {
        return purchaseOrderService.receiveOrder(id, deliveryRequest);
    }

    @PreAuthorize("hasAuthority('PROCUREMENT:DELETE')")
    @DeleteMapping("/{id}")
    public void deleteOrder(@PathVariable Long id) {
        purchaseOrderService.deleteOrder(id);
    }
}
