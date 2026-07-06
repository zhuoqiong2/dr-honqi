package com.dr.driver.common.clients.iots.enums;

import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * 报警类型枚举
 */
@Getter
@AllArgsConstructor
public enum AlarmTypeEnum {

    // 超速（自定义）
    SPEED_VIOLATION(200100, "超速", "超速报警"),

    // MediaAPI返回的报警类型
    LANE_DEPARTURE(100002, "车道偏离", "车道偏离"),
    CAR_DISTANCE_TOO_CLOSE(100003, "车距过近", "车距过近"),
    PEDESTRIAN_COLLISION(100004, "行人碰撞", "行人碰撞"),
    FREQUENT_LANE_CHANGE(100005, "频繁变道", "频繁变道"),
    ROAD_SIGN_OVERRUN(100006, "道路标识超限", "道路标识超限"),
    OBSTACLE_ALARM(100007, "障碍物报警", "障碍物报警"),
    ROAD_SIGN_RECOGNITION(100016, "道路标识识别事件", "道路标识识别事件"),
    ACTIVE_CAPTURE(100017, "主动抓拍事件", "主动抓拍事件"),
    SOLID_LINE_LANE_CHANGE(100018, "实线变道报警", "实线变道报警"),
    AISLE_PEDESTRIAN_DETECT(100019, "车厢过道行人检测报警", "车厢过道行人检测报警"),
    NO_STOPPING_ZONE_ALARM(100023, "禁停区域报警", "禁停区域报警"),
    NO_OPERATION_ZONE_PICKUP(100024, "禁止运营区域上客报警", "禁止运营区域上客报警"),
    ZEBRA_SPEEDING(100095, "斑马线超速报警", "斑马线超速报警"),
    ONE_KEY_REPORT(100096, "一键举报", "一键举报"),

    // 101xxx - DMS报警
    FATIGUE_DRIVING(101001, "疲劳驾驶报警", "疲劳驾驶报警"),
    PHONE_CALL(101002, "接打电话", "接打电话"),
    SMOKING(101003, "抽烟", "抽烟"),
    DISTRACTED_DRIVING(101004, "分神驾驶", "分神驾驶"),
    DRIVER_ABNORMAL(101005, "驾驶人异常报警", "驾驶人异常报警"),
    DMS_CAMERA_BLOCKED(101006, "DMS摄像头失效遮挡", "DMS摄像头失效遮挡"),
    OVERTIME_DRIVING(101008, "超时驾驶报警", "超时驾驶报警"),
    SEAT_BELT_NOT_FASTENED(101010, "未系安全带", "未系安全带"),
    INFRARED_GLASSES_BLOCKED(101011, "红外阻断型墨镜失效报警", "红外阻断型墨镜失效报警"),
    HANDS_OFF_WHEEL(101012, "双手脱离方向盘", "双手脱离方向盘"),
    PHONE_IN_HAND(101013, "玩手机", "玩手机"),
    AUTO_CAPTURE_EVENT(101016, "自动抓拍事件", "自动抓拍事件"),
    DRIVER_CHANGE_EVENT(101017, "驾驶人变更事件", "驾驶人变更事件"),
    DRIVER_IDENTIFY_EVENT(101018, "驾驶人身份识别事件", "驾驶人身份识别事件"),
    DRIVER_NO_MASK(101019, "司机未佩戴口罩", "司机未佩戴口罩"),
    PASSENGER_SEAT_BELT(101020, "乘客未系安全带报警", "乘客未系安全带报警"),
    PASSENGER_NO_MASK(101021, "乘客未佩戴口罩", "乘客未佩戴口罩"),
    EMERGENCY_ALARM(101022, "紧急报警", "紧急报警"),
    PROFANE_ALARM(101023, "脏话报警", "脏话报警"),
    REFUSE_ALARM(101024, "拒载报警", "拒载报警"),
    HAGGLE_ALARM(101025, "议价报警", "议价报警"),
    ALCOHOL_DETECTION(101026, "酒精检测", "酒精检测"),

    // 103xxx - BSD报警
    REAR_APPROACH_ALARM(103001, "后方接近报警", "后方接近报警"),
    LEFT_REAR_APPROACH_ALARM(103002, "左侧后方接近报警", "左侧后方接近报警"),
    RIGHT_REAR_APPROACH_ALARM(103003, "右侧后方接近报警", "右侧后方接近报警");

    private final Integer code;
    private final String name;
    private final String desc;

    public static AlarmTypeEnum getByCode(Integer code) {
        if (code == null) {
            return null;
        }
        for (AlarmTypeEnum anEnum : values()) {
            if (anEnum.getCode().equals(code)) {
                return anEnum;
            }
        }
        return null;
    }

    public static AlarmTypeEnum getByName(String name) {
        if (name == null) {
            return null;
        }
        for (AlarmTypeEnum anEnum : values()) {
            if (anEnum.getName().equals(name)) {
                return anEnum;
            }
        }
        return null;
    }
}