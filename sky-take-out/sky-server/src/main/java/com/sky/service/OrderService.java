package com.sky.service;

import com.sky.dto.*;
import com.sky.result.PageResult;
import com.sky.vo.OrderPaymentVO;
import com.sky.vo.OrderStatisticsVO;
import com.sky.vo.OrderSubmitVO;
import com.sky.vo.OrderVO;

public interface OrderService {
    OrderSubmitVO submitOrder(OrdersSubmitDTO ordersSubmitDTO);

    /* 下面两个用不了，没注册微信 */
    /**
     * 订单支付
     * @param ordersPaymentDTO
     * @return
     */
    OrderPaymentVO payment(OrdersPaymentDTO ordersPaymentDTO) throws Exception;

    /**
     * 支付成功，修改订单状态
     * @param outTradeNo
     */
    void paySuccess(String outTradeNo);
    /**
     * 虚假的支付成功，手动修改数据库内容：order表的付款字段相关内容
     *
     * @param outTradeNo
     */
    void paySuccess(String outTradeNo,boolean isFake);

    PageResult selectHistoryOrders2(OrdersPageQueryDTO ordersPageQueryDTO);
    PageResult selectHistoryOrders(OrdersPageQueryDTO ordersPageQueryDTO);

    OrderVO selectOrderDetails(Long id);

    void cancelOrders(Long id);

    void repetitionOrder(Long id);

    void cancelOrder(OrdersCancelDTO ordersCancelDTO);


    OrderStatisticsVO statistics();

    void completeOrder(Long id);

    void rejectionOrder(OrdersRejectionDTO ordersRejectionDTO);

    void confirmOrder(OrdersConfirmDTO ordersConfirmDTO);


    void deliveryOrder(Long id);

    void reminder(Long id);
}
