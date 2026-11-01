package com.prototypes.outboxpattern.orders.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Table(name = "orders")
@NoArgsConstructor
@Data
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private int orderId;
    private String customerId;
    private String productId;
    private String productName;
    private String orderDate;
    private String orderStatus;
    private String shippingAddress;
    private double orderPrice;
    private int orderQuantity;


    private Order(Builder builder) {
        setOrderId(builder.orderId);
        setCustomerId(builder.customerId);
        setProductId(builder.productId);
        setOrderDate(builder.orderDate);
        setOrderStatus(builder.orderStatus);
        setShippingAddress(builder.shippingAddress);
        setOrderPrice(builder.orderPrice);
        setOrderQuantity(builder.orderQuantity);
        setProductName(builder.productName);
    }

    public static Builder builder() {
        return new Builder();
    }

    public static class Builder {
        private int orderId;
        private String customerId;
        private String productId;
        private String orderDate;
        private String orderStatus;
        private String shippingAddress;
        private double orderPrice;
        private int orderQuantity;
        private String productName;

        public Builder() {
        }

        public Builder orderId(int val) {
            orderId = val;
            return this;
        }

        public Builder customerId(String val) {
            customerId = val;
            return this;
        }

        public Builder productId(String val) {
            productId = val;
            return this;
        }

        public Builder orderDate(String val) {
            orderDate = val;
            return this;
        }

        public Builder orderStatus(String val) {
            orderStatus = val;
            return this;
        }

        public Builder shippingAddress(String val) {
            shippingAddress = val;
            return this;
        }

        public Builder orderPrice(double val) {
            orderPrice = val;
            return this;
        }

        public Builder orderQuantity(int val) {
            orderQuantity = val;
            return this;
        }

        public Order build() {
            return new Order(this);
        }

        public Builder productName(String productName) {
            this.productName = productName;
            return this;
        }
    }
}
