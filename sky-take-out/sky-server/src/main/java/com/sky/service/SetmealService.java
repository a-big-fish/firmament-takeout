package com.sky.service;

import com.sky.dto.SetmealDTO;
import com.sky.dto.SetmealPageQueryDTO;
import com.sky.entity.Setmeal;
import com.sky.result.PageResult;
import com.sky.vo.DishItemVO;
import com.sky.vo.SetmealVO;

import java.util.List;

public interface SetmealService {
    void addSetmeal(SetmealDTO setmealDTO);

    PageResult selectPage(SetmealPageQueryDTO setmealPageQueryDTO);

    SetmealVO selectById(Long id);

    void updateSetmeal(SetmealDTO setmealDTO);

    void switchStatus(Integer status, Long id);

    void deleteSetmeal(List<Long> ids);

    List<Setmeal> list(Setmeal setmeal);
    List<DishItemVO> getDishItemById(Long id);

}
