package com.dr.driver.common.common.dto.request.app;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.util.List;

@Data
@Schema(description = "App分页结果")
public class AppPageResult<T> {
    @Schema(description = "总条数")
    private long total;
    @Schema(description = "总页数")
    private int pages;
    @Schema(description = "当前页码")
    private int pageNum;
    @Schema(description = "每页条数")
    private int pageSize;
    @Schema(description = "数据列表")
    private List<T> list;

    public AppPageResult(long total, int pages, int pageNum, int pageSize, List<T> list) {
        this.total = total;
        this.pages = pages;
        this.pageNum = pageNum;
        this.pageSize = pageSize;
        this.list = list;
    }
}

