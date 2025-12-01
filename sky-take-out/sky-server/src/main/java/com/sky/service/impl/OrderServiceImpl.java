package com.sky.service.impl;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.github.pagehelper.PageInfo;
import com.sky.constant.MessageConstant;
import com.sky.context.BaseContext;
import com.sky.controller.notify.PayNotifyController;
import com.sky.dto.*;
import com.sky.entity.*;
import com.sky.exception.AddressBookBusinessException;
import com.sky.exception.OrderBusinessException;
import com.sky.exception.ShoppingCartBusinessException;
import com.sky.mapper.*;
import com.sky.result.PageResult;
import com.sky.service.OrderService;
import com.sky.service.ShoppingCartService;
import com.sky.utils.HttpClientUtil;
import com.sky.utils.WeChatPayUtil;
import com.sky.vo.OrderPaymentVO;
import com.sky.vo.OrderStatisticsVO;
import com.sky.vo.OrderSubmitVO;
import com.sky.vo.OrderVO;
import com.sky.websocket.WebSocketServer;
import lombok.extern.log4j.Log4j;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang.RandomStringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileInputStream;
import java.math.BigDecimal;
import java.security.Signature;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Slf4j
public class OrderServiceImpl implements OrderService {
    @Autowired
    private OrderMapper orderMapper;
    @Autowired
    private OrderDetailMapper orderDetailMapper;
    @Autowired
    private ShoppingCartMapper shoppingCartMapper;
    @Autowired
    private AddressBookMapper addressBookMapper;
    @Autowired
    private UserMapper userMapper;
    // wechat相关功能用不上，这个就没用了
    @Autowired
    private WeChatPayUtil weChatPayUtil;
    @Autowired
    private ShoppingCartService shoppingCartService;

    @Value("${sky.shop.address}")
    private String shopAddress;
    @Value("${sky.baidu.ak}")
    private String ak;


    @Override
    public OrderSubmitVO submitOrder(OrdersSubmitDTO ordersSubmitDTO) {
        AddressBook addressBook = addressBookMapper.getById(ordersSubmitDTO.getAddressBookId());
        // 异常状况处理(收货地址空、超出配送范围、购物车空)
        if(addressBook==null)
            throw new AddressBookBusinessException(MessageConstant.ADDRESS_BOOK_IS_NULL);
        // 检查收货地址是否超出配送范围
        checkOutOfRange(addressBook.getCityName()
                +addressBook.getDistrictName()
                +addressBook.getDetail(),
                true);

        Long userId = BaseContext.getCurrentId();
        ShoppingCart shoppingCart = new ShoppingCart();
        shoppingCart.setUserId(userId);

        // 查询购物车数据
        List<ShoppingCart> shoppingCartList = shoppingCartMapper.list(shoppingCart);
        if(shoppingCartList == null || shoppingCartList.size() == 0)
            throw new ShoppingCartBusinessException(MessageConstant.SHOPPING_CART_IS_NULL);

        // 构造订单数据
        Orders order = new Orders();
        BeanUtils.copyProperties(ordersSubmitDTO, order);
        order.setPhone(addressBook.getPhone());
        order.setAddress(addressBook.getDetail());
        order.setConsignee(addressBook.getConsignee());

        // 由于未调用wx接口，这个数据需要想办法传递给PayNotifyController
        String num = String.valueOf(System.currentTimeMillis());
        order.setNumber(num);

        order.setUserId(userId);
        order.setStatus(Orders.PENDING_PAYMENT);
        order.setPayStatus(Orders.UN_PAID);
        order.setOrderTime(LocalDateTime.now());
        orderMapper.insert(order);

        // 订单明细数据
        List<OrderDetail> orderDetailList = new ArrayList<>();
        for (ShoppingCart cart : shoppingCartList) {
            OrderDetail orderDetail = new OrderDetail();
            BeanUtils.copyProperties(cart, orderDetail);
            orderDetail.setOrderId(order.getId());
            orderDetailList.add(orderDetail);
        }

        //向明细表插入n条数据
        orderDetailMapper.insertBatch(orderDetailList);

        //清理购物车中的数据
        shoppingCartMapper.deleteByUserId(userId);

        //封装返回结果
        OrderSubmitVO orderSubmitVO = OrderSubmitVO.builder()
                .id(order.getId())
                .orderNumber(order.getNumber())
                .orderAmount(order.getAmount())
                .orderTime(order.getOrderTime())
                .build();

        return orderSubmitVO;
    }

    /* 下面两个用不了，没注册微信 */
    /**
     * 订单支付
     *
     * @param ordersPaymentDTO
     * @return
     */
    @Autowired
    PayNotifyController payNotifyController;
    public OrderPaymentVO payment(OrdersPaymentDTO ordersPaymentDTO) throws Exception {
        // 当前登录用户id
        Long userId = BaseContext.getCurrentId();
        User user = userMapper.getById(userId);
/*
        // 未注册用不了
        //调用微信支付接口，生成预支付交易单
        JSONObject jsonObject = weChatPayUtil.pay(
                ordersPaymentDTO.getOrderNumber(), //商户订单号
                new BigDecimal(0.01), //支付金额，单位 元
                "苍穹外卖订单", //商品描述
                user.getOpenid() //微信用户的openid
        );
*/
        // 模拟数据
        String timeStamp = String.valueOf(System.currentTimeMillis() / 1000);
        String nonceStr = RandomStringUtils.randomNumeric(32);
        // 这两个很复杂没法模拟，在前端支付部分跳过验证了，这里写全了为了不爆红
        String prepayId = "1111111111";
        String packageSign = "fakeData";
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("timeStamp", timeStamp);
        jsonObject.put("nonceStr", nonceStr);
        jsonObject.put("package", "prepay_id=" + prepayId);
        jsonObject.put("signType", "RSA");
        jsonObject.put("paySign", packageSign);
        jsonObject.put("code", "FAKEPAID");

        if (jsonObject.getString("code") != null && jsonObject.getString("code").equals("ORDERPAID")) {
            throw new OrderBusinessException("该订单已支付");
        }

        // 实际上不该手动调用的，是由微信发起验证，来调用这个节口进行回调操作
        payNotifyController.paySuccessNotifyFake();
        // 这个也不该手动调用
        paySuccess(ordersPaymentDTO.getOrderNumber(),true);

        OrderPaymentVO vo = jsonObject.toJavaObject(OrderPaymentVO.class);
        vo.setPackageStr(jsonObject.getString("package"));

        return vo;
    }

    /**
     * 支付成功，修改订单状态
     *
     * @param outTradeNo
     */
    public void paySuccess(String outTradeNo) {
        // 当前登录用户id
        Long userId = BaseContext.getCurrentId();

        // 根据订单号查询当前用户的订单
        Orders ordersDB = orderMapper.getByNumberAndUserId(outTradeNo, userId);

        // 根据订单id更新订单的状态、支付方式、支付状态、结账时间
        Orders orders = Orders.builder()
                .id(ordersDB.getId())
                .status(Orders.TO_BE_CONFIRMED)
                .payStatus(Orders.PAID)
                .checkoutTime(LocalDateTime.now())
                .build();

        orderMapper.update(orders);
    }

    /**
     * 虚假的支付成功，手动修改数据库内容：order表的付款字段相关内容
     *
     * @param outTradeNo
     */
    @Autowired
    WebSocketServer webSocketServer;
    public void paySuccess(String outTradeNo,boolean isFake) {
        // 当前登录用户id
        Long userId = BaseContext.getCurrentId();
        // 根据订单号查询当前用户的订单
        // 主要就是这一步得成功才行
        Orders ordersDB = orderMapper.getByNumberAndUserId(outTradeNo, userId);

        // 根据订单id更新订单的状态、支付方式、支付状态、结账时间
        Orders orders = Orders.builder()
                .id(ordersDB.getId())
                .status(Orders.TO_BE_CONFIRMED)
                .payStatus(Orders.PAID)
                .checkoutTime(LocalDateTime.now())
                .build();

        orderMapper.fakeUpdate(orders);

        // 提示商家来单
        Map map = new HashMap();
        map.put("type", 1);//消息类型，1表示来单提醒
        map.put("orderId", orders.getId());
        map.put("content", "订单号：" + outTradeNo);

        //通过WebSocket实现来单提醒，向客户端浏览器推送消息
        webSocketServer.sendToAllClient(JSON.toJSONString(map));

    }
    // stream流的高级写法
    @Override
    public PageResult selectHistoryOrders2(OrdersPageQueryDTO ordersPageQueryDTO) {
        // 分页查询
        Page<Orders> page = PageHelper.startPage(ordersPageQueryDTO.getPage(), ordersPageQueryDTO.getPageSize())
                .doSelectPage(() -> orderMapper.listWithOrdersPageQueryDTO(
                        ordersPageQueryDTO
                ));

        // 转换为OrderVO列表
        List<OrderVO> orderVOList = page.getResult().stream()
                .map(order -> {
                    OrderVO vo = new OrderVO();
                    BeanUtils.copyProperties(order, vo);
                    vo.setOrderDetailList(orderDetailMapper.selectByOrderId(order.getId()));
                    return vo;
                })
                .collect(Collectors.toList());

        return new PageResult(page.getTotal(), orderVOList);
    }

    @Override
    public PageResult selectHistoryOrders(OrdersPageQueryDTO ordersPageQueryDTO) {
        // 分页条件
        PageHelper.startPage(ordersPageQueryDTO.getPage(), ordersPageQueryDTO.getPageSize());
        // 正常查询
        Long userId = BaseContext.getCurrentId();
        Integer status = ordersPageQueryDTO.getStatus();
        // 构建查询条件
        Orders order = Orders.builder().
                userId(userId).
                status(status).build();
        // 查询orders 这里PageHelper会自动拦截并返回Page对象
        List<Orders> orderList  = orderMapper.list(order);
        // 将List<Orders>转换为Page<Orders>
        Page<Orders> page = (Page<Orders>) orderList;

        List<OrderVO> orderVOList = new ArrayList<>();
        // 给orderList中每一项添加orderDetail
        for (Orders orderItem : orderList) {
            Long orderId = orderItem.getId();
            List<OrderDetail> orderDetailList = orderDetailMapper.selectByOrderId(orderId);
            // 一起组装进oderVOList中
            OrderVO orderVO = new OrderVO();
            BeanUtils.copyProperties(orderItem, orderVO);
            orderVO.setOrderDetailList(orderDetailList);
            orderVOList.add(orderVO);
        }
        // 包装返回
//        Page<OrderVO> page = (Page<OrderVO>)orderVOList;
//        return new PageResult(page.getTotal(), page.getResult());

        // 创建新的Page对象包装结果
        PageInfo<OrderVO> pageInfo = new PageInfo<>(orderVOList);
        pageInfo.setTotal(page.getTotal()); // 设置总记录数

        return new PageResult(pageInfo.getTotal(), pageInfo.getList());
    }

    /**
     * 查询订单详情
     * @param id 订单id
     * @return
     */
    @Override
    public OrderVO selectOrderDetails(Long id) {
        Orders order = Orders.builder()
                .id(id).build();
        List<Orders> list = orderMapper.list(order);
        // 详细订单只有一个，不然出错
        if(list == null || list.size() != 1)
            throw new OrderBusinessException(MessageConstant.ORDER_NOT_FOUND);
        order = list.get(0);
        // 组装OrderVO返回
        OrderVO orderVO = new OrderVO();
        BeanUtils.copyProperties(order,orderVO);
        List<OrderDetail> orderDetailList = orderDetailMapper.selectByOrderId(id);
        orderVO.setOrderDetailList(orderDetailList);
        return orderVO;
    }

    @Override
    public void cancelOrders(Long id) {
        Long userId = BaseContext.getCurrentId();
        Orders order = Orders.builder()
                .id(id)
                .status(Orders.CANCELLED)
                .userId(userId).build();
        // 还需要申请退款，wx相关调用...
        orderMapper.cancelOrders(order);
    }

    /**
     *  再来一单实际上是复制订单信息，插入一条订单，调用下单的接口就可以
     * @param id 订单id
     */
    @Override
    public void repetitionOrder(Long id) {
        // 首先获取订单信息
        Long userId = BaseContext.getCurrentId();
        Orders order = Orders.builder()
                .userId(userId)
                .id(id).build();
        List<Orders> list = orderMapper.list(order);
        // 详细订单只有一个，不然出错
        if(list == null || list.size() != 1)
            throw new OrderBusinessException(MessageConstant.ORDER_NOT_FOUND);
        order = list.get(0);

        // 构造一个OrderSubmitDTO，可以获取之前下单信息中的
        Long addressBookId = order.getAddressBookId();
        BigDecimal amount = order.getAmount();
        Integer deliveryStatus = order.getDeliveryStatus();
        LocalDateTime estimatedDeliveryTime = order.getEstimatedDeliveryTime();
        int packAmount = order.getPackAmount();
        String remark = order.getRemark();
        int tablewareNumber = order.getTablewareNumber();
        Integer tablewareStatus = order.getTablewareStatus();
        Integer payMethod = order.getPayMethod();
        OrdersSubmitDTO ordersSubmitDTO = new OrdersSubmitDTO(addressBookId,payMethod,remark,estimatedDeliveryTime,
                deliveryStatus,tablewareNumber,tablewareStatus,packAmount,amount);
        // 下单之前需要把菜品放入购物车中，不然无法下单
        // 添加购物车数据（订单中的菜品信息）
        ShoppingCart shoppingCart = new ShoppingCart();
        List<OrderDetail> orderDetails = orderDetailMapper.selectByOrderId(id);
        for (OrderDetail orderDetail : orderDetails) {
            Long dishId = orderDetail.getDishId();
            Long setmealId = orderDetail.getSetmealId();
            String dishFlavor = orderDetail.getDishFlavor();
            ShoppingCartDTO shoppingCartDTO = new ShoppingCartDTO(dishId,setmealId,dishFlavor);
            shoppingCartService.add(shoppingCartDTO);
        }

        // 调用之前的下单接口
        this.submitOrder(ordersSubmitDTO);
    }

    @Override
    public void cancelOrder(OrdersCancelDTO ordersCancelDTO) {
        String reason=  ordersCancelDTO.getCancelReason();
        Long orderId = ordersCancelDTO.getId();
        Orders order = Orders.builder()
                .id(orderId)
                .cancelReason(reason)
                .cancelTime(LocalDateTime.now())
                .build();
        orderMapper.cancelOrdersWithReason(order);
    }

    @Override
    public OrderStatisticsVO statistics() {
        Integer confirmed = orderMapper.countConfirmed();
        Integer deliveryInProgress = orderMapper.countDeliveryInProgress();
        Integer toBeConfirmed= orderMapper.countBeConfirmed();
        return new OrderStatisticsVO(toBeConfirmed, confirmed, deliveryInProgress);
    }

    @Override
    public void completeOrder(Long id) {
        Orders order = Orders.builder()
                .id(id)
                .status(Orders.COMPLETED)
                .deliveryTime(LocalDateTime.now())
                .build();
        orderMapper.update(order);
    }

    @Override
    public void rejectionOrder(OrdersRejectionDTO ordersRejectionDTO) {
        Long orderId  = ordersRejectionDTO.getId();
        String reason = ordersRejectionDTO.getRejectionReason();
        Orders order = Orders.builder()
                .id(orderId)
                .status(Orders.CANCELLED)
                .rejectionReason(reason)
                .build();
        orderMapper.update(order);
    }

    @Override
    public void confirmOrder(OrdersConfirmDTO ordersConfirmDTO) {
        Long orderId  = ordersConfirmDTO.getId();
        Integer status = ordersConfirmDTO.getStatus();
        Orders order = Orders.builder()
                .id(orderId)
                .status(Orders.CONFIRMED)
                .build();
        orderMapper.update(order);
    }

    @Override
    public void deliveryOrder(Long id) {
        Orders order = Orders.builder()
                .id(id)
                .status(Orders.DELIVERY_IN_PROGRESS)
                .build();
        orderMapper.update(order);
    }

    @Override
    public void reminder(Long id) {
        // 查询订单是否存在
        Orders orders = orderMapper.getById(id);
        if (orders == null) {
            throw new OrderBusinessException(MessageConstant.ORDER_NOT_FOUND);
        }

        //基于WebSocket实现催单
        Map map = new HashMap();
        map.put("type", 2);//2代表用户催单
        map.put("orderId", id);
        map.put("content", "订单号：" + orders.getNumber());
        webSocketServer.sendToAllClient(JSON.toJSONString(map));
    }

    // -TODO 校验收货地址，未注册用不了
    private void checkOutOfRange(String address,boolean isFake){
        if(isFake) {
            log.info("校验收货地址......");
            return;
        }
        Map map = new HashMap();
        map.put("address",shopAddress);
        map.put("output","json");
        map.put("ak",ak);

        //获取店铺的经纬度坐标
        String shopCoordinate = HttpClientUtil.doGet("https://api.map.baidu.com/geocoding/v3", map);

        JSONObject jsonObject = JSON.parseObject(shopCoordinate);
        if(!jsonObject.getString("status").equals("0")){
            throw new OrderBusinessException("店铺地址解析失败");
        }

        //数据解析
        JSONObject location = jsonObject.getJSONObject("result").getJSONObject("location");
        String lat = location.getString("lat");
        String lng = location.getString("lng");
        //店铺经纬度坐标
        String shopLngLat = lat + "," + lng;

        map.put("address",address);
        //获取用户收货地址的经纬度坐标
        String userCoordinate = HttpClientUtil.doGet("https://api.map.baidu.com/geocoding/v3", map);

        jsonObject = JSON.parseObject(userCoordinate);
        if(!jsonObject.getString("status").equals("0")){
            throw new OrderBusinessException("收货地址解析失败");
        }

        //数据解析
        location = jsonObject.getJSONObject("result").getJSONObject("location");
        lat = location.getString("lat");
        lng = location.getString("lng");
        //用户收货地址经纬度坐标
        String userLngLat = lat + "," + lng;

        map.put("origin",shopLngLat);
        map.put("destination",userLngLat);
        map.put("steps_info","0");

        //路线规划
        String json = HttpClientUtil.doGet("https://api.map.baidu.com/directionlite/v1/driving", map);

        jsonObject = JSON.parseObject(json);
        if(!jsonObject.getString("status").equals("0")){
            throw new OrderBusinessException("配送路线规划失败");
        }

        //数据解析
        JSONObject result = jsonObject.getJSONObject("result");
        JSONArray jsonArray = (JSONArray) result.get("routes");
        Integer distance = (Integer) ((JSONObject) jsonArray.get(0)).get("distance");

        if(distance > 5000){
            //配送距离超过5000米
            throw new OrderBusinessException("超出配送范围");
        }
    }

}
