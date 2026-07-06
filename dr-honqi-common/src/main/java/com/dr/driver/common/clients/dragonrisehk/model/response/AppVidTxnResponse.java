package com.dr.driver.common.clients.dragonrisehk.model.response;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * 车辆交易响应
 */
@Data
public class AppVidTxnResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 返回记录总条数
     */
    private Integer count;

    /**
     * 交易记录列表
     */
    private List<VidTxnItem> items;

    /**
     * 交易记录项
     */
    @Data
    public static class VidTxnItem implements Serializable {
        private static final long serialVersionUID = 1L;

        /**
         * 车牌号
         */
        private String VID;

        /**
         * 行程完成时间戳
         */
        private String time_s;

        /**
         * 支付处理时间戳
         */
        private String pay_time;

        /**
         * 支付总金额（港币）
         */
        private String pay_amount;

        /**
         * 支付方式
         */
        private String pay_type;

        /**
         * 交易ID
         */
        private String txn_id;
    }
}