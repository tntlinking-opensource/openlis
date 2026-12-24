package com.lis.controller;

import com.lis.service.ReportTemplateService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import com.lis.annotation.OperationLog;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/report-template")
@Slf4j
public class ReportTemplateController {

    @Autowired
    private ReportTemplateService reportTemplateService;

    @GetMapping("/list")
    public ResponseEntity<List<Map<String, Object>>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String bgbh,
            @RequestParam(required = false) String bgmc,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) Boolean includeInactive) {
        return ResponseEntity.ok(reportTemplateService.listTemplates(
            keyword, bgbh, bgmc, category, Boolean.TRUE.equals(includeInactive)));
    }

    @GetMapping("/fields")
    public ResponseEntity<List<Map<String, Object>>> fields() {
        return ResponseEntity.ok(List.of(
            field("patientName", "患者姓名", "报告单患者基本信息", "patient"),
            field("patientNo", "患者编号", "报告单患者基本信息", "patient"),
            field("gender", "性别", "报告单患者基本信息", "patient"),
            field("age", "年龄", "报告单患者基本信息", "patient"),
            field("patientType", "患者类型", "门诊、住院、体检等", "patient"),
            field("department", "就诊科室", "报告单患者基本信息", "patient"),
            field("bedNo", "床号", "报告单患者基本信息", "patient"),
            field("reportNo", "报告单号", "报告单基本信息", "report"),
            field("applicationNo", "申请单号", "报告单申请信息", "report"),
            field("orderItemNo", "申请明细号", "报告单申请信息", "report"),
            field("comboCode", "组合项目代码", "医嘱组合项目代码", "report"),
            field("comboName", "组合项目名称", "医嘱组合项目名称", "report"),
            field("barcode", "条码号", "样本条码号", "report"),
            field("sampleNo", "样本号", "检验样本号", "report"),
            field("projectName", "检验项目", "报告单检验项目名称", "report"),
            field("instrumentName", "仪器名称", "产生报告的检验仪器", "report"),
            field("specimen", "标本种类", "样本类型", "report"),
            field("testNo", "检验流水号", "报告单检验流水号", "report"),
            field("medicalRecordNo", "病历号/就诊号", "当前取 bgxt_brxx.brbh，门急诊或住院场景可能对应就诊号、住院号", "report"),
            field("ward", "病区", "患者所在病区", "report"),
            field("diagnosis", "临床诊断", "来源：检验登记临床诊断 bgxt_brxx.lczd", "report"),
            field("remarks", "备注", "来源：常规检验列表备注 bgxt_brxx.bz", "report"),
            field("requestDoctor", "申请医生", "报告单申请医生", "report"),
            field("sampleBarcode", "样本条码", "样本条码号", "sample"),
            field("sampleTime", "采样时间", "样本采集时间", "sample"),
            field("receiveTime", "接收时间", "样本接收时间", "sample"),
            field("collectTime", "检验时间", "检验执行时间", "sample"),
            field("reportTime", "报告时间", "报告单生成时间", "report"),
            field("reportDate", "报告日期", "报告单生成日期", "report"),
            field("inspector", "检验医生", "执行检验人员", "staff"),
            field("reviewer", "审核医生", "报告审核人员", "staff"),
            field("result", "检验结果", "报告单结果文本", "result"),
            field("sampleId", "样本ID", "条码模板：样本主键", "barcode"),
            field("sampleBarcode", "条码号", "条码模板：样本条码", "barcode"),
            field("sampleNo", "样本号", "条码模板：检验样本号", "barcode"),
            field("barcode", "条码号", "条码模板：样本条码", "barcode"),
            field("patientName", "患者姓名", "条码模板：患者姓名", "barcode"),
            field("patientId", "患者编号", "条码模板：患者编号", "barcode"),
            field("inpatientNo", "住院号", "条码模板：住院号", "barcode"),
            field("outpatientNo", "门诊号", "条码模板：门诊号", "barcode"),
            field("visitNo", "就诊号", "条码模板：就诊号", "barcode"),
            field("applicationNo", "申请单号", "条码模板：申请单号", "barcode"),
            field("reportNo", "报告单号", "条码模板：报告单号", "barcode"),
            field("gender", "性别", "条码模板：患者性别", "barcode"),
            field("age", "年龄", "条码模板：患者年龄", "barcode"),
            field("department", "申请科室", "条码模板：申请科室", "barcode"),
            field("bedNo", "床号", "条码模板：床号", "barcode"),
            field("specimen", "标本类型", "条码模板：标本类型", "barcode"),
            field("collectionTime", "采样时间", "条码模板：采样时间", "barcode"),
            field("applicationTime", "申请时间", "条码模板：申请时间", "barcode"),
            field("receiveTime", "接收时间", "条码模板：接收时间", "barcode"),
            field("barcodeImage", "条码图片", "条码模板：动态条码图片", "barcode"),
            field("orderItems", "医嘱项目", "当前条码或报告单实际关联的组合项目", "barcode")
        ));
    }

    private Map<String, Object> field(String code, String label, String description, String group) {
        Map<String, Object> field = new LinkedHashMap<>();
        field.put("code", code);
        field.put("label", label);
        field.put("description", description);
        field.put("group", group);
        return field;
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> getById(@PathVariable Integer id) {
        try {
            Map<String, Object> result = reportTemplateService.getTemplateById(id);
            if (result == null) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("获取模板失败", e);
            return ResponseEntity.notFound().build();
        }
    }

    @GetMapping("/{id}/html")
    public ResponseEntity<Map<String, Object>> getHtml(@PathVariable Integer id) {
        try {
            String html = reportTemplateService.getHtmlContent(id);
            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("html", html != null ? html : "");
            return ResponseEntity.ok(result);
        } catch (Exception e) {
            log.error("获取HTML失败", e);
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.ok(result);
        }
    }

    @OperationLog(value = "保存报告模板", module = "报告模板")
    @PostMapping("/save")
    public ResponseEntity<Map<String, Object>> save(@RequestBody Map<String, Object> data) {
        try {
            Integer templateId = reportTemplateService.saveTemplate(data);
            return ResponseEntity.ok(Map.of("success", true, "message", "保存成功", "templateId", templateId));
        } catch (Exception e) {
            log.error("保存模板失败", e);
            return ResponseEntity.ok(Map.of("success", false, "message", "保存失败: " + e.getMessage()));
        }
    }

    @OperationLog(value = "保存模板内容", module = "报告模板")
    @PostMapping("/{id}/html")
    public ResponseEntity<Map<String, Object>> saveHtml(@PathVariable Integer id, @RequestBody Map<String, String> body) {
        try {
            String html = body.get("html");
            reportTemplateService.saveHtmlContent(id, html);
            return ResponseEntity.ok(Map.of("success", true, "message", "保存成功"));
        } catch (Exception e) {
            log.error("保存HTML失败", e);
            return ResponseEntity.ok(Map.of("success", false, "message", "保存失败: " + e.getMessage()));
        }
    }

    @OperationLog(value = "设置默认模板", module = "报告模板")
    @PostMapping("/set-default/{id}")
    public ResponseEntity<Map<String, Object>> setDefault(@PathVariable Integer id) {
        try {
            reportTemplateService.setDefaultTemplate(id);
            return ResponseEntity.ok(Map.of("success", true, "message", "设置成功"));
        } catch (Exception e) {
            log.error("设置默认模板失败", e);
            return ResponseEntity.ok(Map.of("success", false, "message", "设置失败: " + e.getMessage()));
        }
    }

    @OperationLog(value = "删除报告模板", module = "报告模板")
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> delete(@PathVariable Integer id) {
        try {
            reportTemplateService.deleteTemplate(id);
            return ResponseEntity.ok(Map.of("success", true, "message", "删除成功"));
        } catch (Exception e) {
            log.error("删除模板失败", e);
            return ResponseEntity.ok(Map.of("success", false, "message", "删除失败: " + e.getMessage()));
        }
    }
}
