package com.fooddelivery.service;

import com.fooddelivery.domain.Driver;
import com.fooddelivery.domain.DriverStatus;
import com.fooddelivery.domain.Location;
import com.fooddelivery.domain.Order;
import com.fooddelivery.domain.OrderStatus;
import com.fooddelivery.exception.InvalidOrderStateException;
import com.fooddelivery.exception.NoDriverAvailableException;
import com.fooddelivery.exception.ResourceNotFoundException;
import com.fooddelivery.repository.DriverRepository;
import com.fooddelivery.repository.OrderRepository;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToDoubleFunction;

/**
 * Assigns drivers to orders (US3.1, US3.2) and notifies the customer (US3.4).
 */
public class DriverService {

    private final DriverRepository driverRepository;
    private final OrderRepository orderRepository;
    private final NotificationService notificationService;

    /**
     * Creates the service with the objects it depends on.
     *
     * @param driverRepository    used to find and save drivers
     * @param orderRepository     used to find and save orders
     * @param notificationService tells the customer and the driver about an assignment
     */
    public DriverService(DriverRepository driverRepository, OrderRepository orderRepository,
                         NotificationService notificationService) {
        this.driverRepository = driverRepository;
        this.orderRepository = orderRepository;
        this.notificationService = notificationService;
    }

    /**
     * Returns all drivers, available or busy.
     *
     * @return all drivers, available or busy
     */
    public List<Driver> getAllDrivers() {
        return driverRepository.findAll();
    }

    /**
     * Finds a driver.
     *
     * @param driverId the driver id
     * @return the driver
     * @throws ResourceNotFoundException if the driver does not exist
     */
    public Driver getDriver(String driverId) {
        return driverRepository.findById(driverId)
                .orElseThrow(() -> new ResourceNotFoundException("Driver not found: " + driverId));
    }

    /**
     * Returns every order assigned to a driver.
     *
     * @param driverId the driver id
     * @return every order that was given to this driver, oldest first
     */
    public List<Order> getOrdersForDriver(String driverId) {
        return orderRepository.findByDriverId(driverId);
    }

    /**
     * Returns the order the driver is delivering now.
     *
     * @param driverId the driver id
     * @return the order the driver is delivering now, or {@code null}
     */
    public Order getCurrentOrder(String driverId) {
        for (Order o : orderRepository.findByDriverId(driverId)) {
            if (o.getStatus() != OrderStatus.DELIVERED && o.getStatus() != OrderStatus.CANCELLED) {
                return o;
            }
        }
        return null;
    }

    /**
     * Driver goes online (available) or offline (busy). A driver with an
     * active delivery cannot go online.
     *
     * @param driverId  the driver id
     * @param available {@code true} to go online, {@code false} to go offline
     * @return the updated driver
     * @throws InvalidOrderStateException if the driver still has an active delivery
     */
    public Driver setAvailable(String driverId, boolean available) {
        Driver driver = getDriver(driverId);
        if (available && getCurrentOrder(driverId) != null) {
            throw new InvalidOrderStateException("Finish your current delivery first");
        }
        if (available) {
            driver.setStatus(DriverStatus.AVAILABLE);
        } else {
            driver.setStatus(DriverStatus.BUSY);
        }
        driverRepository.save(driver);
        return driver;
    }

    /**
     * Returns the drivers that can take a new order now.
     *
     * @return the drivers that can take a new order now
     */
    public List<Driver> getAvailableDrivers() {
        List<Driver> result = new ArrayList<>();
        for (Driver d : driverRepository.findAll()) {
            if (d.getStatus() == DriverStatus.AVAILABLE) {
                result.add(d);
            }
        }
        return result;
    }

    /**
     * Assigns a specific driver to an order.
     *
     * @param orderId  the order that needs a driver
     * @param driverId the driver chosen by the manager
     * @return the order with its driver set
     * @throws ResourceNotFoundException   if the order or the driver does not exist
     * @throws InvalidOrderStateException  if the order is finished or already has a driver
     * @throws NoDriverAvailableException  if the driver is busy or cannot deliver this order
     */
    public Order assignDriver(String orderId, String driverId) {
        Order order = findOrderWithoutDriver(orderId);
        Driver driver = getDriver(driverId);
        if (driver.getStatus() != DriverStatus.AVAILABLE) {
            throw new NoDriverAvailableException("Driver " + driver.getName() + " is busy");
        }
        if (!driver.canDeliver(order)) {
            throw new NoDriverAvailableException(driver.getType() + " driver " + driver.getName()
                    + " cannot deliver this order (distance or size)");
        }
        return assign(order, driver);
    }

    /**
     * Picks a driver automatically among the available drivers that can deliver the order.
     *
     * @param orderId the order that needs a driver
     * @param mode    "NEAREST" (closest to the restaurant) or "FASTEST" (shortest total trip time)
     * @return the order with its driver set
     * @throws IllegalArgumentException   if the mode is unknown
     * @throws NoDriverAvailableException if no eligible driver is available
     */
    public Order assignBestDriver(String orderId, String mode) {
        Order order = findOrderWithoutDriver(orderId);
        ToDoubleFunction<Driver> cost = costFunction(order, mode);
        Driver best = null;
        double bestCost = Double.MAX_VALUE;
        for (Driver d : driverRepository.findAll()) {
            if (d.getStatus() == DriverStatus.AVAILABLE && d.canDeliver(order)
                    && cost.applyAsDouble(d) < bestCost) {
                bestCost = cost.applyAsDouble(d);
                best = d;
            }
        }
        if (best == null) {
            throw new NoDriverAvailableException("No eligible driver is available right now");
        }
        return assign(order, best);
    }

    /**
     * The value a selection mode tries to make as small as possible:
     * distance to the restaurant for NEAREST, trip time in hours for FASTEST.
     */
    private static ToDoubleFunction<Driver> costFunction(Order order, String mode) {
        Location restaurant = order.getRestaurant().getLocation();
        if ("NEAREST".equals(mode)) {
            return d -> d.getLocation().distanceTo(restaurant);
        }
        if ("FASTEST".equals(mode)) {
            double toCustomer = restaurant.distanceTo(order.getDeliveryAddress().getLocation());
            return d -> (d.getLocation().distanceTo(restaurant) + toCustomer) / d.getSpeedKmh();
        }
        throw new IllegalArgumentException("Unknown selection mode: " + mode);
    }

    /** Finds an order that is still active and has no driver yet. */
    private Order findOrderWithoutDriver(String orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order not found: " + orderId));
        if (order.getStatus() == OrderStatus.CANCELLED || order.getStatus() == OrderStatus.DELIVERED) {
            throw new InvalidOrderStateException("Cannot assign a driver to a "
                    + order.getStatus() + " order");
        }
        if (order.getDriver() != null) {
            throw new InvalidOrderStateException("Order already has a driver");
        }
        return order;
    }

    /** Marks the driver busy, links it to the order, saves both and tells customer and driver. */
    private Order assign(Order order, Driver driver) {
        driver.setStatus(DriverStatus.BUSY);
        order.setDriver(driver);
        driverRepository.save(driver);
        orderRepository.save(order);
        notificationService.send(order.getCustomer().getId(), "Driver " + driver.getName()
                + " has been assigned to your order " + order.getId());
        notificationService.send(driver.getId(), "New delivery " + order.getId() + ": pick up at "
                + order.getRestaurant().getName() + ", deliver to " + order.getDeliveryAddress().getStreet());
        return order;
    }
}
