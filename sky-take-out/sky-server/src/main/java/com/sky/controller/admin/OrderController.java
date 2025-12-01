package com.sky.controller.admin;

import com.sky.dto.OrdersCancelDTO;
import com.sky.dto.OrdersConfirmDTO;
import com.sky.dto.OrdersPageQueryDTO;
import com.sky.dto.OrdersRejectionDTO;
import com.sky.result.PageResult;
import com.sky.result.Result;
import com.sky.service.OrderService;
import com.sky.vo.DishVO;
import com.sky.vo.OrderStatisticsVO;
import com.sky.vo.OrderVO;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/admin/order")
@Slf4j
@Api(tags = "订单相关接口")
public class OrderController {
    @Autowired
    OrderService orderService;

    /**
     *  取消订单
     */
    @RequestMapping(value = "/cancel", method = RequestMethod.PUT)
    @ApiOperation("取消订单")
    public Result cancelOrder(@RequestBody OrdersCancelDTO ordersCancelDTO){
        log.info("取消订单:{}", ordersCancelDTO);
        orderService.cancelOrder(ordersCancelDTO);
        return Result.success();
    }
    /**
     *  各个状态订单数量统计
     */
    @RequestMapping(value = "/statistics", method = RequestMethod.GET)
    @ApiOperation("各个状态订单数量统计")
    public Result<OrderStatisticsVO> statistics(){
        log.info("各个状态订单数量统计");
        OrderStatisticsVO orderStatisticsVO = orderService.statistics();
        return Result.success(orderStatisticsVO);
    }
    /**
     *  完成订单
     */
    @RequestMapping(value = "/complete/{id}", method = RequestMethod.PUT)
    @ApiOperation("完成订单")
    public Result completeOrder(@PathVariable Long id){
        log.info("完成订单");
        orderService.completeOrder(id);
        return Result.success();
    }
    /**
     *  拒单
     */
    @RequestMapping(value = "/rejection", method = RequestMethod.PUT)
    @ApiOperation("拒单")
    public Result rejectionOrder(@RequestBody OrdersRejectionDTO ordersRejectionDTO){
        log.info("拒单:{}",ordersRejectionDTO);
        orderService.rejectionOrder(ordersRejectionDTO);
        return Result.success();
    }
    /**
     *  接单
     */
    @RequestMapping(value = "/confirm", method = RequestMethod.PUT)
    @ApiOperation("接单")
    public Result confirmOrder(@RequestBody OrdersConfirmDTO ordersConfirmDTO){
        log.info("接单");
        orderService.confirmOrder(ordersConfirmDTO);
        return Result.success();
    }
    /**
     *  查询订单详情
     */
    @RequestMapping(value = "/details/{id}", method = RequestMethod.GET)
    @ApiOperation("查询订单详情")
    public Result<OrderVO> detailsOfOrder(@PathVariable Long id){
        log.info("查询订单详情");
        OrderVO orderVO = orderService.selectOrderDetails(id);
        return Result.success(orderVO);
    }
    /**
     *  派送订单
     */
    @RequestMapping(value = "/delivery/{id}", method = RequestMethod.PUT)
    @ApiOperation("派送订单")
    public Result deliveryOrder(@PathVariable Long id){
        log.info("派送订单");
        orderService.deliveryOrder(id);
        return Result.success();
    }
    /**
     *  订单搜索
     */
    @RequestMapping(value = "/conditionSearch", method = RequestMethod.GET)
    @ApiOperation("订单搜索")
    public Result<PageResult> conditionSearch(OrdersPageQueryDTO ordersPageQueryDTO){
        log.info("订单搜索");
        PageResult pageResult = orderService.selectHistoryOrders2(ordersPageQueryDTO);
        return Result.success(pageResult);
    }
}
