package com.fooddelivery.service;

import com.fooddelivery.domain.DeliveryAddress;
import com.fooddelivery.domain.DriverStatus;
import com.fooddelivery.domain.MenuItem;
import com.fooddelivery.domain.Order;
import com.fooddelivery.domain.OrderItem;
import com.fooddelivery.domain.OrderStatus;
import com.fooddelivery.domain.OrderType;
import com.fooddelivery.domain.Restaurant;
import com.fooddelivery.domain.User;
import com.fooddelivery.exception.DeliveryPolicyException;
import com.fooddelivery.exception.InvalidOrderException;
import com.fooddelivery.exception.InvalidOrderStateException;
import com.fooddelivery.exception.ResourceNotFoundException;
import com.fooddelivery.repository.DriverRepository;
import com.fooddelivery.repository.OrderRepository;
import com.fooddelivery.repository.RestaurantRepository;
import com.fooddelivery.util.TimeProvider;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Places, looks up and cancels orders (US2.1 to US2.4).
 */
public class OrderService {

    /** Added to the delivery fee of express orders (US5.1). */
    private static final BigDecimal EXPRESS_EXTRA_FEE = new BigDecimal("10.00");

    private final RestaurantRepository restaurantRepository;
    private final OrderRepository orderRepository;
    private NotificationService notificationService;
    private DriverRepository driverRepository;
    private PricingService pricingService;
    private TimeProvider timeProvider;

    /**
     * Creates the service with only the repositories; no notifications are sent (used by tests).
     *
     * @param restaurantRepository used to look up the restaurant and its menu
     * @param orderRepository      used to store and find orders
     */
    public OrderService(RestaurantRepository restaurantRepository,
                        OrderRepository orderRepository) {
        this.restaurantRepository = restaurantRepository;
        this.orderRepository = orderRepository;
    }

    /**
     * Creates the service with repositories and notifications; no pricing service (used by tests).
     *
     * @param restaurantRepository used to look up the restaurant and its menu
     * @param orderRepository      used to store and find orders
     * @param notificationService  tells the customer about cancellations and status changes
     */
    public OrderService(RestaurantRepository restaurantRepository,
                        OrderRepository orderRepository, NotificationService notificationService) {
        this(restaurantRepository, orderRepository);
        this.notificationService = notificationService;
    }

    /**
     * Creates the service without a clock; the system clock is used for scheduled orders.
     *
     * @param restaurantRepository used to look up the restaurant and its menu
     * @param orderRepository      used to store and find orders
     * @param notificationService  tells the customer about cancellations and status changes
     * @param driverRepository     used to free the driver when an order ends
     * @param pricingService       calculates the bill of new orders
     */
    public OrderService(RestaurantRepository restaurantRepository, OrderRepository orderRepository,
                        NotificationService notificationService, DriverRepository driverRepository,
                        PricingService pricingService) {
        this(restaurantRepository, orderRepository, notificationService);
        this.driverRepository = driverRepository;
        this.pricingService = pricingService;
    }

    /**
     * Creates the service with every collaborator; this is the one the application uses.
     *
     * @param restaurantRepository used to look up the restaurant and its menu
     * @param orderRepository      used to store and find orders
     * @param notificationService  tells the customer about cancellations and status changes
     * @param driverRepository     used to free the driver when an order ends
     * @param pricingService       calculates the bill of new orders
     * @param timeProvider         gives the current time, used to check scheduled orders
     */
    public OrderService(RestaurantRepository restaurantRepository, OrderRepository orderRepository,
                        NotificationService notificationService, DriverRepository driverRepository,
                        PricingService pricingService, TimeProvider timeProvider) {
        this(restaurantRepository, orderRepository, notificationService, driverRepository,
                pricingService);
        this.timeProvider = timeProvider;
    }

    /**
     * Validates and places an order. The checks run in this order: restaurant
     * exists and is open, the order has items, every line is valid, the
     * delivery address is valid and inside the delivery zone, and the items
     * total reaches the minimum order value. Nothing is saved if any check fails.
     *
     * @param customer     who is ordering, must not be null
     * @param restaurantId the restaurant to order from
     * @param lines        the requested items and quantities
     * @param address      where to deliver
     * @return the saved order, with status Pending
     * @throws ResourceNotFoundException if the restaurant does not exist
     * @throws InvalidOrderException     if the order content is invalid
     * @throws DeliveryPolicyException   if a delivery policy is violated
     */
    public Order placeOrder(User customer, String restaurantId,
                            List<OrderLineRequest> lines, DeliveryAddress address) {
        return placeOrder(customer, restaurantId, lines, address, "NORMAL");
    }

    /**
     * Same as the other placeOrder but also calculates the bill with the given
     * pricing type (US4.2, US4.3).
     *
     * @param customer     who is ordering, must not be null
     * @param restaurantId the restaurant to order from
     * @param lines        the requested items and quantities
     * @param address      where to deliver
     * @param pricingType  NORMAL, PEAK, EXPRESS or PROMO
     * @return the saved order, with status Pending
     */
    public Order placeOrder(User customer, String restaurantId,
                            List<OrderLineRequest> lines, DeliveryAddress address, String pricingType) {
        return placeOrder(customer, restaurantId, lines, address, pricingType,
                OrderType.STANDARD.name(), null);
    }

    /**
     * Places an order of a given type (US5.1, US5.2).
     * EXPRESS adds 10 to the delivery fee, SCHEDULED needs a delivery time in the future,
     * STANDARD follows the normal rules.
     *
     * @param customer      who is ordering, must not be null
     * @param restaurantId  the restaurant to order from
     * @param lines         the requested items and quantities
     * @param address       where to deliver
     * @param pricingType   NORMAL, PEAK, EXPRESS or PROMO
     * @param orderType     STANDARD, EXPRESS or SCHEDULED; {@code null} means STANDARD
     * @param scheduledTime delivery time for SCHEDULED orders, otherwise ignored
     * @return the saved order, with status Pending
     * @throws ResourceNotFoundException if the restaurant does not exist
     * @throws InvalidOrderException     if the order type, time or content is invalid
     * @throws DeliveryPolicyException   if a delivery policy is violated
     */
    public Order placeOrder(User customer, String restaurantId, List<OrderLineRequest> lines,
                            DeliveryAddress address, String pricingType, String orderType,
                            LocalDateTime scheduledTime) {
        OrderType type = OrderType.fromText(orderType);
        checkScheduledTime(type, scheduledTime);
        if (customer == null) {
            throw new InvalidOrderException("A customer is required");
        }
        Restaurant restaurant = findOpenRestaurant(restaurantId);
        List<OrderItem> items = buildItems(restaurant, lines);
        checkDeliveryPolicies(restaurant, address, items);

        Order order = new Order("ORD-" + (orderRepository.findAll().size() + 1),
                customer, restaurant, items, address);
        if (pricingService != null) {
            pricingService.applyPricing(order, pricingType);
        }
        applyOrderType(order, type, scheduledTime);
        orderRepository.save(order);
        return order;
    }

    /** A scheduled order needs a delivery time in the future; other types need nothing. */
    private void checkScheduledTime(OrderType type, LocalDateTime scheduledTime) {
        if (type != OrderType.SCHEDULED) {
            return;
        }
        if (scheduledTime == null) {
            throw new InvalidOrderException("Scheduled orders need a delivery time");
        }
        LocalDateTime now = timeProvider != null ? timeProvider.now() : LocalDateTime.now();
        if (!scheduledTime.isAfter(now)) {
            throw new InvalidOrderException("Scheduled delivery time must be in the future");
        }
    }

    private Restaurant findOpenRestaurant(String restaurantId) {
        Restaurant restaurant = restaurantRepository.findById(restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Restaurant not found: " + restaurantId));
        if (!restaurant.isOpen()) {
            throw new InvalidOrderException("Restaurant is closed: " + restaurant.getName());
        }
        return restaurant;
    }

    /** Stores the type on the order: express adds to the fee, scheduled keeps the time. */
    private void applyOrderType(Order order, OrderType type, LocalDateTime scheduledTime) {
        order.setOrderType(type.name());
        if (type == OrderType.EXPRESS) {
            order.setDeliveryFee(order.getDeliveryFee().add(EXPRESS_EXTRA_FEE));
            order.setTotal(order.getItemsTotal().add(order.getDeliveryFee())
                    .subtract(order.getDiscount()));
        } else if (type == OrderType.SCHEDULED) {
            order.setScheduledTime(scheduledTime);
        }
    }

    /**
     * Cancels an order that has not yet entered preparation.
     *
     * @param orderId the order id
     * @return the cancelled order
     * @throws ResourceNotFoundException                          if the order does not exist
     * @throws com.fooddelivery.exception.InvalidOrderStateException if it can no longer be cancelled
     */
    public Order cancelOrder(String orderId) {
        Order order = getOrder(orderId);
        order.cancel();
        if (order.getDriver() != null && driverRepository != null) {
            order.getDriver().setStatus(DriverStatus.AVAILABLE);
            driverRepository.save(order.getDriver());
        }
        orderRepository.save(order);
        notifyCustomer(order, "was cancelled");
        return order;
    }

    /**
     * Changes the status of an order and notifies the customer (US3.3, US3.4).
     * A delivered order frees its driver at the customer's location.
     *
     * @param orderId   the order id
     * @param newStatus the next status of the order
     * @return the updated order
     * @throws ResourceNotFoundException  if the order does not exist
     * @throws InvalidOrderStateException if the change is not allowed or there is no driver yet
     */
    public Order updateStatus(String orderId, OrderStatus newStatus) {
        Order order = getOrder(orderId);
        if (newStatus == OrderStatus.OUT_FOR_DELIVERY && order.getDriver() == null) {
            throw new InvalidOrderStateException("Assign a driver before sending the order out");
        }
        order.changeStatus(newStatus);
        if (newStatus == OrderStatus.DELIVERED && driverRepository != null) {
            // driver is free again
            order.getDriver().setStatus(DriverStatus.AVAILABLE);
            order.getDriver().setLocation(order.getDeliveryAddress().getLocation());
            driverRepository.save(order.getDriver());
        }
        orderRepository.save(order);
        notifyCustomer(order, statusMessage(newStatus));
        return order;
    }

    private static String statusMessage(OrderStatus status) {
        if (status == OrderStatus.OUT_FOR_DELIVERY) {
            return "is out for delivery";
        }
        if (status == OrderStatus.DELIVERED) {
            return "has been delivered. Enjoy your meal!";
        }
        return "is now " + status;
    }

    /** Sends "Your order ORD-n ..." to the customer when notifications are enabled. */
    private void notifyCustomer(Order order, String text) {
        if (notificationService != null) {
            notificationService.send(order.getCustomer().getId(),
                    "Your order " + order.getId() + " " + text);
        }
    }

    /**
     * Status change made by the driver from the driver screen. Drivers can
     * only pick up (Out for Delivery) and deliver their own orders.
     *
     * @param driverId  the driver making the change
     * @param orderId   the order id
     * @param newStatus OUT_FOR_DELIVERY or DELIVERED
     * @return the updated order
     * @throws InvalidOrderStateException if the order is not the driver's or the status is not allowed
     */
    public Order updateStatusByDriver(String driverId, String orderId, OrderStatus newStatus) {
        Order order = getOrder(orderId);
        if (order.getDriver() == null || !order.getDriver().getId().equals(driverId)) {
            throw new InvalidOrderStateException("Order " + orderId + " is not assigned to you");
        }
        if (newStatus != OrderStatus.OUT_FOR_DELIVERY && newStatus != OrderStatus.DELIVERED) {
            throw new InvalidOrderStateException("Drivers can only pick up or deliver orders");
        }
        return updateStatus(orderId, newStatus);
    }

    /**
     * Returns the status that follows the given one in the order lifecycle.
     *
     * @param status the current status
     * @return the status after the given one, or {@code null} if there is none
     */
    public OrderStatus nextStatus(OrderStatus status) {
        if (status == OrderStatus.PENDING) {
            return OrderStatus.CONFIRMED;
        } else if (status == OrderStatus.CONFIRMED) {
            return OrderStatus.PREPARING;
        } else if (status == OrderStatus.PREPARING) {
            return OrderStatus.READY;
        } else if (status == OrderStatus.READY) {
            return OrderStatus.OUT_FOR_DELIVERY;
        } else if (status == OrderStatus.OUT_FOR_DELIVERY) {
            return OrderStatus.DELIVERED;
        }
        return null;
    }

    /**
     * Moves the order one step forward in its lifecycle.
     *
     * @param orderId the order id
     * @return the updated order
     * @throws InvalidOrderStateException if the order is already delivered or cancelled
     */
    public Order advanceStatus(String orderId) {
        Order order = getOrder(orderId);
        OrderStatus next = nextStatus(order.getStatus());
        if (next == null) {
            throw new InvalidOrderStateException("Order " + orderId + " is already " + order.getStatus());
        }
        return updateStatus(orderId, next);
    }

    /**
     * Returns every order, used by the manager screen.
     *
     * @return every order, used by the manager screen
     */
    public List<Order> getAllOrders() {
        return orderRepository.findAll();
    }

    /**
     * Finds an order.
     *
     * @param orderId the order id
     * @return the order
     * @throws ResourceNotFoundException if the order does not exist
     */
    public Order getOrder(String orderId) {
        return orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));
    }

    /**
     * Lists a customer's orders.
     *
     * @param customer the customer
     * @return that customer's orders
     */
    public List<Order> getOrdersFor(User customer) {
        return orderRepository.findByCustomerId(customer.getId());
    }

    /**
     * Small text report for the manager: orders per status and money collected.
     *
     * @return one line with the counts and the amounts
     */
    public String getSummary() {
        List<Order> all = orderRepository.findAll();
        int pending = 0;
        int active = 0;
        int delivered = 0;
        int cancelled = 0;
        BigDecimal revenue = BigDecimal.ZERO;
        BigDecimal unpaid = BigDecimal.ZERO;
        for (Order o : all) {
            if (o.getStatus() == OrderStatus.PENDING) {
                pending++;
            } else if (o.getStatus() == OrderStatus.DELIVERED) {
                delivered++;
            } else if (o.getStatus() == OrderStatus.CANCELLED) {
                cancelled++;
            } else {
                active++;
            }
            if (o.getPaymentStatus().equals("PAID")) {
                revenue = revenue.add(o.getTotal());
            } else if (o.getStatus() != OrderStatus.CANCELLED) {
                unpaid = unpaid.add(o.getTotal());
            }
        }
        return "Orders: " + all.size() + " | Pending: " + pending + " | In progress: " + active
                + " | Delivered: " + delivered + " | Cancelled: " + cancelled
                + " | Collected: " + revenue + " | Not paid yet: " + unpaid;
    }

    private List<OrderItem> buildItems(Restaurant restaurant, List<OrderLineRequest> lines) {
        if (lines == null || lines.isEmpty()) {
            throw new InvalidOrderException("An order must contain at least one item");
        }
        List<OrderItem> items = new ArrayList<>();
        for (OrderLineRequest line : lines) {
            if (line == null || line.getQuantity() < 1) {
                throw new InvalidOrderException("Quantity must be at least 1");
            }
            MenuItem menuItem = restaurant.findMenuItem(line.getMenuItemId())
                    .orElseThrow(() -> new InvalidOrderException(
                            "Item is not on the menu: " + line.getMenuItemId()));
            if (!menuItem.isAvailable()) {
                throw new InvalidOrderException("Item is not available: " + menuItem.getName());
            }
            items.add(new OrderItem(menuItem, line.getQuantity()));
        }
        return items;
    }

    private void checkDeliveryPolicies(Restaurant restaurant, DeliveryAddress address,
                                       List<OrderItem> items) {
        if (address == null || !address.isValid()) {
            throw new DeliveryPolicyException("Invalid delivery address");
        }
        if (!restaurant.isWithinDeliveryZone(address.getLocation())) {
            throw new DeliveryPolicyException("Delivery address is outside the delivery zone of "
                    + restaurant.getName());
        }
        BigDecimal total = BigDecimal.ZERO;
        for (OrderItem item : items) {
            total = total.add(item.getSubtotal());
        }
        if (total.compareTo(restaurant.getMinimumOrderValue()) < 0) {
            throw new DeliveryPolicyException("Order total " + total.toPlainString()
                    + " is below the minimum order value "
                    + restaurant.getMinimumOrderValue().toPlainString());
        }
    }
}
