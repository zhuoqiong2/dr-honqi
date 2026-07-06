package com.dr.driver.common.clients.dragonrisehk.model.response;

import lombok.Data;

import java.io.Serializable;
import java.util.List;

/**
 * App服务-历史轨迹数据查询响应
 */
@Data
public class AppHistoricalDataResponse implements Serializable {

    private static final long serialVersionUID = 1L;

    private Boolean success;
    private String message;
    private ResultMessage resultMessage;

    @Data
    public static class ResultMessage implements Serializable {
        private static final long serialVersionUID = 1L;

        private List<TripData> data;
    }

    @Data
    public static class TripData implements Serializable {
        private static final long serialVersionUID = 1L;

        private String d_km;
        private String startTime;
        private String endTime;
        private Double mileMeter;
        private Double totalMileage;
        private List<PathPoint> path;
    }

    @Data
    public static class PathPoint implements Serializable {
        private static final long serialVersionUID = 1L;

        private Double lat;
        private Double lng;
        private Long timestamp;
        private Double speed;
        private String currentDateTime;
    }
}
