package com.ecommerce.orderprocessing.dto;

import java.math.BigDecimal;
import java.util.List;
import javax.validation.Valid;
import javax.validation.constraints.Email;
import javax.validation.constraints.Min;
import javax.validation.constraints.NotBlank;
import javax.validation.constraints.NotEmpty;
import javax.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class CreateOrderRequest {

    @Valid
    @NotNull
    private CustomerRequest customer;

    @Valid
    @NotEmpty
    private List<OrderItemRequest> items;

    public CreateOrderRequest(CustomerRequest customer, List<OrderItemRequest> items) {
        this.customer = customer;
        this.items = items;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class CustomerRequest {

        @NotBlank
        private String name;

        @Email
        @NotBlank
        private String email;

        public CustomerRequest(String name, String email) {
            this.name = name;
            this.email = email;
        }
    }

    @Getter
    @Setter
    @NoArgsConstructor
    public static class OrderItemRequest {

        @NotBlank
        private String productId;

        @NotBlank
        private String productName;

        @NotNull
        @Min(1)
        private Integer quantity;

        @NotNull
        private BigDecimal unitPrice;

        public OrderItemRequest(String productId, String productName, Integer quantity, BigDecimal unitPrice) {
            this.productId = productId;
            this.productName = productName;
            this.quantity = quantity;
            this.unitPrice = unitPrice;
        }
    }
}
