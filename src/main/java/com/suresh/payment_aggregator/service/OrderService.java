package com.suresh.payment_aggregator.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.suresh.payment_aggregator.dto.OrderCreateRequestDTO;
import com.suresh.payment_aggregator.dto.OrderCreateResponseDTO;
import com.suresh.payment_aggregator.dto.OrderListDTO;
import com.suresh.payment_aggregator.entity.Customer;
import com.suresh.payment_aggregator.entity.Merchant;
import com.suresh.payment_aggregator.entity.Order;
import com.suresh.payment_aggregator.enums.OrderStatus;
import com.suresh.payment_aggregator.exception.BusinessException;
import com.suresh.payment_aggregator.exception.ErrorCode;
import com.suresh.payment_aggregator.repository.CustomerRepository;
import com.suresh.payment_aggregator.repository.OrderRepository;

@Service
public class OrderService {
    @Autowired
    MerchantService merchantService;
    @Autowired
    private CustomerRepository customerRepository;
    @Autowired
    private OrderRepository orderRepository;

    public OrderCreateResponseDTO createOrder(OrderCreateRequestDTO order) {
        Merchant merchant = merchantService.getCurrentMerchant();
        Customer customer = customerRepository.findByMerchantAndEmailAndMobile(merchant, order.getCustomer().getEmail(),
                order.getCustomer().getMobile()).orElse(null);
        if (customer == null) {
            customer = new Customer();
            customer.setMerchant(merchant);
            customer.setEmail(order.getCustomer().getEmail());
            customer.setMobile(order.getCustomer().getMobile());
            customer.setName(order.getCustomer().getName());
            customer = customerRepository.save(customer);
        }
        Order ordered = orderRepository.findByMerchantAndOrderRef(merchant, order.getOrderRef()).orElse(null);
        if (ordered != null && ordered.getStatus() != null) {
            if (ordered.getStatus() == OrderStatus.INITIATED)
                throw new BusinessException(ErrorCode.PAYMENT_IN_PROGRESS, "Payment already in progress.");
            if (ordered.getStatus() == OrderStatus.PAID)
                throw new BusinessException(ErrorCode.ORDER_PAID, "Payment already completed");
        }
        if (ordered == null) {
            ordered = new Order();
            ordered.setMerchant(merchant);
            ordered.setCustomer(customer);
            ordered.setOrderRef(order.getOrderRef());
            ordered.setAmount(order.getAmount());
        }
        ordered.setStatus(OrderStatus.CREATED);
        ordered.setOrderToken(UUID.randomUUID().toString());
        ordered = orderRepository.save(ordered);

        return new OrderCreateResponseDTO(ordered.getOrderToken(), ordered.getAmount(), ordered.getStatus());
    }

    // Order list
    public List<OrderListDTO> findOrder(LocalDate date, OrderStatus status) {
        List<OrderListDTO> orderListDTO = new ArrayList<>();
        LocalDateTime start = date.atStartOfDay();
        LocalDateTime end = date.plusDays(1).atStartOfDay();
        List<Order> list = new ArrayList<>();
        if (status != null)
            list = orderRepository.findByStatusAndCreatedAtBetweenOrderByCreatedAtDesc(status, start, end);
        else
            list = orderRepository.findByCreatedAtBetweenOrderByCreatedAtDesc(start, end);
        for (Order o : list) {
            OrderListDTO order = new OrderListDTO();
            Customer customer = o.getCustomer();
            order.setOrderId(o.getOrderId());
            order.setOrderRef(o.getOrderRef());
            order.setMerchantName(o.getMerchant().getOnboarding().getBusinessName());
            order.setCustomerName(customer.getName());
            order.setCustomerEmail(customer.getEmail());
            order.setStatus(o.getStatus());
            order.setAmount(o.getAmount());
            order.setCreatedAt(o.getCreatedAt());
            orderListDTO.add(order);
        }
        return orderListDTO;
    }

}
