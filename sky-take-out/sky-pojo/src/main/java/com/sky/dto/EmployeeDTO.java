package com.sky.dto;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

@Data
@ApiModel("员工数据传输DTO")
public class  EmployeeDTO implements Serializable {
    @ApiModelProperty("id")
    private Long id;

    @ApiModelProperty("idNumber")
    private String idNumber;

    @ApiModelProperty("name")
    private String name;

    @ApiModelProperty("phone")
    private String phone;

    @ApiModelProperty("sex")
    private String sex;

    @ApiModelProperty("username")
    private String username;



}
