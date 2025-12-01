package com.sky.service.impl;

import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.sky.constant.MessageConstant;
import com.sky.constant.StatusConstant;
import com.sky.dto.SetmealDTO;
import com.sky.dto.SetmealPageQueryDTO;
import com.sky.entity.Setmeal;
import com.sky.entity.SetmealDish;
import com.sky.exception.DeletionNotAllowedException;
import com.sky.mapper.DishMapper;
import com.sky.mapper.SetmealDishMapper;
import com.sky.mapper.SetmealMapper;
import com.sky.result.PageResult;
import com.sky.service.SetmealService;
import com.sky.vo.DishItemVO;
import com.sky.vo.SetmealVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
@Slf4j
public class SetmealServiceImpl implements SetmealService {
    @Autowired
    SetmealMapper setmealMapper;
    @Autowired
    SetmealDishMapper setmealDishMapper;

    @Transactional
    @Override
    public void addSetmeal(SetmealDTO setmealDTO) {
        Setmeal setmeal = new Setmeal();
        // 拷贝基础属性
        BeanUtils.copyProperties(setmealDTO, setmeal);
        // 校验属性
        Long categoryId = setmeal.getCategoryId();
        if(categoryId == null) {
            log.error("categoryId错误");
            return;
        }
        // 需要回显插入的主键值
        setmealMapper.addSetmeal(setmeal);
        // 获取套餐包含菜品
        List<SetmealDish> setmealDishes = setmealDTO.getSetmealDishes();
        if(setmealDishes == null || setmealDishes.size() == 0) {
            log.error("查询中间表失败");
            return;
        }
        Long setmealId = setmeal.getId();
        // 向中间表插入数据
        for (SetmealDish setmealDish : setmealDishes) {
            setmealDish.setSetmealId(setmealId);
            setmealDishMapper.addSetmealDish(setmealDish);
        }
    }

    @Override
    public PageResult selectPage(SetmealPageQueryDTO setmealPageQueryDTO) {
        PageHelper.startPage(setmealPageQueryDTO.getPage(), setmealPageQueryDTO.getPageSize());
        Setmeal setmeal= new Setmeal();
        BeanUtils.copyProperties(setmealPageQueryDTO, setmeal);

        Page<SetmealVO> setmealPage = (Page<SetmealVO>)setmealMapper.selectByCategoryIdOrNameOrStatus(setmealPageQueryDTO);

        return new PageResult(setmealPage.getTotal(), setmealPage.getResult());
    }

    @Override
    public SetmealVO selectById(Long id) {
        SetmealVO setmealVO = setmealMapper.selectById(id);
        // 根据id查中间表setmealDish
        List<SetmealDish> setmealDishes = setmealDishMapper.selectById(id);
        setmealVO.setSetmealDishes(setmealDishes);
        return setmealVO;
    }

    @Override
    @Transactional
    public void updateSetmeal(SetmealDTO setmealDTO) {
        Setmeal setmeal = new Setmeal();
        BeanUtils.copyProperties(setmealDTO, setmeal);
        Long setmealId = setmeal.getId();
        // 更新setmeal信息
        setmealMapper.update(setmeal);

        // 删除原有setmealDishes的信息
        setmealDishMapper.deleteBySetmealId(setmealId);
        // 重新插入setmealDishes信息
        List<SetmealDish> setmealDishes = setmealDTO.getSetmealDishes();
        for (SetmealDish setmealDish : setmealDishes) {
            setmealDish.setSetmealId(setmealId);
            setmealDishMapper.addSetmealDish(setmealDish);
        }
    }

    @Override
    public void switchStatus(Integer status, Long id) {
        Setmeal setmeal = Setmeal.builder()
                .id(id)
                .status(status)
                .build();
        // 若该菜单关联未启用菜品，不能切换状态
        List<Integer> statuses = setmealDishMapper.selectDishStatus(id);
        for (Integer res : statuses) {
            if(StatusConstant.DISABLE.equals(res)){
                throw new DeletionNotAllowedException(MessageConstant.SETMEAL_ENABLE_FAILED);
            }
        }
        setmealMapper.switchStatus(setmeal);
    }



    @Override
    @Transactional
    public void deleteSetmeal(List<Long> ids) {
        for (Long id : ids) {
            SetmealVO setmealVO = setmealMapper.selectById(id);
            // 起售不能删 status != StatusConstant.ENABLE
            if(setmealVO.getStatus() == StatusConstant.ENABLE)
                throw new DeletionNotAllowedException(MessageConstant.SETMEAL_ON_SALE);
        }
        setmealMapper.deleteBatch(ids);
        // 绑着的表setmealDish 也得删除
        for (Long id : ids)
            setmealDishMapper.deleteBySetmealId(id);
    }

    @Override
    public List<Setmeal> list(Setmeal setmeal) {
        List<Setmeal> list = setmealMapper.list(setmeal);
        return list;
    }

    @Override
    public List<DishItemVO> getDishItemById(Long id) {
        return setmealMapper.getDishItemBySetmealId(id);
    }
}
