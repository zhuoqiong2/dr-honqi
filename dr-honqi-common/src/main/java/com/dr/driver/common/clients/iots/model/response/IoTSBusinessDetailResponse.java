package com.dr.driver.common.clients.iots.model.response;

import com.alibaba.fastjson.annotation.JSONField;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.math.BigDecimal;
import java.util.List;

/**
 * IoT设备服务-营运明细响应
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class IoTSBusinessDetailResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    @JSONField(name = "ResultState")
    private Integer resultState;

    @JSONField(name = "ResultMessage")
    private String resultMessage;

    @JSONField(name = "TotalRows")
    private Integer totalRows;

    @JSONField(name = "ResultData")
    private List<BusinessRecord> records;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class BusinessRecord implements Serializable {
        private static final long serialVersionUID = 1L;

        @JSONField(name = "TenantNo")
        private String tenantNo;

        @JSONField(name = "CompanyName")
        private String companyName;

        @JSONField(name = "VehNum")
        private String vehNum;

        @JSONField(name = "DriverName")
        private String driverName;

        @JSONField(name = "Begintime")
        private String begintime;

        @JSONField(name = "Endtime")
        private String endtime;

        @JSONField(name = "MileMeter")
        private BigDecimal mileMeter;

        @JSONField(name = "Emptymilemeter")
        private BigDecimal emptymilemeter;

        @JSONField(name = "TotalMileage")
        private BigDecimal totalMileage;

        @JSONField(name = "Waittime")
        private Integer waittime;

        @JSONField(name = "Money")
        private BigDecimal money;

        @JSONField(name = "Cardid")
        private String cardid;

        @JSONField(name = "Originalmoney")
        private BigDecimal originalmoney;

        @JSONField(name = "OverSummoney")
        private BigDecimal overSummoney;

        @JSONField(name = "Evaluation")
        private String evaluation;

        @JSONField(name = "AdditionMoney")
        private BigDecimal additionMoney;

        @JSONField(name = "BeginAddress")
        private String beginAddress;

        @JSONField(name = "EndAddress")
        private String endAddress;

        @JSONField(name = "BeginLatitude")
        private Double beginLatitude;

        @JSONField(name = "BeginLongitude")
        private Double beginLongitude;

        @JSONField(name = "EndLatitude")
        private Double endLatitude;

        @JSONField(name = "EndLongitude")
        private Double endLongitude;
    }
}
