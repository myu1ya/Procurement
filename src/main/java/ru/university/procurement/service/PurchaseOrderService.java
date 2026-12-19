package ru.university.procurement.service;

import ru.university.procurement.exception.ResourceNotFoundException;
import ru.university.procurement.exception.InvalidDeliveryException;
import ru.university.procurement.exception.OrderAlreadyExistsException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import lombok.extern.slf4j.Slf4j;

import ru.university.procurement.dto.DeliveryRequest;
import ru.university.procurement.model.PurchaseOrder;
import ru.university.procurement.model.PurchaseOrderStatus;
import ru.university.procurement.model.ProcurementStatus;
import ru.university.procurement.model.ProcurementRequest;
import ru.university.procurement.model.Supplier;
import ru.university.procurement.model.SupplierQuote;

import ru.university.procurement.repository.PurchaseOrderRepository;
import ru.university.procurement.repository.SupplierQuoteRepository;
import ru.university.procurement.repository.SupplierRepository;
import ru.university.procurement.repository.ProcurementRequestRepository;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Service
@Slf4j
public class PurchaseOrderService {

    private final PurchaseOrderRepository orderRepository;
    private final SupplierQuoteRepository quoteRepository;
    private final SupplierRepository supplierRepository;
    private final ProcurementRequestRepository requestRepository;

    public PurchaseOrderService(
            PurchaseOrderRepository orderRepository,
            SupplierQuoteRepository quoteRepository,
            SupplierRepository supplierRepository,
            ProcurementRequestRepository requestRepository) {

        this.orderRepository = orderRepository;
        this.quoteRepository = quoteRepository;
        this.supplierRepository = supplierRepository;
        this.requestRepository = requestRepository;
    }

    @Transactional
    public PurchaseOrder createOrderFromQuote(Long requestId, Long quoteId) {
        ProcurementRequest request = requestRepository.findOneById(requestId)
                .orElseThrow(() -> new ResourceNotFoundException("Заявка не найдена"));

        SupplierQuote quote = quoteRepository.findById(quoteId)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Предложение не найдено"));

        if (!requestId.equals(quote.getRequest().getId())) {
            throw new ResourceNotFoundException("Предложение не найдено в этой заявке");
        }

        if (request.getStatus() == ProcurementStatus.ORDERED
                || orderRepository.existsByAcceptedQuote_Request_Id(requestId)) {
            throw new OrderAlreadyExistsException();
        }

        List<SupplierQuote> quotes = quoteRepository.findByRequest_Id(requestId);
        for (SupplierQuote candidate : quotes) {
            candidate.setSelected(candidate.getId().equals(quoteId));
        }
        quoteRepository.saveAll(quotes);

        LocalDate orderedAt = LocalDate.now();

        PurchaseOrder order = PurchaseOrder.builder()
                .acceptedQuote(quote)
                .orderedAt(orderedAt)
                .expectedDeliveryDate(
                        orderedAt.plusDays(quote.getLeadTimeDays()))
                .status(PurchaseOrderStatus.PENDING)
                .build();

        request.setStatus(ProcurementStatus.ORDERED);
        requestRepository.save(request);

        PurchaseOrder saved = orderRepository.save(order);
        log.info("Выбрано предложение: requestId={}, quoteId={}", requestId, quoteId);
        log.info("Создан заказ: orderId={}, requestId={}, quoteId={}, expectedDeliveryDate={}",
                saved.getId(), quote.getRequest().getId(), quoteId, saved.getExpectedDeliveryDate());
        return saved;
    }

    public List<PurchaseOrder> getAllOrders() {
        return orderRepository.findAll();
    }

    public Optional<PurchaseOrder> getOrderById(Long id) {
        return orderRepository.findById(id);
    }

    public List<PurchaseOrder> getOrdersByStatus(
            PurchaseOrderStatus status) {
        return orderRepository.findByStatus(status);
    }

    @Transactional
    @org.springframework.cache.annotation.CacheEvict(cacheNames = "supplierCatalog", allEntries = true)
    public PurchaseOrder receiveOrder(
            Long id, DeliveryRequest deliveryRequest) {
        log.trace("Начата регистрация поставки: orderId={}", id);

        PurchaseOrder order = orderRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Заказ не найден"));

        if (order.getStatus() == PurchaseOrderStatus.CANCELLED) {
            log.warn("Приёмка отменённого заказа отклонена: orderId={}", id);
            throw new IllegalStateException(
                    "Нельзя принять отменённый заказ");
        }

        if (order.getActualDeliveryDate() != null) {
            log.warn("Повторная приёмка отклонена: orderId={}", id);
            throw new IllegalStateException(
                    "Поставка уже была зарегистрирована");
        }

        LocalDate actualDate = deliveryRequest.getActualDeliveryDate();
        BigDecimal actualPrice = deliveryRequest.getActualTotalPrice();
        Integer actualQuantity = deliveryRequest.getActualQuantity();

        if (actualDate == null) {
            throw new InvalidDeliveryException(
                    "Не указана фактическая дата поставки");
        }

        if (actualPrice == null
                || actualPrice.compareTo(BigDecimal.ZERO) <= 0) {
            throw new InvalidDeliveryException(
                    "Фактическая стоимость должна быть больше нуля");
        }

        if (actualQuantity == null || actualQuantity <= 0) {
            throw new InvalidDeliveryException("Фактическое количество должно быть больше нуля");
        }

        int orderedQuantity = order.getAcceptedQuote().getRequest().getQuantity();
        if (actualQuantity != orderedQuantity) {
            log.warn("Количество при поставке не совпало с заказом: orderId={}, orderedQuantity={}, actualQuantity={}",
                    id, orderedQuantity, actualQuantity);
            throw new InvalidDeliveryException(
                    "Количество не совпадает с заказом: заказано " + orderedQuantity + ", получено " + actualQuantity);
        }

        order.setActualDeliveryDate(actualDate);
        order.setActualTotalPrice(actualPrice);
        order.setActualQuantity(actualQuantity);

        if (!actualDate.isAfter(order.getExpectedDeliveryDate())) {
            order.setStatus(PurchaseOrderStatus.DELIVERED);
        } else {
            order.setStatus(PurchaseOrderStatus.DELAYED);
        }

        orderRepository.save(order);

        updateSupplierRating(order);
        log.info("Зарегистрирована поставка: orderId={}, status={}, actualDeliveryDate={}, actualQuantity={}",
                id, order.getStatus(), actualDate, actualQuantity);

        return order;
    }

    private void updateSupplierRating(PurchaseOrder order) {

        Supplier supplier = order.getAcceptedQuote().getSupplier();

        List<PurchaseOrder> completedOrders =
                orderRepository
                        .findByAcceptedQuote_Supplier_IdAndActualDeliveryDateIsNotNullAndActualTotalPriceIsNotNull(
                                supplier.getId());

        double totalRating = 0.0;
        int ratedOrders = 0;

        for (PurchaseOrder completedOrder : completedOrders) {

            SupplierQuote quote = completedOrder.getAcceptedQuote();

            BigDecimal pricePerUnit = quote.getPricePerUnit();
            int quantity = quote.getRequest().getQuantity();
            if (pricePerUnit == null || pricePerUnit.signum() <= 0 || quantity <= 0) {
                log.warn("Заказ пропущен при расчёте рейтинга из-за цены или количества: orderId={}, supplierId={}",
                        completedOrder.getId(), supplier.getId());
                continue;
            }

            BigDecimal quotedTotalPrice = pricePerUnit
                    .multiply(BigDecimal.valueOf(
                            quantity));

            BigDecimal actualTotalPrice =
                    completedOrder.getActualTotalPrice();

            BigDecimal deviation = actualTotalPrice
                    .subtract(quotedTotalPrice)
                    .abs()
                    .divide(quotedTotalPrice, 6, RoundingMode.HALF_UP);

            BigDecimal priceScore = BigDecimal.ONE
                    .subtract(deviation)
                    .max(BigDecimal.ZERO);

            double punctualityScore =
                    completedOrder.getStatus() == PurchaseOrderStatus.DELIVERED
                            ? 1.0 : 0.0;

            double orderRating = 5.0 * (
                    0.5 * punctualityScore
                            + 0.5 * priceScore.doubleValue());

            totalRating += orderRating;
            ratedOrders++;
        }

        double previousRating = supplier.getReliabilityScore();
        if (ratedOrders == 0) {
            return;
        }
        double rating = totalRating / ratedOrders;
        supplier.setReliabilityScore(rating);

        supplierRepository.save(supplier);
        log.info("Пересчитан рейтинг поставщика: supplierId={}, previousRating={}, rating={}, completedOrders={}",
                supplier.getId(), previousRating, rating, ratedOrders);
    }

    @Transactional
    public void deleteOrder(Long id) {
        orderRepository.deleteById(id);
    }
}
