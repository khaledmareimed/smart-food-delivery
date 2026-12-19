package com.fooddelivery.repository;

import com.fooddelivery.domain.Driver;

import java.util.List;
import java.util.Optional;

/** Stores and finds drivers. */
public interface DriverRepository {

    /**
     * Inserts the driver or replaces the stored copy.
     *
     * @param driver the driver to save
     */
    void save(Driver driver);

    /**
     * @param id the driver id
     * @return the driver, or empty if there is none with this id
     */
    Optional<Driver> findById(String id);

    /** @return all drivers */
    List<Driver> findAll();
}
