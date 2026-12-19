package com.fooddelivery.domain;

import java.util.Objects;

/**
 * A delivery driver.
 */
public class Driver {

    private final String id;
    private final String name;
    private Location location;
    private final double speedKmh;
    private DriverStatus status;

    /**
     * Creates an available driver.
     *
     * @param id       unique identifier
     * @param name     display name
     * @param location where the driver is now
     * @param speedKmh average speed in km/h
     */
    public Driver(String id, String name, Location location, double speedKmh) {
        if (id == null || id.trim().isEmpty() || name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("Driver id and name must not be blank");
        }
        if (location == null) {
            throw new IllegalArgumentException("Driver location must not be null");
        }
        if (speedKmh <= 0) {
            throw new IllegalArgumentException("Speed must be positive");
        }
        this.id = id;
        this.name = name;
        this.location = location;
        this.speedKmh = speedKmh;
        this.status = DriverStatus.AVAILABLE;
    }

    /**
     * Returns the unique identifier.
     *
     * @return the unique identifier
     */
    public String getId() {
        return id;
    }

    /**
     * Returns the display name.
     *
     * @return the display name
     */
    public String getName() {
        return name;
    }

    /**
     * Returns the driver's current location.
     *
     * @return where the driver is now
     */
    public Location getLocation() {
        return location;
    }

    /**
     * Sets the location.
     *
     * @param location the driver's new position
     */
    public void setLocation(Location location) {
        this.location = location;
    }

    /**
     * Returns the average speed in km/h, used to pick the fastest driver.
     *
     * @return the average speed in km/h, used to pick the fastest driver
     */
    public double getSpeedKmh() {
        return speedKmh;
    }

    /**
     * Returns whether the driver is available or busy.
     *
     * @return available or busy
     */
    public DriverStatus getStatus() {
        return status;
    }

    /**
     * Sets the status.
     *
     * @param status available or busy
     */
    public void setStatus(DriverStatus status) {
        this.status = status;
    }

    /**
     * Returns the vehicle type shown in the GUI and stored in the database.
     *
     * @return the vehicle type shown in the GUI and stored in the database
     */
    public String getType() {
        return "STANDARD";
    }

    /**
     * Returns how far this driver can go in one trip (0 means no limit).
     *
     * @return how far this driver can go in one trip, 0 = no limit
     */
    public double getMaxDistanceKm() {
        return 0;
    }

    /**
     * Checks the vehicle rules for this order. A plain driver can deliver anything;
     * the vehicle subclasses override this.
     *
     * @param order the order to deliver
     * @return {@code true} if this driver's vehicle can take the order
     */
    public boolean canDeliver(Order order) {
        return true;
    }

    /**
     * Distance from the restaurant to the customer.
     *
     * @param order the order
     * @return the distance in km
     */
    protected double deliveryDistance(Order order) {
        return order.getRestaurant().getLocation().distanceTo(order.getDeliveryAddress().getLocation());
    }

    /**
     * Returns {@code true} if the driver can take a new order.
     *
     * @return {@code true} if the driver can take a new order
     */
    public boolean isAvailable() {
        return status == DriverStatus.AVAILABLE;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Driver)) {
            return false;
        }
        return id.equals(((Driver) o).id);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id);
    }

    @Override
    public String toString() {
        return name + " (" + id + ")";
    }
}
