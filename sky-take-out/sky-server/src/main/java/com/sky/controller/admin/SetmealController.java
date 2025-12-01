package com.sky.controller.admin;

import com.sky.constant.RedisConstant;
import com.sky.dto.SetmealDTO;
import com.sky.dto.SetmealPageQueryDTO;
import com.sky.result.PageResult;
import com.sky.result.Result;
import com.sky.service.SetmealService;
import com.sky.vo.SetmealVO;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.models.auth.In;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@Slf4j
@Api(tags = "套餐相关接口")
@RequestMapping("/admin/setmeal")
public class SetmealController {
    @Autowired
    SetmealService setmealService;


    /*
     *   新增套餐
     * */
    @PostMapping("")
    @ApiOperation("新增套餐")
    @CacheEvict(cacheNames = RedisConstant.SETMEAL_KEY, key = "#setmealDTO.categoryId")
    public Result addSetmeal(@RequestBody SetmealDTO setmealDTO){
        log.info("新增套餐:{}",setmealDTO);
        setmealService.addSetmeal(setmealDTO);

        return Result.success();
    }


    /*
    *   修改套餐
    * */
    @PutMapping("")
    @ApiOperation("修改套餐")
    @CacheEvict(cacheNames = RedisConstant.SETMEAL_KEY, allEntries = true)
    public Result updateSetmeal(@RequestBody SetmealDTO setmealDTO){
        log.info("修改套餐数据:{}",setmealDTO);
        setmealService.updateSetmeal(setmealDTO);
        return Result.success();
    }

    /*
     *   根据ID查询
     * */
    @GetMapping("/{id}")
    @ApiOperation("根据ID查询")
    public Result<SetmealVO> selectById(@PathVariable("id")Long id){
        log.info("根据ID查询，id={}",id);
        SetmealVO setmealVO = setmealService.selectById(id);
        return Result.success(setmealVO);
    }

    /*
    *   分页查询
    * */
    @GetMapping("/page")
    @ApiOperation("分页查询")
    public Result<PageResult> selectPage(SetmealPageQueryDTO setmealPageQueryDTO){
        System.out.println(setmealPageQueryDTO);
        log.info("分页查询:{}",setmealPageQueryDTO);
        PageResult pageResult = setmealService.selectPage(setmealPageQueryDTO);
        return Result.success(pageResult);
    }

    /*
     *   起售停售
     * */
    @PostMapping("/status/{status}")
    @ApiOperation("起售停售")
    @CacheEvict(cacheNames = "setmealCache",allEntries = true)
    public Result switchStatus(@PathVariable("status")Integer status,
                                @RequestParam Long id){
        log.info("起售、停售套餐,id为{},操作后状态为{}",id,status==1?"启用":"禁用");
        setmealService.switchStatus(status, id);
        return Result.success();
    }

    /*
     *   删除套餐
     * */
    @DeleteMapping("")
    @ApiOperation("删除套餐")
    @CacheEvict(cacheNames = "setmealCache",allEntries = true)
    public Result deleteSetmeal(@RequestParam List<Long> ids){
        log.info("删除套餐,ids =:{}",ids);
        setmealService.deleteSetmeal(ids);
        return Result.success();
    }


}
