package com.dr.driver.common.common.util;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;

/**
 * 分页工具类
 */
public class PageUtil {

    /**
     * 创建分页对象
     * @param page 当前页码
     * @param pageSize 每页条数
     * @param <T> 泛型
     * @return 分页对象
     */
    public static <T> Page<T> createPage(Integer page, Integer pageSize) {
        if (page == null || page < 1) {
            page = 1;
        }
        if (pageSize == null || pageSize < 1) {
            pageSize = 10;
        }
        return new Page<>(page, pageSize);
    }

    /**
     * 从请求对象创建分页对象
     * @param request 请求对象，需要有getPage()和getPageSize()方法
     * @param <T> 泛型
     * @param <R> 请求对象类型
     * @return 分页对象
     */
    public static <T, R> Page<T> createPageFromRequest(R request) {
        Integer page = 1;
        Integer pageSize = 10;
        try {
            java.lang.reflect.Method getPageMethod = request.getClass().getMethod("getPage");
            java.lang.reflect.Method getPageSizeMethod = request.getClass().getMethod("getPageSize");
            Object pageObj = getPageMethod.invoke(request);
            Object pageSizeObj = getPageSizeMethod.invoke(request);
            if (pageObj != null) {
                page = (Integer) pageObj;
            }
            if (pageSizeObj != null) {
                pageSize = (Integer) pageSizeObj;
            }
        } catch (Exception e) {
            // 忽略异常，使用默认值
        }
        return createPage(page, pageSize);
    }

}
