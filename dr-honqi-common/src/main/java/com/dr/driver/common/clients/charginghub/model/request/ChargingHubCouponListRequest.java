package com.dr.driver.common.clients.charginghub.model.request;

import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * 优惠券列表查询请求
 */
@Data
public class ChargingHubCouponListRequest implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 客户端标识符
     */
    @JsonProperty("clientId")
    private String clientId;

    /**
     * 筛选开始：检索在此时间之后创建的优惠券 (Unix时间戳)
     */
    @JsonProperty("createFrom")
    private Long createFrom;

    /**
     * 筛选结束：检索在此时间之前创建的优惠券 (Unix时间戳)
     */
    @JsonProperty("createTo")
    private Long createTo;

    /**
     * 筛选开始：检索在此时间之后修改的优惠券 (Unix时间戳)
     */
    @JsonProperty("modifyFrom")
    private Long modifyFrom;

    /**
     * 筛选结束：检索在此时间之前修改的优惠券 (Unix时间戳)
     */
    @JsonProperty("modifyTo")
    private Long modifyTo;

    /**
     * 按特定客户电话号码筛选
     */
    @JsonProperty("phone")
    private String phone;

    /**
     * 按特定地区代码筛选 (852, 853, 86)
     */
    @JsonProperty("countryCode")
    private Integer countryCode;

    /**
     * 页码，默认1
     */
    @JsonProperty("page")
    private Integer page = 1;

    /**
     * 每次请求获取的记录数，默认50
     */
    @JsonProperty("limit")
    private Integer limit = 50;
}
