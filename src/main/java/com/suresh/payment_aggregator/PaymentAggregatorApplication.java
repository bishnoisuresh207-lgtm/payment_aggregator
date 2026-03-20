package com.suresh.payment_aggregator;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class PaymentAggregatorApplication {

	public static void main(String[] args) {
		SpringApplication.run(PaymentAggregatorApplication.class, args);
	}

}
