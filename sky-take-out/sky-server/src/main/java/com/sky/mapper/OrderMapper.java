package com.sky.mapper;

import com.sky.dto.GoodsSalesDTO;
import com.sky.dto.OrdersPageQueryDTO;
import com.sky.entity.Orders;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface OrderMapper {


    void insert(Orders order);

    /* 下面两个用不了，没注册微信 */
    /**
     * 根据订单号和用户id查询订单
     * @param orderNumber
     * @param userId
     */
    @Select("select * from orders where number = #{orderNumber} and user_id= #{userId}")
    Orders getByNumberAndUserId(String orderNumber, Long userId);
    /**
     * 修改订单信息
     * @param orders
     */
    void update(Orders orders);

    /**
     *  手动更新数据库
     * @param orders
     */
    @Update("update orders set `status` = #{status}, pay_status=#{payStatus},checkout_time=#{checkoutTime} where id = #{id}")
    void fakeUpdate(Orders orders);

    List<Orders> listWithOrdersPageQueryDTO(OrdersPageQueryDTO ordersPageQueryDTO);
    List<Orders> list(Orders order);

    @Update("update orders set `status` = 6 where id = #{id}")
    void cancelOrders(Orders order);

    @Update("update orders set `status` = 6 , cancel_reason = #{cancelReason} where id = #{id}")
    void cancelOrdersWithReason(Orders order);

    @Select("select count(*) from orders where `status` = 3")
    Integer countConfirmed();

    @Select("select count(*) from orders where `status` = 4")
    Integer countDeliveryInProgress();

    @Select("select count(*) from orders where `status` = 2")
    Integer countBeConfirmed();

    /**
     * 根据状态和下单时间查询订单
     * @param status
     * @param orderTime
     */
    @Select("select * from orders where pay_status = #{status} and order_time < #{orderTime}")
    List<Orders> getByStatusAndOrdertimeLT(Integer status, LocalDateTime orderTime);

    @Select("select * from orders where id=#{id}")
    Orders getById(Long id);

    Double sumByMap(Map map);

    Integer countByMap(Map map);

    List<GoodsSalesDTO> getSalesTop10(LocalDateTime beginTime, LocalDateTime endTime);
}
