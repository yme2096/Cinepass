package com.cinepass.booking.client;
import com.cinepass.payment.repository.PaymentRepository;
import com.cinepass.payment.entity.Payment;
import org.springframework.stereotype.Component;
@Component
public class PaymentClient {
    private final PaymentRepository repo;
    public PaymentClient(PaymentRepository repo){this.repo=repo;}
    public record PaymentResponse(Long id,String status){}
    public PaymentResponse makePayment(Long booking,Long user,Double amount,String method){
        Payment p=new Payment();
        p.setBookingId(booking);
        p.setUserId(user);
        p.setAmount(amount);
        p.setPaymentMethod(method);
        p.setStatus("SUCCESS");
        return new PaymentResponse(repo.save(p).getId(), p.getStatus());
    }
}
