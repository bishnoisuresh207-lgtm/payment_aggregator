package com.suresh.payment_aggregator.repository;

import java.time.LocalDate;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.suresh.payment_aggregator.entity.Channel;
import com.suresh.payment_aggregator.entity.ChannelBalance;

public interface ChannelBalanceRepository extends JpaRepository<ChannelBalance, Long> {
    Optional<ChannelBalance> findTopByChannelOrderByCreatedAtDesc(Channel channel);

    Optional<ChannelBalance> findByChannelAndBalanceDate(Channel channel, LocalDate date);
}
