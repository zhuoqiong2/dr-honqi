package com.dr.driver.service.dto;

/**
 * 提现回调信息封装
 */
public class WithdrawCallbackInfo {
    private String withdrawNo;
    private int tradeStatus;

    public String getWithdrawNo() {
        return withdrawNo;
    }

    public void setWithdrawNo(String withdrawNo) {
        this.withdrawNo = withdrawNo;
    }

    public int getTradeStatus() {
        return tradeStatus;
    }

    public void setTradeStatus(int tradeStatus) {
        this.tradeStatus = tradeStatus;
    }
}
