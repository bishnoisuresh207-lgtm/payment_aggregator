package com.suresh.payment_aggregator.controller;

import java.io.IOException;
import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

import com.suresh.payment_aggregator.dto.SettlementDecisionDTO;
import com.suresh.payment_aggregator.entity.Channel;
import com.suresh.payment_aggregator.entity.NodalStatementMaster;
import com.suresh.payment_aggregator.entity.ReconciliationBatch;
import com.suresh.payment_aggregator.enums.ReconBatchStatus;
import com.suresh.payment_aggregator.enums.SettlementState;
import com.suresh.payment_aggregator.repository.ChannelRepository;
import com.suresh.payment_aggregator.repository.NodalStatementMasterRepository;
import com.suresh.payment_aggregator.repository.ReconciliationBatchRepository;
import com.suresh.payment_aggregator.service.ReconciliationService;

@Controller
public class ReconciliationController {
    @Autowired
    private ReconciliationBatchRepository batchRepository;
    @Autowired
    private NodalStatementMasterRepository nodalStatementMasterRepository;
    @Autowired
    private ReconciliationService reconciliationService;
    @Autowired
    private ChannelRepository channelRepository;

    @GetMapping("/admin/recon/uploadRecon")
    public String uploadRecon(Model model) {
        List<Channel> channels = channelRepository.findAll();
        model.addAttribute("channels", channels);
        return "admin/recon/upload-ReconFile";
    }

    @PostMapping("/admin/recon/uploadRecon")
    public String uploadRecon(@RequestParam("file") MultipartFile file, @ModelAttribute ReconciliationBatch reconBatch)
            throws IOException {
        reconciliationService.uploadReconciliationData(file, reconBatch);
        return "redirect:/admin/recon/uploadRecon";
    }

    @GetMapping("/admin/recon/uploadNodalStatement")
    public String uploadNodal(Model model) {
        List<Channel> channels = channelRepository.findAll();
        model.addAttribute("channels", channels);
        return "admin/recon/upload-nodalStatement";
    }

    @PostMapping("/admin/recon/uploadNodalStatement")
    public String uploadNodal(@ModelAttribute NodalStatementMaster statement,
            @RequestParam(name = "file") MultipartFile file) {
        reconciliationService.uploadNodalSatement(file, statement);
        return "redirect:/admin/recon/uploadNodalStatement";
    }

    @GetMapping("/admin/recon/matching")
    public String recon(Model model) {
        List<ReconciliationBatch> batches = batchRepository
                .findByBatchStatusOrderBySettlementDateDesc(ReconBatchStatus.COMPLETED);
        List<NodalStatementMaster> statement = nodalStatementMasterRepository
                .findBySettlementStateInOrderByNodalDateDesc(List.of(
                        SettlementState.UNSETTLED,
                        SettlementState.FAILED));
        model.addAttribute("batches", batches);
        model.addAttribute("statement", statement);
        return "admin/recon/recon-match";
    }

    @PostMapping("/admin/recon/matching")
    public String reconed(@RequestParam(value = "reconBatch") Long batch,
            @RequestParam(value = "statement") Long statement) {
        reconciliationService.processReconciliationBatch(batch, statement);
        return "redirect:/admin/recon/matching";
    }

    @GetMapping("/admin/recon/batches")
    public String reconList(Model model) {
        List<SettlementDecisionDTO> batch = reconciliationService.findUnSettledBatch();
        model.addAttribute("batch", batch);
        return "admin/recon/reconBatch-list";
    }

    @GetMapping("/admin/recon/batchAprove")
    public String aprove(@RequestParam Long id) {
        reconciliationService.settleBatch(id);
        return "redirect:/admin/recon/batches";
    }

    @GetMapping("/admin/recon/batchReject")
    public String reject(Long id) {
        reconciliationService.rejectForSettle(id);
        return "redirect:/admin/recon/batches";
    }

    @GetMapping("/admin/recon/batchDetails")
    public String viewDetail(Long id) {

        return "";
    }
}
