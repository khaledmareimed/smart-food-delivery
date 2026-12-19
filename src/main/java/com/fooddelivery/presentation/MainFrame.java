package com.fooddelivery.presentation;

import com.fooddelivery.domain.Role;
import com.fooddelivery.domain.User;
import com.fooddelivery.service.AuthService;
import com.fooddelivery.service.DriverService;
import com.fooddelivery.service.NotificationService;
import com.fooddelivery.service.OrderService;
import com.fooddelivery.service.PaymentService;
import com.fooddelivery.service.RestaurantService;

import javax.swing.JFrame;
import javax.swing.JPanel;
import java.awt.CardLayout;

/**
 * Main window. Switches between the login screen and the customer / manager screens.
 *
 * @serial exclude
 */
public class MainFrame extends JFrame {

    private static final long serialVersionUID = 1L;

    /** Name of the login card in the card layout. */
    private static final String LOGIN_CARD = "login";

    // services are not serialized: the frame is never written to a stream
    transient AuthService authService;
    transient RestaurantService restaurantService;
    transient OrderService orderService;
    transient DriverService driverService;
    transient NotificationService notificationService;
    transient PaymentService paymentService;

    private final CardLayout cards = new CardLayout();
    private final JPanel root = new JPanel(cards);

    /**
     * Creates the main window and shows the login screen.
     *
     * @param authService         checks user names and passwords
     * @param restaurantService   restaurants and menus
     * @param orderService        placing and tracking orders
     * @param driverService       drivers and driver assignment
     * @param notificationService messages shown to each user
     * @param paymentService      cash payments
     */
    public MainFrame(AuthService authService, RestaurantService restaurantService,
                     OrderService orderService, DriverService driverService,
                     NotificationService notificationService, PaymentService paymentService) {
        super("Smart Food Delivery");
        this.authService = authService;
        this.restaurantService = restaurantService;
        this.orderService = orderService;
        this.driverService = driverService;
        this.notificationService = notificationService;
        this.paymentService = paymentService;

        setDefaultCloseOperation(javax.swing.WindowConstants.EXIT_ON_CLOSE);
        setSize(1280, 800);
        setMinimumSize(new java.awt.Dimension(1100, 700));
        setLocationRelativeTo(null);
        root.add(new LoginPanel(this), LOGIN_CARD);
        root.setBackground(Theme.BACKGROUND);
        setContentPane(root);
        cards.show(root, LOGIN_CARD);
    }

    /** Sets up the FlatLaf look and colors. Call before creating any window. */
    public static void installTheme() {
        Theme.install();
    }

    void loggedIn(User user) {
        JPanel panel;
        if (user.getRole() == Role.MANAGER) {
            panel = new ManagerPanel(this, user);
        } else if (user.getRole() == Role.DRIVER) {
            panel = new DriverPanel(this, user);
        } else {
            panel = new CustomerPanel(this, user);
        }
        root.add(panel, "home");
        cards.show(root, "home");
        setTitle("Smart Food Delivery - " + user.getUsername() + " (" + Theme.nice(user.getRole()) + ")");
    }

    void logout() {
        for (java.awt.Component c : root.getComponents()) {
            if (c instanceof DriverPanel) {
                ((DriverPanel) c).stopTimer();
            }
        }
        root.removeAll();
        root.add(new LoginPanel(this), LOGIN_CARD);
        cards.show(root, LOGIN_CARD);
        setTitle("Smart Food Delivery");
        root.revalidate();
        root.repaint();
    }
}
