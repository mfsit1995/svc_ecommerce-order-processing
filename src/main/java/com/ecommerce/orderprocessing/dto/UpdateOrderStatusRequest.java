package com.ecommerce.orderprocessing.dto;

import com.ecommerce.orderprocessing.entity.OrderStatus;
import javax.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class UpdateOrderStatusRequest {

    @NotNull
    private OrderStatus status;

    public UpdateOrderStatusRequest(OrderStatus status) {
        this.status = status;
    }
}
