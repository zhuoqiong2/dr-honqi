package com.dr.driver.admin.dto;

import java.util.List;

/**
 * 定时任务执行参数封装
 */
public class TaskExecuteParams {

    private ExecuteType type;
    private String startTime;
    private String endTime;
    private List<Long> driverIds;
    private List<Long> vids;
    private List<Long> orderIds;
    private String scoreMonth;

    public List<Long> getVids() {
        return vids;
    }

    public void setVids(List<Long> vids) {
        this.vids = vids;
    }

    public ExecuteType getType() {
        return type;
    }

    public void setType(ExecuteType type) {
        this.type = type;
    }

    public String getStartTime() {
        return startTime;
    }

    public void setStartTime(String startTime) {
        this.startTime = startTime;
    }

    public String getEndTime() {
        return endTime;
    }

    public void setEndTime(String endTime) {
        this.endTime = endTime;
    }

    public List<Long> getDriverIds() {
        return driverIds;
    }

    public void setDriverIds(List<Long> driverIds) {
        this.driverIds = driverIds;
    }

    public String getScoreMonth() {
        return scoreMonth;
    }

    public void setScoreMonth(String scoreMonth) {
        this.scoreMonth = scoreMonth;
    }

    public List<Long> getOrderIds() {
        return orderIds;
    }

    public void setOrderIds(List<Long> orderIds) {
        this.orderIds = orderIds;
    }
}