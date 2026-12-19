package com.fooddelivery.service;

import com.fooddelivery.domain.MenuItem;
import com.fooddelivery.domain.Restaurant;
import com.fooddelivery.exception.ResourceNotFoundException;
import com.fooddelivery.repository.RestaurantRepository;

import java.util.ArrayList;
import java.util.List;

/**
 * Provides restaurant and menu browsing (US1.2 and US1.3).
 */
public class RestaurantService {

    private final RestaurantRepository restaurantRepository;

    /**
     * Creates the service with the objects it depends on.
     *
     * @param restaurantRepository the repository used to look up restaurants
     */
    public RestaurantService(RestaurantRepository restaurantRepository) {
        this.restaurantRepository = restaurantRepository;
    }

    /**
     * Lists restaurants that are currently open; closed ones are hidden.
     *
     * @return the open restaurants
     */
    public List<Restaurant> getOpenRestaurants() {
        List<Restaurant> result = new ArrayList<>();
        for (Restaurant restaurant : restaurantRepository.findAll()) {
            if (restaurant.isOpen()) {
                result.add(restaurant);
            }
        }
        return result;
    }

    /**
     * Lists the available menu items of a restaurant; unavailable items are hidden.
     *
     * @param restaurantId the restaurant id
     * @return the available menu items
     * @throws ResourceNotFoundException if the restaurant does not exist
     */
    public List<MenuItem> getAvailableMenu(String restaurantId) {
        Restaurant restaurant = findRestaurant(restaurantId);
        return restaurant.getAvailableMenuItems();
    }

    /**
     * Returns all restaurants, open or closed (manager screen).
     *
     * @return all restaurants, open or closed (manager screen)
     */
    public List<Restaurant> getAllRestaurants() {
        return restaurantRepository.findAll();
    }

    /**
     * Opens or closes a restaurant.
     *
     * @param restaurantId the restaurant id
     * @param open         {@code true} to open, {@code false} to close
     * @throws ResourceNotFoundException if the restaurant does not exist
     */
    public void setRestaurantOpen(String restaurantId, boolean open) {
        Restaurant restaurant = findRestaurant(restaurantId);
        restaurant.setOpen(open);
        restaurantRepository.save(restaurant);
    }

    /**
     * Marks a menu item as available or sold out.
     *
     * @param restaurantId the restaurant id
     * @param menuItemId   the menu item id
     * @param available    {@code true} if it can be ordered
     * @throws ResourceNotFoundException if the restaurant or the item does not exist
     */
    public void setMenuItemAvailable(String restaurantId, String menuItemId, boolean available) {
        Restaurant restaurant = findRestaurant(restaurantId);
        MenuItem item = restaurant.findMenuItem(menuItemId)
                .orElseThrow(() -> new ResourceNotFoundException("Menu item not found: " + menuItemId));
        item.setAvailable(available);
        restaurantRepository.save(restaurant);
    }

    private Restaurant findRestaurant(String restaurantId) {
        return restaurantRepository.findById(restaurantId)
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Restaurant not found: " + restaurantId));
    }
}
