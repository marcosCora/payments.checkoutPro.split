package merketplace.payments.checkoutPro.split.entity;

import lombok.Data;

import java.math.BigDecimal;

@Data
public class DataPayment {
    private Long idUser;
    private BigDecimal amount;
    private BigDecimal commission;
}


