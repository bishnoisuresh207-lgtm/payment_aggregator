package com.suresh.payment_aggregator.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.suresh.payment_aggregator.entity.Channel;

public interface ChannelRepository extends JpaRepository<Channel, Long> {
    
}
