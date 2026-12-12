package com.shop.payment.service;

import com.shop.payment.dto.PaymentRequest;
import com.shop.payment.dto.PaymentResponse;
import com.shop.payment.event.PaymentEvent;
import com.shop.payment.model.Payment;
import com.shop.payment.repository.PaymentRepository;
import java.math.BigDecimal;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PaymentService {
    private final PaymentRepository payments;
    private final KafkaTemplate<String, PaymentEvent> kafka;
    private final BigDecimal failureThreshold;

    public PaymentService(PaymentRepository payments, KafkaTemplate<String, PaymentEvent> kafka,
                          @Value("${payment.failure-threshold:10000}") BigDecimal failureThreshold) {
        this.payments = payments; this.kafka = kafka; this.failureThreshold = failureThreshold;
    }

    @Transactional
    public PaymentResponse process(PaymentRequest request) {
        Optional<Payment> existingPayment = payments.findByIdempotencyKey(request.idempotencyKey());
        Payment payment;
        if (existingPayment.isPresent()) {
            payment = existingPayment.get();
        } else {
            String status = request.amount().compareTo(failureThreshold) > 0 ? "PAYMENT_FAILED" : "PAYMENT_COMPLETED";
            payment = payments.save(new Payment(request.orderNumber(), request.amount(), status, request.idempotencyKey()));
            kafka.send("paymentTopic", request.idempotencyKey(),
                    new PaymentEvent(payment.getPaymentId(), payment.getOrderNumber(), payment.getAmount(), payment.getStatus(),
                            payment.getIdempotencyKey()));
        }
        if (!payment.getOrderNumber().equals(request.orderNumber()) || payment.getAmount().compareTo(request.amount()) != 0) {
            throw new IllegalArgumentException("Idempotency key was already used with a different payment request");
        }
        PaymentResponse response = new PaymentResponse(payment.getPaymentId(), payment.getOrderNumber(), payment.getAmount(),
                payment.getStatus(), payment.getIdempotencyKey());
        return response;
    }
}
