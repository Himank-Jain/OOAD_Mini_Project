package com.quickcommerce;

import java.util.List;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import com.quickcommerce.facade.ProductManagementFacade;
import com.quickcommerce.factory.CartFactory;
import com.quickcommerce.factory.CartItemFactory;
import com.quickcommerce.factory.OrderFactory;
import com.quickcommerce.model.Cart;
import com.quickcommerce.model.Customer;
import com.quickcommerce.model.Order;
import com.quickcommerce.model.Payment;
import com.quickcommerce.model.Product;
import com.quickcommerce.model.Vendor;
import com.quickcommerce.payment.handler.PaymentProcessingChain;
import com.quickcommerce.role.RoleBehaviorFactory;
import com.quickcommerce.service.ProductService;
import com.quickcommerce.service.UserService;

public class PatternIntegrationTest {

    @Test
    public void testFactoryAndOrderCreation() {
        Customer c = new Customer("Test User", "u@example.com", "pass", "Some Address");
        Product p = new Product("Test Milk", "Dairy", 50.0, 10);

        Cart cart = CartFactory.createCartFor(c);
        cart.addItem(CartItemFactory.of(p, 2).getProduct(), 2); // reuse existing API

        Order order = OrderFactory.createOrderFromCart(c, cart);
        Assertions.assertFalse(order.getOrderItems().isEmpty(), "Order should have items");
        Assertions.assertTrue(order.getTotalAmount() > 0, "Order total should be > 0");
    }

    @Test
    public void testFacadeAddsProductAndApprovesVendor() {
        ProductService ps = new ProductService();
        UserService us = new UserService();
        ProductManagementFacade facade = new ProductManagementFacade(ps, us);

        Vendor v = new Vendor("Vendor One", "v@example.com", "pwd", "StoreName");
        Product p = new Product("Bread", "Bakery", 30.0, 20);

        facade.addProduct(p, v);
        // productService should now contain the product
        List<Product> all = ps.getAllProducts();
        Assertions.assertTrue(all.stream().anyMatch(x -> x.getName().equals("Bread")));

        facade.approveVendor(v);
        Assertions.assertTrue(us.getUsersByRole("Vendor").stream().anyMatch(u -> u.getName().equals("Vendor One")));
    }

    @Test
    public void testRoleBehaviorFactory() {
        Customer c = new Customer("C1", "c1@example.com", "p", "Addr");
        // obtain behavior and invoke methods (no exception expected)
        RoleBehaviorFactory.forUser(c).onLogin(c);
        RoleBehaviorFactory.forUser(c).onLogout(c);
        // vendor
        Vendor v = new Vendor("V1", "v1@example.com", "p", "Store");
        RoleBehaviorFactory.forUser(v).onLogin(v);
        RoleBehaviorFactory.forUser(v).onLogout(v);
    }

    @Test
    public void testPaymentProcessingChain() {
        Payment payment = new Payment(100.0, com.quickcommerce.enums.PaymentMethod.UPI);
        PaymentProcessingChain.process(payment);
        Assertions.assertEquals(com.quickcommerce.enums.PaymentStatus.SUCCESS, payment.getPaymentStatus());
    }
}
