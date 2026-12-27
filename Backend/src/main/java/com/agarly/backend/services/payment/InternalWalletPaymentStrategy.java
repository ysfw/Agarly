package com.agarly.backend.services.payment;

import com.agarly.backend.models.User;
import com.agarly.backend.repos.UserRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
public class InternalWalletPaymentStrategy implements PaymentStrategy {

    @Autowired
    private UserRepository userRepository;

    @Override
    public PaymentResult initiatePayment(PaymentContext context) {
        User user = context.getUser();
        if (context.getAmount() <= 0) {
            return PaymentResult.builder()
                    .providerName(getProviderName())
                    .success(false)
                    .errorMessage("Payment amount must be greater than zero.")
                    .build();
        }
        BigDecimal amount = BigDecimal.valueOf(context.getAmount());

        int updated = userRepository.deductWalletBalance(user.getId(), amount);
        if (updated == 0) {
            return PaymentResult.builder()
                    .providerName(getProviderName())
                    .success(false)
                    .errorMessage("Insufficient wallet balance.")
                    .build();
        }

        return PaymentResult.builder()
                .providerName(getProviderName())
                .success(true)
                .orderId("WALLET-" + System.currentTimeMillis())
                .build();
    }

    @Override
    public String getProviderName() {
        return "INTERNAL_WALLET";
    }
}
