package com.dr.driver.service.service;

import com.dr.driver.service.entity.SysScheduleTask;
import com.dr.driver.service.entity.SysScheduleTaskErrorLog;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import java.util.List;
import java.util.Map;

/**
 * 定时任务服务
 * 负责定时任务的管理和执行
 */
public interface TaskService {

    /**
     * 获取所有启用的任务
     * @return 任务列表
     */
    List<SysScheduleTask> getAllEnabledTasks();

    /**
     * 获取所有任务
     * @return 任务列表
     */
    List<SysScheduleTask> getAllTasks();

    /**
     * 根据任务编码获取任务
     * @param taskCode 任务编码
     * @return 任务信息
     */
    SysScheduleTask getTaskByCode(String taskCode);

    /**
     * 保存任务
     * @param task 任务信息
     * @return 是否保存成功
     */
    boolean saveTask(SysScheduleTask task);

    /**
     * 更新任务
     * @param task 任务信息
     * @return 是否更新成功
     */
    boolean updateTask(SysScheduleTask task);

    /**
     * 删除任务
     * @param taskCode 任务编码
     * @return 是否删除成功
     */
    boolean deleteTask(String taskCode);

    /**
     * 更新任务状态
     * @param taskCode 任务编码
     * @param taskStatus 任务状态
     * @return 是否更新成功
     */
    boolean updateTaskStatus(String taskCode, Integer taskStatus);

    /**
     * 分页查询任务列表
     * @param page 分页对象
     * @param params 查询条件
     * @return 分页结果
     */
    IPage<SysScheduleTask> pageTasks(Page<SysScheduleTask> page, Map<String, Object> params);

    /**
     * 保存任务错误日志
     * @param errorLog 错误日志
     * @return 是否保存成功
     */
    boolean saveTaskErrorLog(SysScheduleTaskErrorLog errorLog);

    /**
     * 分页查询任务错误日志
     * @param page 分页对象
     * @param params 查询条件
     * @return 分页结果
     */
    IPage<SysScheduleTaskErrorLog> pageTaskErrorLogs(Page<SysScheduleTaskErrorLog> page, Map<String, Object> params);


    /**
     * 启动所有启用的任务
     */
    void startAllEnabledTasks();

    /**
     * 停止所有任务
     */
    void stopAllTasks();

    /**
     * 立即执行指定任务
     * @param taskCode 任务编码
     */
    void executeTaskImmediately(String taskCode);

    /**
     * 立即执行指定任务（带JSON参数）
     * @param taskCode 任务编码
     * @param jsonParams JSON格式的任务参数，会覆盖数据库中存储的参数
     */
    void executeTaskImmediately(String taskCode, String jsonParams);

    /**
     * 范围执行指定任务
     * @param taskCode 任务编码
     * @param startDate 开始日期（yyyy-MM-dd）
     * @param endDate 结束日期（yyyy-MM-dd）
     */
    void executeTaskRange(String taskCode, String startDate, String endDate);

    /**
     * 立即执行指定任务（带指定司机ID）
     * @param taskCode 任务编码
     * @param driverIds 指定司机ID列表，null或空则执行全部
     */
    void executeTaskImmediately(String taskCode, List<Long> driverIds);

    /**
     * 立即执行指定任务（带单日参数和指定司机ID）
     * @param taskCode 任务编码
     * @param date 日期（yyyy-MM-dd）
     * @param driverIds 指定司机ID列表，null或空则执行全部
     */
    void executeTaskImmediately(String taskCode, String date, List<Long> driverIds);

    /**
     * 范围执行指定任务（带指定司机ID）
     * @param taskCode 任务编码
     * @param startDate 开始日期（yyyy-MM-dd）
     * @param endDate 结束日期（yyyy-MM-dd）
     * @param driverIds 指定司机ID列表，null或空则执行全部
     */
    void executeTaskRange(String taskCode, String startDate, String endDate, List<Long> driverIds);

    /**
     * 根据ID获取任务
     * @param id 任务ID
     * @return 任务信息
     */
    SysScheduleTask getTaskById(Long id);

    /**
     * 根据ID删除任务
     * @param id 任务ID
     * @return 是否删除成功
     */
    boolean deleteTaskById(Long id);

}
