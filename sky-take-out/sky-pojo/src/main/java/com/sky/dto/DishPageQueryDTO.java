package com.sky.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

@Data
public class DishPageQueryDTO implements Serializable {
//    @ApiModelProperty("page")
    private int page;

//    @ApiModelProperty("pageSize")
    private int pageSize;

//    @ApiModelProperty("name")
    private String name;

    //分类id
//    @ApiModelProperty("categoryId")
    private Integer categoryId;

    //状态 0表示禁用 1表示启用
//    @ApiModelProperty("status")
    private Integer status;

}
