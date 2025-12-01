package com.sky.controller.admin;

import com.sky.constant.RedisConstant;
import com.sky.dto.DishDTO;
import com.sky.dto.DishPageQueryDTO;
import com.sky.entity.Dish;
import com.sky.result.PageResult;
import com.sky.result.Result;
import com.sky.service.DishService;
import com.sky.vo.DishVO;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.ListUtils;
import org.apache.commons.lang.ArrayUtils;
import org.apache.poi.util.ArrayUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

@RestController
@Slf4j
@Api(tags = "菜品管理")
@RequestMapping("/admin/dish")
public class DishController {
    @Autowired
     private DishService dishService;
    @PostMapping
    @ApiOperation("新增菜品")
    public Result addDish(@ApiParam("dishDTO") @RequestBody DishDTO dishDTO){
        log.info("新增菜品");
        dishService.addDish(dishDTO);

        // 清理缓存
        String key = RedisConstant.DISH_KEY + dishDTO.getCategoryId();
        cleanCache(key);

        return Result.success();
    }

    @GetMapping("/page")
    @ApiOperation("分页查询")
    public Result<PageResult> selectPage(DishPageQueryDTO dishPageQueryDTO){
        log.info("分页查询：{}", dishPageQueryDTO);
        PageResult pageResult = dishService.selectPage(dishPageQueryDTO);
        return Result.success(pageResult);
    }

    @PostMapping("/status/{status}")
    @ApiOperation("起售，禁售菜品")
    public Result switchDishStatus(@PathVariable Integer status,
                                   @RequestParam Long id){
        log.info("启用、禁用菜品,id为{},操作后状态为{}",id,status==1?"起售":"禁售");
        dishService.switchDishStatus(status, id);

        // 清理缓存
        String key = RedisConstant.DISH_KEY + "*";  // 清除所有缓存，缓存重建再查询数据库
        cleanCache(key);

        return Result.success();
    }


    @DeleteMapping("")
    @Transactional
    @ApiOperation("删除菜品")
    public Result deleteDish(@RequestParam("ids")List<Long> ids){
        log.info("删除菜品,id={}", ids);
        dishService.deleteDish(ids);

        // 清理缓存
        String key = RedisConstant.DISH_KEY + "*";  // 清除所有缓存，缓存重建再查询数据库
        cleanCache(key);

        return Result.success();

    }

    @GetMapping("/{id}")
    @ApiOperation("根据id查询菜品")
    public Result selectDishById(@PathVariable Long id){
        log.info("根据id查询菜品,id={}", id);
        DishVO dishVO = dishService.selectDishById(id);
        return Result.success(dishVO);
    }



    @PutMapping("")
    @ApiOperation("修改菜品")
    public Result updateDish(@RequestBody DishDTO dishDTO){
        log.info("修改菜品:{}", dishDTO);
        dishService.updateWithFlavor(dishDTO);

        // 清理缓存
        String key = RedisConstant.DISH_KEY + "*";  // 清除所有缓存，缓存重建再查询数据库
        cleanCache(key);

        return Result.success();
    }

    @GetMapping("/list")
    @ApiOperation("根据categoryId查询菜品")
    public Result selectByCategoryId(@RequestParam Long categoryId){
        log.info("根据categoryId查询菜品，id:{}",categoryId);
        List<Dish> dishes = dishService.selectByCategoryId(categoryId);
        return Result.success(dishes);

    }

    @Autowired
    RedisTemplate redisTemplate;
    // 清除缓存
    private void cleanCache(String pattern){
        Set keys = redisTemplate.keys(pattern);
        redisTemplate.delete(keys);
    }

}
