package com.lis.controller;

import com.lis.annotation.OperationLog;
import com.lis.service.InterfaceManagementService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/interface")
@Slf4j
public class InterfaceManagementController {

    @Autowired
    private InterfaceManagementService interfaceManagementService;

    @GetMapping("/datasources")
    public ResponseEntity<Map<String, Object>> listDataSources(
            @RequestParam(required = false, defaultValue = "") String keyword,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer pageSize) {
        return ResponseEntity.ok(interfaceManagementService.listDataSources(keyword, page, pageSize));
    }

    @PostMapping("/datasources/save")
    @OperationLog(value = "保存接口数据源", module = "接口管理")
    public ResponseEntity<Map<String, Object>> saveDataSource(@RequestBody Map<String, Object> data) {
        return execute(() -> interfaceManagementService.saveDataSource(data));
    }

    @DeleteMapping("/datasources/{id}")
    @OperationLog(value = "删除接口数据源", module = "接口管理")
    public ResponseEntity<Map<String, Object>> deleteDataSource(@PathVariable Long id) {
        return execute(() -> {
            interfaceManagementService.deleteDataSource(id);
            return success("删除成功");
        });
    }

    @PostMapping("/datasources/{id}/test")
    public ResponseEntity<Map<String, Object>> testDataSource(@PathVariable Long id) {
        return execute(() -> interfaceManagementService.testDataSource(id));
    }

    @PostMapping("/datasources/test")
    public ResponseEntity<Map<String, Object>> testDataSource(@RequestBody Map<String, Object> data) {
        return execute(() -> interfaceManagementService.testDataSource(data));
    }

    @GetMapping("/combos/search")
    public ResponseEntity<Map<String, Object>> searchCombos(
            @RequestParam(required = false) Long sourceId,
            @RequestParam(required = false, defaultValue = "") String keyword) {
        try {
            Map<String, Object> response = success("查询成功");
            response.put("list", interfaceManagementService.searchHisCombos(sourceId, keyword));
            return ResponseEntity.ok(response);
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.ok(failure(e.getMessage()));
        } catch (Exception e) {
            log.error("查询 HIS 组合项目失败", e);
            return ResponseEntity.ok(failure("查询 HIS 组合项目失败：" + e.getMessage()));
        }
    }

    @GetMapping("/mirror/{type}")
    public ResponseEntity<Map<String, Object>> listMirrorData(
            @PathVariable String type,
            @RequestParam(required = false) Long sourceId,
            @RequestParam(required = false, defaultValue = "") String keyword,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer pageSize) {
        return ResponseEntity.ok(interfaceManagementService.listMirrorData(
                type, sourceId, keyword, startTime, endTime, page, pageSize));
    }

    @GetMapping("/candidates/{type}")
    public ResponseEntity<Map<String, Object>> listHisCandidates(
            @PathVariable String type,
            @RequestParam(required = false) Long sourceId,
            @RequestParam(required = false, defaultValue = "") String keyword,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer pageSize) {
        try {
            return ResponseEntity.ok(interfaceManagementService.listHisCandidates(
                    type, sourceId, keyword, startTime, endTime, page, pageSize));
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.ok(failure(e.getMessage()));
        } catch (Exception e) {
            log.error("查询 HIS 同步候选数据失败", e);
            return ResponseEntity.ok(failure("查询 HIS 同步候选数据失败：" + e.getMessage()));
        }
    }

    @PostMapping("/mirror/{type}/sync")
    @OperationLog(value = "手动同步接口数据", module = "接口管理")
    public ResponseEntity<Map<String, Object>> syncMirrorData(
            @PathVariable String type,
            @RequestBody Map<String, Object> data) {
        return execute(() -> interfaceManagementService.syncSelectedCandidates(type, data));
    }

    @PostMapping("/mirror/{type}/save")
    @OperationLog(value = "保存接口镜像数据", module = "接口管理")
    public ResponseEntity<Map<String, Object>> saveMirrorData(
            @PathVariable String type,
            @RequestBody Map<String, Object> data) {
        return execute(() -> interfaceManagementService.saveMirrorData(type, data));
    }

    @DeleteMapping("/mirror/{type}/{id}")
    @OperationLog(value = "删除接口镜像数据", module = "接口管理")
    public ResponseEntity<Map<String, Object>> deleteMirrorData(
            @PathVariable String type,
            @PathVariable Long id) {
        return execute(() -> {
            interfaceManagementService.deleteMirrorData(type, id);
            return success("删除成功");
        });
    }

    @GetMapping("/tasks")
    public ResponseEntity<Map<String, Object>> listTasks(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer pageSize) {
        return ResponseEntity.ok(interfaceManagementService.listTasks(page, pageSize));
    }

    @PostMapping("/tasks/save")
    @OperationLog(value = "保存接口定时任务", module = "接口管理")
    public ResponseEntity<Map<String, Object>> saveTask(@RequestBody Map<String, Object> data) {
        return execute(() -> interfaceManagementService.saveTask(data));
    }

    @PostMapping("/tasks/{id}/toggle")
    @OperationLog(value = "启停接口定时任务", module = "接口管理")
    public ResponseEntity<Map<String, Object>> toggleTask(@PathVariable Long id,
                                                           @RequestParam boolean enabled) {
        return execute(() -> interfaceManagementService.toggleTask(id, enabled));
    }

    @PostMapping("/tasks/{id}/run")
    @OperationLog(value = "手动执行接口任务", module = "接口管理")
    public ResponseEntity<Map<String, Object>> runTask(@PathVariable Long id) {
        return execute(() -> interfaceManagementService.runTask(id, "MANUAL"));
    }

    @DeleteMapping("/tasks/{id}")
    @OperationLog(value = "删除接口定时任务", module = "接口管理")
    public ResponseEntity<Map<String, Object>> deleteTask(@PathVariable Long id) {
        return execute(() -> {
            interfaceManagementService.deleteTask(id);
            return success("删除成功");
        });
    }

    @GetMapping("/sync-configs")
    public ResponseEntity<Map<String, Object>> listSyncConfigs(
            @RequestParam(required = false) Long sourceId,
            @RequestParam(required = false) String syncType,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer pageSize) {
        return ResponseEntity.ok(interfaceManagementService.listSyncConfigs(sourceId, syncType, page, pageSize));
    }

    @PostMapping("/sync-configs/save")
    @OperationLog(value = "保存接口同步参数", module = "接口管理")
    public ResponseEntity<Map<String, Object>> saveSyncConfig(@RequestBody Map<String, Object> data) {
        return execute(() -> interfaceManagementService.saveSyncConfig(data));
    }

    @GetMapping("/order-retries")
    public ResponseEntity<Map<String, Object>> listOrderRetries(
            @RequestParam(required = false) Long sourceId,
            @RequestParam(required = false) String syncType,
            @RequestParam(required = false) String status,
            @RequestParam(required = false, defaultValue = "false") boolean excludeChargeErrors,
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer pageSize) {
        return ResponseEntity.ok(interfaceManagementService.listOrderRetries(
                sourceId, syncType, status, excludeChargeErrors, startTime, endTime, page, pageSize));
    }

    @PostMapping("/order-retries/{id}/retry")
    @OperationLog(value = "重试完整接口申请单", module = "接口管理")
    public ResponseEntity<Map<String, Object>> retryOrder(@PathVariable Long id) {
        return execute(() -> interfaceManagementService.retryOrderNow(id));
    }

    @PostMapping("/order-retries/{id}/ignore")
    @OperationLog(value = "忽略接口申请单失败记录", module = "接口管理")
    public ResponseEntity<Map<String, Object>> ignoreOrderRetry(@PathVariable Long id) {
        return execute(() -> interfaceManagementService.ignoreOrderRetry(id));
    }

    @GetMapping("/logs/tasks")
    public ResponseEntity<Map<String, Object>> listTaskLogs(
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String syncType,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer pageSize) {
        return ResponseEntity.ok(interfaceManagementService.listTaskLogs(
                startTime, endTime, status, syncType, page, pageSize));
    }

    @GetMapping("/logs/sync")
    public ResponseEntity<Map<String, Object>> listSyncLogs(
            @RequestParam(required = false) String startTime,
            @RequestParam(required = false) String endTime,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String syncType,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer pageSize) {
        return ResponseEntity.ok(interfaceManagementService.listSyncLogs(
                startTime, endTime, status, syncType, keyword, page, pageSize));
    }

    private ResponseEntity<Map<String, Object>> execute(Operation operation) {
        try {
            return ResponseEntity.ok(operation.run());
        } catch (IllegalArgumentException | IllegalStateException e) {
            return ResponseEntity.ok(failure(e.getMessage()));
        } catch (Exception e) {
            log.error("接口管理操作失败", e);
            return ResponseEntity.ok(failure("操作失败：" + e.getMessage()));
        }
    }

    private Map<String, Object> success(String message) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", true);
        result.put("message", message);
        return result;
    }

    private Map<String, Object> failure(String message) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", false);
        result.put("message", message);
        return result;
    }

    @FunctionalInterface
    private interface Operation {
        Map<String, Object> run();
    }
}
