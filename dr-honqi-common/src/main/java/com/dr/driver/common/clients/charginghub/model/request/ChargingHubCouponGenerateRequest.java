package com.dr.driver.common.clients.charginghub.model.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * 生成优惠券请求
 */
@Data
public class ChargingHubCouponGenerateRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 客户端标识符
     */
    @JsonProperty("clientId")
    private String clientId;

    /**
     * 折扣类型：PERCENTAGE(百分比), KW(千瓦时), PRICE(港币HKD)
     */
    @JsonProperty("unit")
    private String unit;

    /**
     * 对应单位的数值
     */
    @JsonProperty("value")
    private Integer value;

    /**
     * 优惠券有效的持续时间
     */
    @JsonProperty("period")
    private Integer period;

    /**
     * 时间单位：HOUR(小时), DAY(天), WEEK(周), MONTH(月), YEAR(年)
     */
    @JsonProperty("periodUnit")
    private String periodUnit;

    /**
     * 优惠券生效的Unix时间戳
     */
    @JsonProperty("effectiveFrom")
    private Long effectiveFrom;

    /**
     * 地区呼叫代码：852(香港), 853(澳门), 86(中国)
     */
    @JsonProperty("countryCode")
    private Integer countryCode;

    /**
     * 客户手机号码
     */
    @JsonProperty("phone")
    private String phone;

    /**
     * 供客户端内部使用
     */
    @JsonProperty("referenceId")
    private String referenceId;
}
