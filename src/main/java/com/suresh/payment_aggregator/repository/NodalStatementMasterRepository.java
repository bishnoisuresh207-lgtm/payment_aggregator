package com.suresh.payment_aggregator.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.suresh.payment_aggregator.entity.Channel;
import com.suresh.payment_aggregator.entity.NodalStatementMaster;
import com.suresh.payment_aggregator.enums.SettlementState;

public interface NodalStatementMasterRepository extends JpaRepository<NodalStatementMaster, Long> {
    List<NodalStatementMaster> findBySettlementState(SettlementState state);

    List<NodalStatementMaster> findBySettlementStateInOrderByNodalDateDesc(List<SettlementState> states);

    Optional<NodalStatementMaster> findByTxnRefNumber(String txnRefNumber);

    List<NodalStatementMaster> findByChannelAndNodalDate(Channel channel, LocalDate nodalDate);

}
