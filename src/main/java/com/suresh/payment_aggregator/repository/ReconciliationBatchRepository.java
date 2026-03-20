package com.suresh.payment_aggregator.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.suresh.payment_aggregator.entity.Channel;
import com.suresh.payment_aggregator.entity.ReconciliationBatch;
import com.suresh.payment_aggregator.enums.ReconBatchStatus;

public interface ReconciliationBatchRepository extends JpaRepository<ReconciliationBatch, Long> {
        boolean existsByFileName(String fileName);

        boolean existsByFileNameAndBatchStatus(String fileName, ReconBatchStatus status);

        boolean existsByChannelAndSettlementDate(Channel channel, LocalDate settlementDate);

        boolean existsByChannelAndSettlementDateAndBatchStatus(Channel channel, LocalDate settlementDate,
                        ReconBatchStatus reconBatchStatus);

        List<ReconciliationBatch> findByBatchStatusOrderBySettlementDateDesc(ReconBatchStatus status);

        List<ReconciliationBatch> findBySettlementDateBetweenOrderBySettlementDateDesc(LocalDate start, LocalDate end);

        List<ReconciliationBatch> findByBatchStatusAndSettlementDateBetweenOrderBySettlementDateDesc(
                        ReconBatchStatus status, LocalDate start, LocalDate end);

        List<ReconciliationBatch> findByChannelAndSettlementDate(Channel channel, LocalDate settlementDate);
        
        
}
