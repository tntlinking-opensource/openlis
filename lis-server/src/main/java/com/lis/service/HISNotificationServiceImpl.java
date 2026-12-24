package com.lis.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;

@Service
@Slf4j
public class HISNotificationServiceImpl implements HISNotificationService {

    @Autowired
    private InterfaceManagementService interfaceManagementService;

    @Override
    public void notifySampleStatus(Integer brxxId, int newStatus) {
        int sqdzt;
        if (newStatus == 1) {
            sqdzt = 1;
        } else if (newStatus == 2) {
            sqdzt = 2;
        } else if (newStatus == 3) {
            sqdzt = 3;
        } else {
            log.info("[HIS通知-样本状态] 跳过未配置状态: brxxId={}, newStatus={}", brxxId, newStatus);
            return;
        }
        Runnable callback = () -> {
            try {
                interfaceManagementService.notifySampleOrderStatus(brxxId, sqdzt);
            } catch (Exception e) {
                log.error("[HIS通知-样本状态] 回写失败: brxxId={}, sqdzt={}", brxxId, sqdzt, e);
            }
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    runAsync(callback);
                }
            });
        } else {
            runAsync(callback);
        }
    }

    private void runAsync(Runnable callback) {
        CompletableFuture.runAsync(callback).exceptionally(e -> {
            log.error("[HIS通知-样本状态] 异步回写异常", e);
            return null;
        });
    }

    @Override
    public void notifyCriticalValue(Integer brxxId, List<Map<String, Object>> criticalItems) {
        log.info("[HIS通知-危急值] brxxId={}, itemCount={}",
                brxxId, criticalItems != null ? criticalItems.size() : 0);
    }
}
